package com.yosip.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.function.BooleanSupplier;

/** A single typed module option that can be edited in the ClickGUI and stored as JSON. */
public abstract class Setting<T> {
    public final String name;
    protected T value;
    private final T fallback;
    private BooleanSupplier visible = () -> true;

    protected Setting(String name, T value) {
        this.name = name;
        this.value = value;
        this.fallback = value;
    }

    public T get() { return value; }
    public void set(T v) { value = v; }
    public void reset() { set(fallback); }
    public boolean isVisible() { return visible.getAsBoolean(); }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibleWhen(BooleanSupplier supplier) {
        this.visible = supplier;
        return (S) this;
    }

    public abstract JsonElement save();
    public abstract void load(JsonElement json);

    public static class Bool extends Setting<Boolean> {
        public Bool(String name, boolean value) { super(name, value); }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement json) { set(json.getAsBoolean()); }
    }

    public static class Num extends Setting<Double> {
        public final double min, max, step;

        public Num(String name, double value, double min, double max, double step) {
            super(name, value);
            this.min = min;
            this.max = max;
            this.step = step;
        }

        @Override
        public void set(Double v) {
            if (v == null || v.isNaN()) return;
            double snapped = Math.round(v / step) * step;
            value = Math.max(min, Math.min(max, Math.round(snapped * 1000.0) / 1000.0));
        }

        public float f() { return value.floatValue(); }
        public int i() { return (int) Math.round(value); }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement json) { set(json.getAsDouble()); }

        public String display() {
            if (step >= 1) return String.valueOf(i());
            return String.format(java.util.Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", value);
        }
    }

    public static class Mode extends Setting<String> {
        public final List<String> modes;

        public Mode(String name, String value, String... modes) {
            super(name, value);
            this.modes = List.of(modes);
        }

        @Override
        public void set(String v) {
            if (modes.contains(v)) value = v;
        }

        public boolean is(String mode) { return value.equals(mode); }

        public void cycle(int direction) {
            value = modes.get(Math.floorMod(modes.indexOf(value) + direction, modes.size()));
        }

        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement json) { set(json.getAsString()); }
    }

    /** Free text value, e.g. an application id. */
    public static class Text extends Setting<String> {
        public Text(String name, String value) { super(name, value); }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement json) { set(json.getAsString()); }
    }

    /** RGB color stored as 0xRRGGBB. */
    public static class Color extends Setting<Integer> {
        public static final int[] PALETTE = {
                0x8B5CF6, 0x3B82F6, 0x06B6D4, 0x22C55E, 0xEAB308, 0xF97316, 0xEF4444, 0xEC4899, 0xFFFFFF};

        public Color(String name, int value) { super(name, value); }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement json) { set(json.getAsInt() & 0xFFFFFF); }
    }
}
