package fr.datashare.file;

import fr.datashare.common.UnsupportedMediaException;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Am.Yo : liste d'extensions dangereuses + double extension (ex. photo.jpg.exe).
 */
public final class FileExtensionPolicy {

    public static final Set<String> FORBIDDEN = Set.of(
            "exe", "com", "bat", "cmd", "cpl", "scr", "msi", "msp", "dll", "sys",
            "js", "jse", "vbs", "vbe", "ws", "wsf", "wsh", "ps1", "psm1",
            "sh", "bash", "zsh", "csh",
            "jar", "war", "ear",
            "php", "phtml", "asp", "aspx", "jsp", "cgi",
            "apk", "deb", "rpm", "pkg", "dmg", "iso",
            "hta", "inf", "reg", "lnk");

    private FileExtensionPolicy() {
    }

    public static void assertAllowed(String originalName) {
        String name = sanitizeFilename(originalName);
        if (name.isBlank()) {
            throw new UnsupportedMediaException("Nom de fichier invalide.");
        }

        String[] parts = name.toLowerCase(Locale.ROOT).split("\\.");
        // Am.Yo : pas d'extension → OK (contrôle contenu ensuite)
        if (parts.length < 2) {
            return;
        }

        // Am.Yo : chaque segment après le nom de base (double extension incluse)
        for (int i = 1; i < parts.length; i++) {
            String segment = parts[i].trim();
            if (segment.isEmpty()) {
                continue;
            }
            if (FORBIDDEN.contains(segment)) {
                throw new UnsupportedMediaException("Extension non autorisée.");
            }
        }
    }

    private static String sanitizeFilename(String originalName) {
        if (originalName == null) {
            return "";
        }
        String name = originalName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        // Am.Yo : ignore chemins type ".."
        name = Arrays.stream(name.split("[/\\\\]"))
                .filter(p -> !p.isBlank() && !".".equals(p) && !"..".equals(p))
                .reduce((a, b) -> b)
                .orElse(name);
        return name;
    }
}
