package dev.anticlient.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

public abstract class Setting {
    public final String id;
    public final String label;

    protected Setting(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public abstract JsonElement save();
    public abstract void load(JsonElement json);

    public static final class Bool extends Setting {
        public boolean value;

        public Bool(String id, String label, boolean value) {
            super(id, label);
            this.value = value;
        }

        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement json) { value = json.getAsBoolean(); }
    }

    public static final class Slider extends Setting {
        public final double min, max, step;
        private double value;

        public Slider(String id, String label, double value, double min, double max, double step) {
            super(id, label);
            this.min = min;
            this.max = max;
            this.step = step;
            set(value);
        }

        public double get() { return value; }

        public void set(double v) {
            if (!Double.isFinite(v)) return;
            value = Math.clamp(Math.round(v / step) * step, min, max);
        }

        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement json) { set(json.getAsDouble()); }
    }

    public static final class Color extends Setting {
        public int value; // RGB

        public Color(String id, String label, int value) {
            super(id, label);
            this.value = value;
        }

        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement json) { value = json.getAsInt() & 0xFFFFFF; }
    }

    public static final class Choice extends Setting {
        private final String[] options;
        public int index;

        public Choice(String id, String label, int index, String... options) {
            super(id, label);
            this.options = options;
            this.index = index;
        }

        public String name() { return options[index]; }
        public void next() { index = (index + 1) % options.length; }

        @Override public JsonElement save() { return new JsonPrimitive(index); }
        @Override public void load(JsonElement json) { index = Math.floorMod(json.getAsInt(), options.length); }
    }

    public static final class Key extends Setting {
        public int code; // -1 = brak

        public Key(String id, String label, int code) {
            super(id, label);
            this.code = code;
        }

        public boolean isDown() {
            return code >= 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
        }

        public String keyName() {
            return code < 0 ? "brak"
                    : InputConstants.Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
        }

        @Override public JsonElement save() { return new JsonPrimitive(code); }
        @Override public void load(JsonElement json) { code = json.getAsInt(); }
    }
}