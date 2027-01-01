package dev.anticlient.module;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class Module {
    private final String id;
    private final String name;
    private boolean enabled;
    private final List<Setting> settings = new ArrayList<>();
    public final Setting.Key toggleKey; // null = modułu nie można wyłączyć

    public Module(String id, String name, boolean enabled, boolean toggleable) {
        this.id = id;
        this.name = name;
        this.enabled = enabled;
        this.toggleKey = toggleable ? add(new Setting.Key("toggleKey", "Klawisz włącz/wyłącz", -1)) : null;
    }

    protected final <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public String id() { return id; }
    public String name() { return name; }
    public boolean enabled() { return enabled; }
    public List<Setting> settings() { return settings; }

    public void toggle() {
        if (toggleKey != null) enabled = !enabled;
    }

    public JsonObject save() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        for (Setting s : settings) json.add(s.id, s.save());
        return json;
    }

    public void load(JsonObject json) {
        if (toggleKey != null && json.has("enabled")) enabled = json.get("enabled").getAsBoolean();
        for (Setting s : settings) {
            if (json.has(s.id)) s.load(json.get(s.id));
        }
    }
}