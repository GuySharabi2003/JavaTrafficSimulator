package sim.util;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Extracts bundled resources (SumoConfig and lib) from the JAR
 * to a writable base directory so the app can run standalone.
 */
public final class ResourceExtractor {
    private static final Logger log = LoggerFactory.getLogger(ResourceExtractor.class);
    private static final String BASE_DIR_PROPERTY = "sumo.app.baseDir";
    private static final String DEFAULT_BASE_DIR = ".sumo-traci-demo";
    private static final String SUMO_DIR_NAME = "SumoConfig";
    private static final String LIB_DIR_NAME = "lib";

    private static volatile Path cachedBaseDir;

    private ResourceExtractor() {
    }

    /**
     * Ensures bundled resources are extracted to a writable directory and returns
     * the base directory.
     *
     * @return base directory containing SumoConfig and lib
     */
    public static Path ensureExtracted() {
        if (cachedBaseDir != null) {
            return cachedBaseDir;
        }

        Path baseDir = resolveBaseDir();
        try {
            Files.createDirectories(baseDir);
            Path sumoDir = baseDir.resolve(SUMO_DIR_NAME);
            Path libDir = baseDir.resolve(LIB_DIR_NAME);

            boolean needsExtract = !Files.isDirectory(sumoDir) || isDirEmpty(sumoDir)
                    || !Files.isDirectory(libDir) || isDirEmpty(libDir);
            if (needsExtract) {
                boolean extracted = extractFromJar(baseDir);
                if (!extracted) {
                    copyFromFileSystem(baseDir);
                }
            }

            Files.createDirectories(libDir);
        } catch (Exception e) {
            log.warn("Failed to extract bundled resources", e);
        }

        cachedBaseDir = baseDir;
        System.setProperty(BASE_DIR_PROPERTY, baseDir.toString());
        return baseDir;
    }

    /**
     * Returns the resolved base directory and ensures extraction.
     *
     * @return base directory path
     */
    public static Path getBaseDir() {
        return ensureExtracted();
    }

    private static Path resolveBaseDir() {
        String configured = System.getProperty(BASE_DIR_PROPERTY);
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured);
        }
        String userHome = System.getProperty("user.home");
        return Paths.get(userHome, DEFAULT_BASE_DIR);
    }

    private static boolean isDirEmpty(Path dir) throws IOException {
        try (var stream = Files.list(dir)) {
            return !stream.findFirst().isPresent();
        }
    }

    private static boolean extractFromJar(Path baseDir) {
        Path jarPath = resolveJarPath();
        if (jarPath == null || !Files.isRegularFile(jarPath)) {
            return false;
        }
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!name.startsWith(SUMO_DIR_NAME + "/") && !name.startsWith(LIB_DIR_NAME + "/")) {
                    continue;
                }
                if (entry.isDirectory()) {
                    continue;
                }
                Path target = baseDir.resolve(name);
                Files.createDirectories(target.getParent());
                try (InputStream in = jar.getInputStream(entry)) {
                    Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            return true;
        } catch (Exception e) {
            log.debug("Jar extraction failed", e);
            return false;
        }
    }

    private static Path resolveJarPath() {
        try {
            var location = ResourceExtractor.class.getProtectionDomain().getCodeSource().getLocation();
            if (location == null) {
                return null;
            }
            return Paths.get(location.toURI());
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static void copyFromFileSystem(Path baseDir) {
        Path cwd = Paths.get(System.getProperty("user.dir"));
        Path sumoSrc = cwd.resolve(SUMO_DIR_NAME);
        Path libSrc = cwd.resolve(LIB_DIR_NAME);
        try {
            if (Files.isDirectory(sumoSrc)) {
                copyTree(sumoSrc, baseDir.resolve(SUMO_DIR_NAME));
            }
            if (Files.isDirectory(libSrc)) {
                copyTree(libSrc, baseDir.resolve(LIB_DIR_NAME));
            }
        } catch (Exception e) {
            log.debug("File system copy failed", e);
        }
    }

    private static void copyTree(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path rel = source.relativize(dir);
                Files.createDirectories(target.resolve(rel));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path rel = source.relativize(file);
                Files.createDirectories(target.resolve(rel).getParent());
                Files.copy(file, target.resolve(rel), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
