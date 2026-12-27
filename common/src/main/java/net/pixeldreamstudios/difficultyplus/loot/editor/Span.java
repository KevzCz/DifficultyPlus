package net.pixeldreamstudios.difficultyplus.loot.editor;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public record Span(double low, double high, double average) {

    public static final Span ONE = new Span(1, 1, 1);

    private static final String MIN = "min";
    private static final String MAX = "max";
    private static final String TRIES = "n";
    private static final String CHANCE = "p";
    private static final String VALUE = "value";

    public static Span read(JsonElement json, Span fallback) {
        if (json == null) {
            return fallback;
        }
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
            return constant(json.getAsDouble());
        }
        if (!json.isJsonObject()) {
            return fallback;
        }
        JsonObject object = json.getAsJsonObject();
        if (object.has(MIN) && object.has(MAX)) {
            Span min = read(object.get(MIN), fallback);
            Span max = read(object.get(MAX), fallback);
            return new Span(min.low(), max.high(), (min.average() + max.average()) / 2);
        }
        if (object.has(TRIES) && object.has(CHANCE)) {
            Span tries = read(object.get(TRIES), fallback);
            return new Span(0, tries.high(), tries.average() * read(object.get(CHANCE), ONE).average());
        }
        return object.has(VALUE) ? read(object.get(VALUE), fallback) : fallback;
    }

    private static Span constant(double value) {
        return new Span(value, value, value);
    }

    public Span plus(Span other) {
        return new Span(low + other.low, high + other.high, average + other.average);
    }
}
