package com.zayop.crosscommunity.data;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zayop.crosscommunity.Evaluation;
import com.zayop.crosscommunity.Reason;
import com.zayop.crosscommunity.RejectionCode;
import com.zayop.crosscommunity.Suggestion;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Writes suggestions and evaluations in the JSON format of the specification. */
public final class SuggestionsJson {
    private SuggestionsJson() {
    }

    public static ObjectNode toJson(Suggestion s) {
        ObjectNode n = Json.object();
        n.put("a", s.a());
        n.put("b", s.b());
        n.put("score", s.score());
        ObjectNode themes = n.putObject("themes");
        themes.put("a", s.themeA());
        themes.put("b", s.themeB());
        ArrayNode reasons = n.putArray("reasons");
        for (Reason r : s.reasons()) {
            ObjectNode o = reasons.addObject();
            o.put("code", r.code().name());
            for (Map.Entry<String, Object> e : r.details().entrySet()) o.set(e.getKey(), Json.MAPPER.valueToTree(e.getValue()));
        }
        if (s.window() != null) {
            ObjectNode w = n.putObject("window");
            w.put("from", s.window().from().toString());
            w.put("to", s.window().to().toString());
        }
        ObjectNode k = n.putObject("components");
        k.put("P", s.components().proximity());
        k.put("C", s.components().contrast());
        k.put("E", s.components().balance());
        k.put("N", s.components().novelty());
        k.put("themeWeight", s.components().themeWeight());
        k.put("languageFactor", s.components().languageFactor());
        n.put("taxonomyVersion", s.taxonomyVersion());
        n.put("tensionsVersion", s.tensionsVersion());
        n.put("settings", s.settings());
        return n;
    }

    public static ObjectNode toJson(Evaluation e) {
        if (e.eligible()) {
            ObjectNode n = toJson(e.suggestion());
            n.put("eligible", true);
            return n;
        }
        ObjectNode n = Json.object();
        n.put("a", e.a());
        n.put("b", e.b());
        n.put("eligible", false);
        ArrayNode r = n.putArray("rejections");
        for (RejectionCode c : e.rejections()) r.add(c.name());
        return n;
    }

    public static ArrayNode toJson(Collection<Suggestion> suggestions) {
        ArrayNode a = Json.MAPPER.createArrayNode();
        for (Suggestion s : suggestions) a.add(toJson(s));
        return a;
    }

    /** Pretty-printed JSON. */
    public static String write(Object node) {
        try {
            return Json.MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Pretty-printed JSON array of suggestions. */
    public static String write(List<Suggestion> suggestions) {
        return write(toJson(suggestions));
    }
}
