package com.zayop.crosscommunity.cli;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The command line gives exactly the results published in /examples/expected. */
class MainTest {
    static final Path EXAMPLES = Path.of("..", "examples");
    static final String INPUT = EXAMPLES.resolve("communities.json").toString();

    record Result(int code, String out, String err) {
    }

    static Result run(String... args) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        int code = Main.run(args, new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Result(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    static String expected(String name) throws IOException {
        return Files.readString(EXAMPLES.resolve("expected").resolve(name), StandardCharsets.UTF_8);
    }

    @Test
    void pairMatchesTheExpectedResults() throws IOException {
        assertEquals(expected("pair.json"), run("pair", "--input", INPUT).out());
        assertEquals(expected("pair.fr.txt"), run("pair", "--input", INPUT, "--format", "text", "--lang", "fr").out());
        assertEquals(expected("pair.en.txt"), run("pair", "--input", INPUT, "--format", "text").out());
    }

    @Test
    void suggestAndExplainMatchTheExpectedResults() throws IOException {
        assertEquals(expected("suggest-v-console-gang.json"), run("suggest", "--input", INPUT, "--for", "v-console-gang").out());
        assertEquals(expected("explain-v-esport-v-retro.json"), run("explain", "--input", INPUT, "--a", "v-esport", "--b", "v-retro").out());
        assertEquals(expected("explain-v-polars-v-cine-club.json"), run("explain", "--input", INPUT, "--a", "v-polars", "--b", "v-cine-club").out());
    }

    @Test
    void theDayCanBeChanged() {
        // Two months later the derby is over: no suggested window any more.
        Result r = run("pair", "--input", INPUT, "--as-of", "2027-02-20", "--format", "text");
        assertEquals(0, r.code());
        assertFalse(r.out().contains("2026-12-05 →"), r.out());
    }

    @Test
    void stricterSettingsFromAFile(@org.junit.jupiter.api.io.TempDir Path dir) throws IOException {
        Path settings = dir.resolve("settings.json");
        Files.writeString(settings, "{\"name\": \"no-politics\", \"maxCuratedTopicIntensity\": 2, \"requireSharedLanguage\": true}");
        Result r = run("pair", "--input", INPUT, "--settings", settings.toString(), "--format", "text");
        assertEquals(0, r.code(), r.err());
        assertFalse(r.out().contains("v-debat-gauche"), r.out());
        assertFalse(r.out().contains("aucune langue commune") || r.out().contains("no common language"), r.out());
        assertTrue(run("settings", "--settings", settings.toString()).out().contains("\"no-politics\""));
    }

    @Test
    void errorsAndUsage() {
        assertEquals(2, run().code());
        assertEquals(0, run("--help").code());
        assertEquals(2, run("dance").code());
        assertEquals(2, run("pair").code());
        assertEquals(2, run("pair", "--input").code());
        assertEquals(2, run("suggest", "--input", INPUT).code());
        Result missing = run("suggest", "--input", INPUT, "--for", "v-nobody");
        assertEquals(1, missing.code());
        assertTrue(missing.err().contains("v-nobody"));
        assertEquals(1, run("pair", "--input", "no-such-file.json").code());
        assertEquals(1, run("pair", "--input", INPUT, "--as-of", "03/12/2026").code());
    }

    @Test
    void theThemes() {
        Result r = run("themes", "--format", "text", "--lang", "fr");
        assertEquals(0, r.code());
        assertTrue(r.out().contains("  sport.football  Football"));
        assertEquals(140, r.out().lines().count());
    }
}
