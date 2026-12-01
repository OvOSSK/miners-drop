// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MiningConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("miners_drop");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("miners-drop.json");
    private static final Settings DEFAULTS = new Settings(true, true, true);
    private static volatile Settings settings = DEFAULTS;

    private MiningConfig() {
    }

    public static Settings get() {
        return settings;
    }

    static void load() {
        try (var reader = Files.newBufferedReader(FILE)) {
            JsonObject data = JsonParser.parseReader(reader).getAsJsonObject();
            settings = new Settings(
                readBoolean(data, "enabled", DEFAULTS.enabled()),
                readBoolean(data, "blockDrops", DEFAULTS.blockDrops()),
                readBoolean(data, "containerDrops", DEFAULTS.containerDrops())
            );
        } catch (NoSuchFileException ignored) {
            settings = DEFAULTS;
        } catch (IOException | JsonParseException | IllegalStateException failure) {
            LOGGER.warn("Could not read {}. Using the default settings.", FILE, failure);
            settings = DEFAULTS;
        }
    }

    public static synchronized void save(Settings updated) throws IOException {
        Path directory = Files.createDirectories(FILE.getParent());
        Path temporary = Files.createTempFile(directory, "miners-drop-", ".tmp");
        try {
            Files.writeString(temporary, GSON.toJson(updated) + System.lineSeparator());
            try {
                Files.move(temporary, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            settings = updated;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static synchronized boolean saveIfUnchanged(Settings expected, Settings updated) throws IOException {
        if (!settings.equals(expected)) {
            return false;
        }
        save(updated);
        return true;
    }

    public static synchronized boolean toggleEnabled() throws IOException {
        Settings updated = settings.withEnabled(!settings.enabled());
        save(updated);
        return updated.enabled();
    }

    private static boolean readBoolean(JsonObject data, String key, boolean fallback) {
        JsonElement value = data.get(key);
        if (value == null) {
            return fallback;
        }
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new JsonParseException("Expected a boolean for " + key);
        }
        return value.getAsBoolean();
    }

    public record Settings(boolean enabled, boolean blockDrops, boolean containerDrops) {
        public Settings withEnabled(boolean enabled) {
            return new Settings(enabled, blockDrops, containerDrops);
        }
    }
}
