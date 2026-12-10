package com.thaumaturgicconcilium.compat.kubejs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * Turns script values into the JSON shapes Concilium's recipe codecs read. Only loaded by the KubeJS plugin, so only
 * when KubeJS is installed.
 */
final class TCKubeJSJson {
    private TCKubeJSJson() {
    }

    /** "ignis" means "thaumaturge:ignis"; ids with a namespace stay as they are. */
    static String id(String s) {
        s = s.trim();
        return s.indexOf(':') >= 0 ? s : "thaumaturge:" + s;
    }

    /**
     * Aspect lists for {@code AspectList.CODEC}. {ignis: 10, aversio: 5}, [{aspect: 'ignis', amount: 10}] and
     * [['ignis', 10]] all become [{"aspect": "thaumaturge:ignis", "amount": 10}, ...].
     */
    static JsonArray aspects(JsonElement in) {
        JsonArray out = new JsonArray();
        if (in == null || in.isJsonNull()) {
            return out;
        }
        if (in.isJsonObject()) {
            JsonObject o = in.getAsJsonObject();
            if (o.has("aspect")) {
                out.add(entry(o.get("aspect").getAsString(), o.has("amount") ? o.get("amount").getAsInt() : 1));
            } else {
                for (var e : o.entrySet()) {
                    out.add(entry(e.getKey(), e.getValue().getAsInt()));
                }
            }
        } else if (in.isJsonArray()) {
            for (JsonElement e : in.getAsJsonArray()) {
                if (e.isJsonArray()) {
                    JsonArray a = e.getAsJsonArray();
                    out.add(entry(a.get(0).getAsString(), a.size() > 1 ? a.get(1).getAsInt() : 1));
                } else {
                    out.addAll(aspects(e));
                }
            }
        } else if (in.isJsonPrimitive()) {
            out.add(entry(in.getAsString(), 1));
        } else {
            throw new IllegalArgumentException("Not an aspect list: " + in);
        }
        return out;
    }

    private static JsonObject entry(String aspect, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Aspect amount must be above 0: " + aspect + " " + amount);
        }
        JsonObject o = new JsonObject();
        o.addProperty("aspect", id(aspect));
        o.addProperty("amount", amount);
        return o;
    }

    /**
     * Research gates for {@code ResearchGate.CODEC}. 'thaumaturgicconcilium:beheading_infusion' becomes
     * {"entry": ...}; objects ({entry, stage, negate}) pass through with the entry id filled in.
     */
    static JsonObject research(JsonElement in) {
        if (in.isJsonPrimitive()) {
            JsonObject o = new JsonObject();
            o.addProperty("entry", id(in.getAsString()));
            return o;
        }
        JsonObject o = in.getAsJsonObject().deepCopy();
        if (o.has("entry")) {
            o.add("entry", new JsonPrimitive(id(o.get("entry").getAsString())));
        }
        return o;
    }
}
