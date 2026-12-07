package net.dvmn2.cameramanager.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Player-side settings stored in {@code config/cameramanager.json}. They cannot be overridden by the server.
 *
 * <p>Fields are public and hold defaults. Loaded lazily by {@link #get()}; a damaged file means defaults.
 * Client thread only.
 */
public final class CameraManagerConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("cameramanager");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "cameramanager.json";

    private static CameraManagerConfig instance;

    /** Master switch: when false, all camera effect requests from servers and mods are ignored. */
    public boolean enabled = true;

    /** Intensity multiplier applied to every effect, 0.0..1.0. */
    public float intensity = 1.0f;

    /** When true, roll and position movement are removed, the yaw and pitch swing is strongly limited, and effects are slow and smooth. */
    public boolean reduceMotion = false;

    /** Returns the loaded configuration, reading the file on first use. */
    public static synchronized CameraManagerConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    /** Writes the configuration to disk atomically. */
    public void save() {
        synchronized (CameraManagerConfig.class) {
            Path target = path();
            try {
                Files.createDirectories(target.getParent());
                Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
                Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                LOGGER.warn("Failed to write {}.", target, ex);
            }
        }
    }

    private static CameraManagerConfig load() {
        Path path = path();
        if (!Files.exists(path)) {
            CameraManagerConfig fresh = new CameraManagerConfig();
            fresh.save();
            return fresh;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            CameraManagerConfig loaded = GSON.fromJson(reader, CameraManagerConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                return loaded;
            }
        } catch (IOException | JsonParseException ex) {
            LOGGER.warn("Failed to read {}; using defaults.", path, ex);
        }
        return new CameraManagerConfig();
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private void sanitize() {
        intensity = Float.isNaN(intensity) ? 1.0f : Math.clamp(intensity, 0f, 1f);
    }
}
