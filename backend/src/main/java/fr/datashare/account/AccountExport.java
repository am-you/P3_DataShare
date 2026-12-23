package fr.datashare.account;

import java.time.Instant;
import java.util.List;

/**
 * Am.Yo : export des données du compte (email + métadonnées, pas le fichier binaire).
 */
public record AccountExport(String email, Instant createdAt, List<FileItem> files) {

    public record FileItem(
            String name,
            long sizeBytes,
            Instant createdAt,
            Instant expiresAt,
            boolean purged
    ) {
    }
}
