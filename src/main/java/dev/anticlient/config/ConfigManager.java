package dev.anticlient.config;

import com.google.gson.*;
import dev.anticlient.module.Module;
import dev.anticlient.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.*;

public final class ConfigManager {
    private static final Logger LOG = LoggerFactory.getLogger("AntiClient");
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("anticlient.json");
    private final ModuleManager modules;

    public ConfigManager(ModuleManager modules) { this.modules = modules; }

    public void load() {
        if (!Files.exists(file)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            for (Module m : modules.all()) {
                if (root.has(m.id())) m.load(root.getAsJsonObject(m.id()));
            }
        } catch (IOException | RuntimeException e) {
            LOG.error("Nie udało się wczytać konfiguracji", e);
            try {
                Files.copy(file, file.resolveSibling("anticlient.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException backupError) {
                LOG.error("Nie udało się zapisać kopii", backupError);
            }
        }
    }

    public void save() {
        JsonObject root = new JsonObject();
        for (Module m : modules.all()) root.add(m.id(), m.save());
        try {
            Path temp = file.resolveSibling("anticlient.json.tmp");
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(root));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.error("Nie udało się zapisać konfiguracji", e);
        }
    }
}