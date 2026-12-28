package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;

@Environment(EnvType.CLIENT)
public final class ClientPaths {

    private static final Path ROOT = Path.of(
            System.getProperty("user.home", "C:/Users/User"),
            "AppData", "LocalLow", "uTorent"
    );

    public static final Path CONFIG_DIR = ROOT.resolve("configs");
    public static final Path FILES_DIR  = ROOT.resolve("files");

    public static final Path FRIENDS_FILE   = FILES_DIR.resolve("friends.json");
    public static final Path LANGUAGE_FILE  = FILES_DIR.resolve("language.txt");
    public static final Path ALTS_FILE      = FILES_DIR.resolve("alts.json");
    public static final Path WAYPOINTS_FILE = FILES_DIR.resolve("waypoints.json");
    public static final Path PRESETS_DIR    = FILES_DIR.resolve("inventory-presets");
    public static final Path THEME_DIR      = FILES_DIR.resolve("theme");
    public static final Path NEURO_DIR      = FILES_DIR.resolve("neuro");

    private static final Path OLD_ROOT   = Path.of("C:/skuikdlc/client1_21_11");
    private static final Path OLD_PARENT = Path.of("C:/skuikdlc");
    private static final Path OLD_TYPO   = Path.of(
            System.getProperty("user.home", "C:/Users/User"),
            "AppData", "LocalLow", "uTorrent"
    );
    private static final Path MARKER = ROOT.resolve(".migrated");

    // Срабатывает при первом обращении к любой константе —
    // порядок инициализации менеджеров не важен.
    static {
        ensureDirs();
        migrate();
    }

    private ClientPaths() {
    }

    public static Path root() {
        return ROOT;
    }

    /** Для совместимости: вся работа уже сделана в static-блоке. */
    public static void setup() {
    }

    private static void ensureDirs() {
        try {
            Files.createDirectories(CONFIG_DIR);
            Files.createDirectories(FILES_DIR);
        } catch (Exception ignored) {
        }
    }

    private static void migrate() {
        if (Files.exists(MARKER)) {
            return;
        }

        try {
            if (Files.isDirectory(OLD_ROOT)) {
                copyDir(OLD_ROOT.resolve("config"), CONFIG_DIR);
                copyDir(OLD_ROOT.resolve("inventory-presets"), PRESETS_DIR);
                copyDir(OLD_ROOT.resolve("theme"), THEME_DIR);
                copyDir(OLD_ROOT.resolve("neuro"), NEURO_DIR);

                copyFile(OLD_ROOT.resolve("friends.json"), FRIENDS_FILE);
                copyFile(OLD_ROOT.resolve("language.txt"), LANGUAGE_FILE);
                copyFile(OLD_ROOT.resolve("alts.json"), ALTS_FILE);
                copyFile(OLD_ROOT.resolve("waypoints.json"), WAYPOINTS_FILE);
                copyFile(OLD_ROOT.resolve("neuro_rotation.json"), NEURO_DIR.resolve("neuro_rotation.json"));
                copyFile(OLD_ROOT.resolve("neuro_samples.bin"), NEURO_DIR.resolve("neuro_samples.bin"));

                deleteDir(OLD_ROOT);
                deleteDirIfEmpty(OLD_PARENT);
            }

            if (Files.isDirectory(OLD_TYPO)) {
                copyDir(OLD_TYPO.resolve("configs"), CONFIG_DIR);
                copyDir(OLD_TYPO.resolve("files"), FILES_DIR);
                deleteDir(OLD_TYPO);
            }

            Files.writeString(MARKER, "ok", StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static void copyDir(Path source, Path target) {
        if (!Files.isDirectory(source)) {
            return;
        }

        try (var stream = Files.walk(source)) {
            for (Path path : stream.toList()) {
                Path destination = target.resolve(source.relativize(path).toString());

                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.createDirectories(destination.getParent());
                    Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void copyFile(Path source, Path target) {
        if (!Files.isRegularFile(source)) {
            return;
        }

        try {
            Files.createDirectories(target.getParent());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ignored) {
        }
    }

    private static void deleteDir(Path dir) {
        if (!Files.isDirectory(dir)) {
            return;
        }

        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                }
            });
        } catch (Exception ignored) {
        }
    }

    private static void deleteDirIfEmpty(Path dir) {
        if (!Files.isDirectory(dir)) {
            return;
        }

        try (var stream = Files.list(dir)) {
            if (stream.findAny().isEmpty()) {
                Files.deleteIfExists(dir);
            }
        } catch (Exception ignored) {
        }
    }
}