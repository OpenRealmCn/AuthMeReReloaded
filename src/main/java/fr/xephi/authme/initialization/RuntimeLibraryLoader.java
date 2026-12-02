package fr.xephi.authme.initialization;

import com.alessiodp.libby.BukkitLibraryManager;
import com.alessiodp.libby.Library;
import fr.xephi.authme.AuthMe;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/**
 * Downloads runtime libraries on servers that do not understand the {@code libraries}
 * list in plugin.yml, such as Paper 1.8.8.
 */
public final class RuntimeLibraryLoader {

    private static final String CONFIGME_CLASS = "ch.jalu.configme.SettingsManagerImpl";

    private RuntimeLibraryLoader() {
    }

    /**
     * Loads every library declared in plugin.yml when ConfigMe is not already available.
     *
     * @param plugin the plugin instance
     * @param libraryManager the Libby manager
     */
    public static void loadMissing(AuthMe plugin, BukkitLibraryManager libraryManager) {
        if (isPresent(CONFIGME_CLASS)) {
            return;
        }
        plugin.getLogger().info("Loading AuthMe libraries. This server does not load plugin.yml libraries.");
        libraryManager.addMavenCentral();
        try (InputStream input = plugin.getResource("plugin.yml")) {
            if (input == null) {
                plugin.getLogger().severe("plugin.yml is missing from the AuthMe jar");
                return;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                boolean inLibraries = false;
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!inLibraries) {
                        inLibraries = line.startsWith("libraries:");
                        continue;
                    }
                    String trimmed = line.trim();
                    if (trimmed.startsWith("- ")) {
                        loadCoordinate(plugin, libraryManager, trimmed.substring(2).trim());
                    } else if (!trimmed.isEmpty() && !line.startsWith(" ") && !line.startsWith("\t")) {
                        break;
                    }
                }
            }
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not read plugin.yml libraries", ex);
        }
    }

    private static void loadCoordinate(AuthMe plugin, BukkitLibraryManager libraryManager, String coordinate) {
        String[] parts = coordinate.split(":");
        if (parts.length < 3 || parts[0].contains("${")) {
            plugin.getLogger().warning("Skipping library coordinate '" + coordinate + "'");
            return;
        }
        try {
            libraryManager.loadLibrary(Library.builder()
                .groupId(parts[0])
                .artifactId(parts[1])
                .version(parts[2])
                .resolveTransitiveDependencies(true)
                .build());
        } catch (Throwable ex) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load library " + coordinate, ex);
        }
    }

    private static boolean isPresent(String className) {
        try {
            Class.forName(className, false, RuntimeLibraryLoader.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }
}
