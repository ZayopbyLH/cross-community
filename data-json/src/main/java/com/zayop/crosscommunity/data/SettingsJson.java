package com.zayop.crosscommunity.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zayop.crosscommunity.Settings;
import com.zayop.crosscommunity.TensionType;
import com.zayop.crosscommunity.Topic;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads and writes settings in JSON. Missing fields keep their default value.
 * <pre>{"name": "zayop", "weights": {"proximity": 0.35, "contrast": 0.30, "balance": 0.20, "novelty": 0.15},
 *  "contrast": {"DEBATE": 1.0}, "maxIntensity": 2, "maxCuratedTopicIntensity": 3, "maxSizeGap": 2,
 *  "requireSharedLanguage": false, "noSharedLanguageFactor": 0.9, "cooldownDays": 60,
 *  "noveltyHorizonDays": 180, "minTopicLevel": "MEDIUM", "topicWindowDays": 1}</pre>
 */
public final class SettingsJson {
    private SettingsJson() {
    }

    public static Settings read(Path file) {
        try {
            return read(Files.newInputStream(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads settings; the stream is closed. */
    public static Settings read(InputStream in) {
        JsonNode n = Json.read(in, "settings");
        Settings d = Settings.defaults();
        Settings.Builder b = d.toBuilder();
        if (n.hasNonNull("name")) b.name(n.get("name").asText());
        JsonNode w = n.get("weights");
        if (w != null)
            b.weights(w.path("proximity").asDouble(d.weightProximity()), w.path("contrast").asDouble(d.weightContrast()),
                    w.path("balance").asDouble(d.weightBalance()), w.path("novelty").asDouble(d.weightNovelty()));
        JsonNode c = n.get("contrast");
        if (c != null)
            c.fields().forEachRemaining(e -> b.contrast(Json.enumValue(TensionType.class, e.getKey(), "settings.contrast"),
                    e.getValue().asDouble()));
        if (n.has("maxIntensity")) b.maxIntensity(n.get("maxIntensity").asInt());
        if (n.has("maxCuratedTopicIntensity")) b.maxCuratedTopicIntensity(n.get("maxCuratedTopicIntensity").asInt());
        if (n.has("maxSizeGap")) b.maxSizeGap(n.get("maxSizeGap").asInt());
        if (n.has("requireSharedLanguage")) b.requireSharedLanguage(n.get("requireSharedLanguage").asBoolean());
        if (n.has("noSharedLanguageFactor")) b.noSharedLanguageFactor(n.get("noSharedLanguageFactor").asDouble());
        if (n.has("cooldownDays")) b.cooldownDays(n.get("cooldownDays").asInt());
        if (n.has("noveltyHorizonDays")) b.noveltyHorizonDays(n.get("noveltyHorizonDays").asInt());
        if (n.has("minTopicLevel"))
            b.minTopicLevel(Json.enumValue(Topic.Level.class, n.get("minTopicLevel").asText(), "settings.minTopicLevel"));
        if (n.has("topicWindowDays")) b.topicWindowDays(n.get("topicWindowDays").asInt());
        return b.build();
    }

    /** The settings as JSON, so a suggestion can always be redone. */
    public static ObjectNode toJson(Settings s) {
        ObjectNode n = Json.object();
        n.put("name", s.name());
        ObjectNode w = n.putObject("weights");
        w.put("proximity", s.weightProximity());
        w.put("contrast", s.weightContrast());
        w.put("balance", s.weightBalance());
        w.put("novelty", s.weightNovelty());
        ObjectNode c = n.putObject("contrast");
        for (TensionType t : TensionType.values()) c.put(t.name(), s.contrast(t));
        n.put("maxIntensity", s.maxIntensity());
        n.put("maxCuratedTopicIntensity", s.maxCuratedTopicIntensity());
        n.put("maxSizeGap", s.maxSizeGap());
        n.put("requireSharedLanguage", s.requireSharedLanguage());
        n.put("noSharedLanguageFactor", s.noSharedLanguageFactor());
        n.put("cooldownDays", s.cooldownDays());
        n.put("noveltyHorizonDays", s.noveltyHorizonDays());
        n.put("minTopicLevel", s.minTopicLevel().name());
        n.put("topicWindowDays", s.topicWindowDays());
        return n;
    }
}
