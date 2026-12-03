package com.zayop.crosscommunity.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zayop.crosscommunity.Community;
import com.zayop.crosscommunity.CrossCommunity;
import com.zayop.crosscommunity.Evaluation;
import com.zayop.crosscommunity.Explanations;
import com.zayop.crosscommunity.Settings;
import com.zayop.crosscommunity.Suggestion;
import com.zayop.crosscommunity.Taxonomy;
import com.zayop.crosscommunity.TensionGraph;
import com.zayop.crosscommunity.Theme;
import com.zayop.crosscommunity.data.CommunityFile;
import com.zayop.crosscommunity.data.SettingsJson;
import com.zayop.crosscommunity.data.SuggestionsJson;
import com.zayop.crosscommunity.data.Taxonomies;
import com.zayop.crosscommunity.data.TensionGraphs;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Command line of the Cross-Community Initiative.
 *
 * <pre>
 * java -jar cross-community.jar pair    --input communities.json
 * java -jar cross-community.jar suggest --input communities.json --for c-7f3a [--k 5]
 * java -jar cross-community.jar explain --input communities.json --a c-7f3a --b c-91b2
 * java -jar cross-community.jar themes  [--lang fr]
 * </pre>
 */
public final class Main {
    static final String USAGE = """
            Cross-Community Initiative — suggests encounters between communities, from group-level data only.

            Usage:
              cross-community pair    --input FILE                  a batch: each community at most once
              cross-community suggest --input FILE --for ID [--k N] the N best partners of one community (5)
              cross-community explain --input FILE --a ID --b ID    one pair: score and reasons, or the rules it breaks
              cross-community themes                                the theme map
              cross-community settings                              the settings in use, as JSON

            Options:
              --as-of YYYY-MM-DD   day of the calculation (else the file's "asOf", else today in UTC)
              --taxonomy FILE      another theme map (default: the bundled one)
              --tensions FILE      another tension graph (default: the bundled one)
              --settings FILE      settings in JSON (default: the published defaults)
              --format json|text   output (json by default)
              --lang fr|en         language of the text output (en by default)
            """;

    private static final Set<String> FLAGS = Set.of("--input", "--for", "--k", "--a", "--b", "--as-of", "--taxonomy",
            "--tensions", "--settings", "--format", "--lang");

    private Main() {
    }

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        System.exit(run(args, out, err));
    }

    /** Runs a command; returns 0 on success, 1 for a data error, 2 for a usage error. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 0 || args[0].equals("--help") || args[0].equals("-h")) {
            (args.length == 0 ? err : out).print(USAGE);
            return args.length == 0 ? 2 : 0;
        }
        String command = args[0];
        Map<String, String> opts = new HashMap<>();
        for (int i = 1; i < args.length; i++) {
            if (!FLAGS.contains(args[i]) || i + 1 >= args.length) {
                err.println("Unknown or incomplete option: " + args[i]);
                err.print(USAGE);
                return 2;
            }
            opts.put(args[i], args[++i]);
        }
        String format = opts.getOrDefault("--format", "json");
        String lang = opts.getOrDefault("--lang", "en");
        if (!format.equals("json") && !format.equals("text")) return usage(err, "--format must be json or text");
        try {
            Taxonomy taxonomy = opts.containsKey("--taxonomy") ? Taxonomies.read(Path.of(opts.get("--taxonomy"))) : Taxonomies.bundled();
            TensionGraph tensions = opts.containsKey("--tensions") ? TensionGraphs.read(Path.of(opts.get("--tensions"))) : TensionGraphs.bundled();
            Settings settings = opts.containsKey("--settings") ? SettingsJson.read(Path.of(opts.get("--settings"))) : Settings.defaults();
            CrossCommunity engine = CrossCommunity.builder().taxonomy(taxonomy).tensions(tensions).settings(settings).build();

            switch (command) {
                case "themes" -> {
                    if (format.equals("text")) {
                        for (Theme t : taxonomy.themes())
                            out.println("  ".repeat(t.depth() - 1) + t.id() + "  " + t.label(lang));
                    } else {
                        ArrayNode a = new ObjectMapper().createArrayNode();
                        for (Theme t : taxonomy.themes()) a.addObject().put("id", t.id()).put("label", t.label(lang));
                        out.println(SuggestionsJson.write(a));
                    }
                    return 0;
                }
                case "settings" -> {
                    out.println(SuggestionsJson.write(SettingsJson.toJson(settings)));
                    return 0;
                }
                case "pair", "suggest", "explain" -> {
                }
                default -> {
                    return usage(err, "Unknown command: " + command);
                }
            }

            if (!opts.containsKey("--input")) return usage(err, "--input is required");
            CommunityFile file = CommunityFile.read(Path.of(opts.get("--input")));
            LocalDate asOf = opts.containsKey("--as-of") ? LocalDate.parse(opts.get("--as-of"))
                    : file.asOf() != null ? file.asOf() : LocalDate.now(ZoneOffset.UTC);

            switch (command) {
                case "pair" -> print(engine.pairAll(file.communities(), file.excludedPairs(), asOf), format, lang, taxonomy, out);
                case "suggest" -> {
                    String id = opts.get("--for");
                    if (id == null) return usage(err, "--for is required");
                    int k = Integer.parseInt(opts.getOrDefault("--k", "5"));
                    print(engine.suggestFor(find(file.communities(), id), file.communities(), k, file.excludedPairs(), asOf),
                            format, lang, taxonomy, out);
                }
                default -> {
                    if (!opts.containsKey("--a") || !opts.containsKey("--b")) return usage(err, "--a and --b are required");
                    Evaluation e = engine.evaluate(find(file.communities(), opts.get("--a")),
                            find(file.communities(), opts.get("--b")), file.excludedPairs(), asOf);
                    if (format.equals("text")) {
                        if (e.eligible()) print(List.of(e.suggestion()), format, lang, taxonomy, out);
                        else out.println(e.a() + " ↔ " + e.b() + "  " + ("fr".equals(lang) ? "écartée : " : "ruled out: ")
                                + String.join(", ", e.rejections().stream().map(Enum::name).toList()));
                    } else {
                        ObjectNode n = SuggestionsJson.toJson(e);
                        out.println(SuggestionsJson.write(n));
                    }
                }
            }
            return 0;
        } catch (IllegalArgumentException | UncheckedIOException | java.time.DateTimeException e) {
            err.println("Error: " + e.getMessage());
            return 1;
        }
    }

    private static void print(List<Suggestion> list, String format, String lang, Taxonomy taxonomy, PrintStream out) {
        if (format.equals("json")) {
            out.println(SuggestionsJson.write(list));
            return;
        }
        if (list.isEmpty()) out.println("fr".equals(lang) ? "Aucune suggestion." : "No suggestion.");
        for (Suggestion s : list) {
            String window = s.window() == null ? "" : "  [" + s.window().from() + " → " + s.window().to() + "]";
            out.println(String.format(Locale.ROOT, "%.2f  %s ↔ %s  %s%s", s.score(), s.a(), s.b(),
                    Explanations.line(s, taxonomy, lang), window));
        }
    }

    private static Community find(List<Community> communities, String id) {
        return communities.stream().filter(c -> c.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no community " + id + " in the file"));
    }

    private static int usage(PrintStream err, String message) {
        err.println(message);
        err.print(USAGE);
        return 2;
    }
}
