package fr.datashare.file.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Am.Yo : ligne d'historique (US05) + tags (US08)
public record FileSummary(
        UUID id,
        String name,
        long sizeBytes,
        String mimeType,
        Instant createdAt,
        Instant expiresAt,
        String status,
        @JsonProperty("protected") boolean passwordProtected,
        String downloadUrl,
        List<String> tags
) {
}
