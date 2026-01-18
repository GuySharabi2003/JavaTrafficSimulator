package sim.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility for locating and extracting bundled SUMO config files.
 */
public final class SumoConfigLocator {
    private static final Logger log = LoggerFactory.getLogger(SumoConfigLocator.class);
    private static final String RESOURCE_BASE = "SumoConfig/";
    private static final String RESOURCE_INDEX = "SumoConfig/index.txt";
    private static final String WORKING_DIR_NAME = "SumoConfig";

    private SumoConfigLocator() {
    }

    /**
     * Ensures a physical SumoConfig directory exists on disk and returns it.
     * If no directory exists next to the working dir, it extracts bundled resources
     * into the user home cache directory.
     */
    public static File ensureConfigDir() throws IOException {
        File workingDir = new File(WORKING_DIR_NAME);
        if (workingDir.exists() && workingDir.isDirectory()) {
            return workingDir;
        }

        Path targetDir = Path.of(System.getProperty("user.home"), ".sumo-traci-demo", WORKING_DIR_NAME);
        if (Files.exists(targetDir) && Files.isDirectory(targetDir)) {
            return targetDir.toFile();
        }

        List<String> entries = readIndexEntries();
        if (entries.isEmpty()) {
            throw new IOException("Bundled SUMO config resources not found");
        }

        Files.createDirectories(targetDir);
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        for (String entry : entries) {
            String resourcePath = RESOURCE_BASE + entry;
            try (InputStream in = cl.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    log.warn("Missing bundled resource: {}", resourcePath);
                    continue;
                }
                Path dest = targetDir.resolve(entry);
                Files.createDirectories(dest.getParent());
                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        return targetDir.toFile();
    }

    /**
     * Resolves a configured sumocfg path to a real file on disk.
     * If the configured path does not exist, tries to extract bundled resources.
     */
    public static String resolveSumoConfigPath(String configuredPath) {
        if (configuredPath == null || configuredPath.isBlank()) {
            return configuredPath;
        }
        File cfgFile = new File(configuredPath);
        if (cfgFile.exists()) {
            return cfgFile.getAbsolutePath();
        }
        try {
            File dir = ensureConfigDir();
            File candidate = new File(dir, cfgFile.getName());
            if (candidate.exists()) {
                return candidate.getAbsolutePath();
            }
        } catch (IOException e) {
            log.warn("Failed to extract bundled SUMO config: {}", e.getMessage());
        }
        return configuredPath;
    }

    private static List<String> readIndexEntries() throws IOException {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        try (InputStream in = cl.getResourceAsStream(RESOURCE_INDEX)) {
            if (in == null) {
                return List.of();
            }
            List<String> entries = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }
                    entries.add(trimmed);
                }
            }
            return entries;
        }
    }
}
