package fr.datashare.file;

import fr.datashare.common.UnsupportedMediaException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;

/**
 * Am.Yo : vérification du contenu (magic bytes) — complète le filtre d'extension.
 * Refuse les binaires exécutables / scripts même renommés (.txt avec shebang, etc.).
 */
@Component
public class FileContentGuard {

    private static final int HEAD_SIZE = 512;

    private static final Map<String, byte[][]> EXPECTED_SIGNATURES = Map.of(
            "pdf", new byte[][] {bytes("%PDF")},
            "png", new byte[][] {new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47}},
            "jpg", new byte[][] {new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
            "jpeg", new byte[][] {new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
            "gif", new byte[][] {bytes("GIF87a"), bytes("GIF89a")},
            "webp", new byte[][] {bytes("RIFF")},
            "zip", new byte[][] {new byte[] {0x50, 0x4B, 0x03, 0x04}, new byte[] {0x50, 0x4B, 0x05, 0x06}},
            "docx", new byte[][] {new byte[] {0x50, 0x4B, 0x03, 0x04}},
            "xlsx", new byte[][] {new byte[] {0x50, 0x4B, 0x03, 0x04}},
            "pptx", new byte[][] {new byte[] {0x50, 0x4B, 0x03, 0x04}}
    );

    public void assertSafeContent(MultipartFile file, String originalName) {
        byte[] head = stripBom(readHead(file));
        if (head.length == 0) {
            throw new UnsupportedMediaException("Le contenu du fichier est vide ou illisible.");
        }

        if (startsWith(head, new byte[] {0x4D, 0x5A})) {
            throw new UnsupportedMediaException(
                    "Contenu refusé : binaire Windows (MZ/PE) détecté.");
        }
        if (startsWith(head, new byte[] {0x7F, 0x45, 0x4C, 0x46})) {
            throw new UnsupportedMediaException("Contenu refusé : binaire ELF détecté.");
        }
        if (startsWith(head, new byte[] {(byte) 0xFE, (byte) 0xED, (byte) 0xFA})
                || startsWith(head, new byte[] {(byte) 0xCF, (byte) 0xFA, (byte) 0xED, (byte) 0xFE})) {
            throw new UnsupportedMediaException("Contenu refusé : binaire Mach-O détecté.");
        }
        if (isDangerousScript(head)) {
            throw new UnsupportedMediaException(
                    "Contenu refusé : script exécutable détecté.");
        }

        String ext = extensionOf(originalName);
        if (ext != null && EXPECTED_SIGNATURES.containsKey(ext)) {
            byte[][] expected = EXPECTED_SIGNATURES.get(ext);
            boolean ok = false;
            for (byte[] sig : expected) {
                if (startsWith(head, sig)) {
                    ok = true;
                    break;
                }
            }
            // Am.Yo : WebP = RIFF....WEBP
            if (ok && "webp".equals(ext) && head.length >= 12) {
                ok = head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P';
            }
            if (!ok) {
                throw new UnsupportedMediaException(
                        "Contenu incohérent avec l'extension ." + ext
                                + " (signature fichier non reconnue).");
            }
        }
    }

    private byte[] readHead(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(HEAD_SIZE);
        } catch (IOException ex) {
            throw new UnsupportedMediaException("Impossible de lire le contenu du fichier.");
        }
    }

    /**
     * Am.Yo : tout shebang #! est refusé (y compris renommé en .txt).
     * Couvre #!/bin/bash, #!/usr/bin/env python, espaces après #!, etc.
     */
    static boolean isDangerousScript(byte[] head) {
        int i = 0;
        while (i < head.length && (head[i] == ' ' || head[i] == '\t' || head[i] == '\r' || head[i] == '\n')) {
            i++;
        }
        if (i + 1 >= head.length) {
            return false;
        }
        if (head[i] != '#' || head[i + 1] != '!') {
            return false;
        }
        // Shebang présent → script, quel que soit l'interpréteur
        return true;
    }

    private static byte[] stripBom(byte[] head) {
        if (head.length >= 3
                && (head[0] & 0xFF) == 0xEF
                && (head[1] & 0xFF) == 0xBB
                && (head[2] & 0xFF) == 0xBF) {
            byte[] without = new byte[head.length - 3];
            System.arraycopy(head, 3, without, 0, without.length);
            return without;
        }
        return head;
    }

    private static String extensionOf(String originalName) {
        if (originalName == null) {
            return null;
        }
        String name = originalName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return null;
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static byte[] bytes(String ascii) {
        return ascii.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    }
}
