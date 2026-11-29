package fr.datashare.file;

import fr.datashare.common.BadRequestException;
import fr.datashare.common.NotFoundException;
import fr.datashare.common.PayloadTooLargeException;
import fr.datashare.common.UnsupportedMediaException;
import fr.datashare.file.dto.FileSummary;
import fr.datashare.file.dto.UploadResponse;
import fr.datashare.storage.StorageService;
import fr.datashare.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

// Am.Yo : dépôt connecté (US01) / anonyme (US07) + tags (US08)
@Service
public class FileService {

    private static final long MAX_BYTES = 1L * 1024 * 1024 * 1024;
    private static final Set<String> FORBIDDEN_EXTENSIONS = Set.of(
            "exe", "bat", "cmd", "sh", "msi", "js", "vbs", "ps1", "jar");

    private final StoredFileRepository storedFileRepository;
    private final StorageService storageService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String frontUrl;

    public FileService(
            StoredFileRepository storedFileRepository,
            StorageService storageService,
            PasswordEncoder passwordEncoder,
            @Value("${datashare.front-url}") String frontUrl) {
        this.storedFileRepository = storedFileRepository;
        this.storageService = storageService;
        this.passwordEncoder = passwordEncoder;
        this.frontUrl = frontUrl.endsWith("/") ? frontUrl.substring(0, frontUrl.length() - 1) : frontUrl;
    }

    @Transactional
    public UploadResponse upload(
            User owner,
            MultipartFile file,
            String password,
            Integer expirationDays,
            List<String> tags) {
        if (file == null) {
            throw new BadRequestException(
                    "Aucun fichier n'a été reçu. Choisissez un fichier avant de téléverser.");
        }
        if (file.isEmpty() || file.getSize() == 0) {
            throw new BadRequestException(
                    "Le fichier que vous essayez d'envoyer est vide (0 octet). Choisissez un autre fichier.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new PayloadTooLargeException("La taille des fichiers est limitée à 1 Go");
        }

        String originalName = file.getOriginalFilename() == null ? "fichier" : file.getOriginalFilename();
        assertAllowedExtension(originalName);

        int days = expirationDays == null ? 7 : expirationDays;
        if (days < 1 || days > 7) {
            throw new BadRequestException("L'expiration doit être entre 1 et 7 jours");
        }
        if (password != null && !password.isBlank() && password.length() < 6) {
            throw new BadRequestException("Le mot de passe du fichier doit faire au moins 6 caractères");
        }

        // Am.Yo : tags réservés aux comptes (US08) ; owner nul = anonyme (US07)
        Set<String> normalizedTags = normalizeTags(tags, owner != null);

        Instant now = Instant.now();
        String storageKey = randomToken(48);
        String downloadToken = randomToken(32);
        String passwordHash = (password == null || password.isBlank())
                ? null
                : passwordEncoder.encode(password);

        StoredFile stored = new StoredFile(
                UUID.randomUUID(),
                owner == null ? null : owner.getId(),
                originalName,
                file.getContentType() == null ? "application/octet-stream" : file.getContentType(),
                file.getSize(),
                storageKey,
                downloadToken,
                passwordHash,
                now.plus(days, ChronoUnit.DAYS),
                now);
        stored.getTags().addAll(normalizedTags);

        storageService.store(storageKey, file);
        storedFileRepository.save(stored);

        return new UploadResponse(
                stored.getId(),
                stored.getOriginalName(),
                stored.getSizeBytes(),
                frontUrl + "/d/" + stored.getDownloadToken(),
                stored.getExpiresAt());
    }

    // Am.Yo : historique du propriétaire (US05) + filtre tag optionnel (US08)
    @Transactional(readOnly = true)
    public List<FileSummary> listMine(User owner, String status, String tag) {
        String filter = status == null || status.isBlank() ? "all" : status.toLowerCase(Locale.ROOT);
        if (!Set.of("all", "active", "expired").contains(filter)) {
            throw new BadRequestException("status doit être all, active ou expired");
        }

        String tagFilter = tag == null ? "" : tag.trim();
        Instant now = Instant.now();
        return storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(owner.getId())
                .stream()
                .filter(file -> matchesStatus(file, filter, now))
                .filter(file -> tagFilter.isEmpty() || file.getTags().contains(tagFilter))
                .map(file -> toSummary(file, now))
                .toList();
    }

    // Am.Yo : suppression physique + métadonnées, 404 si pas propriétaire (US06)
    @Transactional
    public void deleteMine(User owner, UUID fileId) {
        StoredFile stored = storedFileRepository.findById(fileId)
                .filter(file -> file.getPurgedAt() == null)
                .filter(file -> Objects.equals(file.getOwnerId(), owner.getId()))
                .orElseThrow(() -> new NotFoundException("Fichier introuvable"));

        storageService.delete(stored.getStorageKey());
        storedFileRepository.delete(stored);
    }

    // Am.Yo : purge quotidienne des fichiers expirés — disque + purged_at (US10)
    @Transactional
    public int purgeExpired() {
        Instant now = Instant.now();
        List<StoredFile> expired = storedFileRepository.findByExpiresAtBeforeAndPurgedAtIsNull(now);
        for (StoredFile stored : expired) {
            storageService.delete(stored.getStorageKey());
            stored.markPurged(now);
        }
        return expired.size();
    }

    private boolean matchesStatus(StoredFile file, String filter, Instant now) {
        boolean expired = isExpired(file, now);
        return switch (filter) {
            case "active" -> !expired;
            case "expired" -> expired;
            default -> true;
        };
    }

    private boolean isExpired(StoredFile file, Instant now) {
        return file.getPurgedAt() != null || now.isAfter(file.getExpiresAt());
    }

    private FileSummary toSummary(StoredFile file, Instant now) {
        boolean expired = isExpired(file, now);
        return new FileSummary(
                file.getId(),
                file.getOriginalName(),
                file.getSizeBytes(),
                file.getMimeType(),
                file.getCreatedAt(),
                file.getExpiresAt(),
                expired ? "EXPIRED" : "ACTIVE",
                file.isProtected(),
                frontUrl + "/d/" + file.getDownloadToken(),
                List.copyOf(file.getTags()));
    }

    // Am.Yo : tags libres, max 30, sans doublon (US08)
    private Set<String> normalizeTags(List<String> tags, boolean authenticated) {
        if (tags == null || tags.isEmpty()) {
            return Set.of();
        }
        if (!authenticated) {
            throw new BadRequestException("Les tags sont réservés aux utilisateurs connectés (US08).");
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String raw : tags) {
            if (raw == null) {
                continue;
            }
            String label = raw.trim();
            if (label.isEmpty()) {
                continue;
            }
            if (label.length() > 30) {
                throw new BadRequestException("Chaque tag doit faire au plus 30 caractères.");
            }
            if (!normalized.add(label)) {
                throw new BadRequestException("Tag en double pour ce fichier : " + label);
            }
        }
        return normalized;
    }

    private void assertAllowedExtension(String originalName) {
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return;
        }
        String ext = originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (FORBIDDEN_EXTENSIONS.contains(ext)) {
            String allowedList = FORBIDDEN_EXTENSIONS.stream()
                    .sorted()
                    .map(e -> "." + e)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            throw new UnsupportedMediaException(
                    "Extension non autorisée : ." + ext
                            + ". Extensions interdites : " + allowedList + ".");
        }
    }

    // Am.Yo : token URL-safe, longueur fixe
    private String randomToken(int length) {
        byte[] bytes = new byte[length];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return token.length() >= length ? token.substring(0, length) : token;
    }
}
