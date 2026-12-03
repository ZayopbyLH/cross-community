package com.zayop.crosscommunity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns the reasons of a suggestion into one readable line, in French or English, for a team's dashboard:
 * « même sujet : Clubs · rivalité amicale · même taille · jamais croisées · fr ».
 * Platforms with other languages translate the codes themselves.
 */
public final class Explanations {
    private Explanations() {
    }

    /** One line in {@code language} ({@code fr}, anything else gives English). */
    public static String line(Suggestion s, Taxonomy taxonomy, String language) {
        boolean fr = "fr".equals(language);
        List<String> parts = new ArrayList<>();
        for (Reason r : s.reasons()) {
            var d = r.details();
            switch (r.code()) {
                case SAME_SUBJECT -> parts.add((fr ? "même sujet : " : "same subject: ") + label(taxonomy, d.get("theme"), language));
                case SAME_DISCIPLINE -> parts.add((fr ? "même discipline : " : "same discipline: ") + label(taxonomy, d.get("theme"), language));
                case SAME_DOMAIN -> parts.add((fr ? "même domaine : " : "same domain: ") + label(taxonomy, d.get("theme"), language));
                case TENSION -> parts.add(tension(String.valueOf(d.get("type")), (Integer) d.get("intensity"), fr));
                case SHARED_TOPIC -> parts.add(topic(d, fr, language));
                case THEME_WEIGHT -> parts.add(fr ? "thème secondaire" : "secondary theme");
                case SIZE_BALANCE -> {
                    int gap = SizeBucket.valueOf((String) d.get("a")).gap(SizeBucket.valueOf((String) d.get("b")));
                    parts.add(gap == 0 ? (fr ? "même taille" : "same size")
                            : gap == 1 ? (fr ? "tailles proches" : "close sizes")
                            : (fr ? "tailles différentes (" : "different sizes (") + d.get("a") + ", " + d.get("b") + ")");
                }
                case NEVER_CROSSED -> parts.add(fr ? "jamais croisées" : "never crossed");
                case LAST_CROSSED -> parts.add(fr ? "dernier cross il y a " + d.get("days") + " jours"
                        : "last crossed " + d.get("days") + " days ago");
                case SHARED_LANGUAGE -> parts.add(String.join(", ", castList(d.get("languages"))));
                case NO_SHARED_LANGUAGE -> parts.add(fr ? "aucune langue commune" : "no common language");
            }
        }
        return String.join(" · ", parts);
    }

    private static String tension(String type, int intensity, boolean fr) {
        if (!fr) {
            String adj = switch (intensity) { case 1 -> "friendly "; case 2 -> "argued "; default -> "sensitive "; };
            return adj + type.toLowerCase(Locale.ROOT);
        }
        boolean feminine = type.equals("RIVALRY");
        String noun = switch (type) {
            case "RIVALRY" -> "rivalité";
            case "COMPLEMENT" -> "complément";
            case "CONTRAST" -> "contraste";
            default -> "débat";
        };
        String adj = switch (intensity) {
            case 1 -> feminine ? "amicale" : "amical";
            case 2 -> feminine ? "argumentée" : "argumenté";
            default -> "sensible";
        };
        return noun + " " + adj;
    }

    private static String topic(java.util.Map<String, Object> d, boolean fr, String language) {
        String weaker = minLevel((String) d.get("levelA"), (String) d.get("levelB"));
        String level = switch (weaker) {
            case "HIGH" -> fr ? "fort" : "high";
            case "MEDIUM" -> fr ? "moyen" : "medium";
            default -> fr ? "faible" : "low";
        };
        StringBuilder sb = new StringBuilder();
        sb.append(d.get("key")).append(fr ? " discuté dans les deux groupes (" : " discussed in both groups (")
                .append(level).append(')');
        Object date = d.get("date");
        if (date != null) {
            var f = DateTimeFormatter.ofPattern("d MMM", fr ? Locale.FRENCH : Locale.ENGLISH);
            String event = d.get("event") == null ? null : switch ((String) d.get("event")) {
                case "MATCH" -> fr ? "match" : "match";
                case "ELECTION" -> fr ? "élection" : "election";
                case "RELEASE" -> fr ? "sortie" : "release";
                default -> fr ? "événement" : "event";
            };
            sb.append(" · ").append(event == null ? (fr ? "le" : "on") : event + (fr ? " le" : " on"))
                    .append(' ').append(LocalDate.parse((String) date).format(f));
        }
        return sb.toString();
    }

    private static String minLevel(String a, String b) {
        return Topic.Level.valueOf(a).compareTo(Topic.Level.valueOf(b)) <= 0 ? a : b;
    }

    private static String label(Taxonomy taxonomy, Object themeId, String language) {
        String id = String.valueOf(themeId);
        return taxonomy.theme(id).map(t -> t.label(language)).orElse(id);
    }

    @SuppressWarnings("unchecked")
    private static List<String> castList(Object o) {
        return (List<String>) o;
    }
}
