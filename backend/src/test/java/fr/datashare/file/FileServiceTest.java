package fr.datashare.file;

import fr.datashare.common.BadRequestException;
import fr.datashare.common.NotFoundException;
import fr.datashare.common.PayloadTooLargeException;
import fr.datashare.common.UnsupportedMediaException;
import fr.datashare.storage.StorageService;
import fr.datashare.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Am.Yo : US01 / US05 / US06 / US07 / US08 / US10
@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private StoredFileRepository storedFileRepository;
    @Mock
    private StorageService storageService;
    @Mock
    private PasswordEncoder passwordEncoder;

    private FileService fileService;
    private User owner;

    @BeforeEach
    void setUp() {
        fileService = new FileService(
                storedFileRepository,
                storageService,
                passwordEncoder,
                new FileContentGuard(),
                new FileMetrics(new SimpleMeterRegistry(), storedFileRepository),
                "http://localhost:5173/");
        owner = new User(UUID.randomUUID(), "a@b.c", "hash", Instant.now());
    }

    @Test
    void upload_rejectsNullFile() {
        assertThatThrownBy(() -> fileService.upload(null, null, null, 7, List.of()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Aucun fichier");
    }

    @Test
    void upload_rejectsEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.txt", "text/plain", new byte[0]);

        assertThatThrownBy(() -> fileService.upload(null, empty, null, 7, List.of()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("vide");
    }

    @Test
    void upload_rejectsTooLarge() {
        byte[] big = new byte[1024];
        MockMultipartFile file = new MockMultipartFile("file", "big.bin", "application/octet-stream", big) {
            @Override
            public long getSize() {
                return 2L * 1024 * 1024 * 1024;
            }

            @Override
            public boolean isEmpty() {
                return false;
            }
        };

        assertThatThrownBy(() -> fileService.upload(null, file, null, 7, List.of()))
                .isInstanceOf(PayloadTooLargeException.class);
    }

    @Test
    void upload_rejectsForbiddenExtension() {
        MockMultipartFile exe = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "x".getBytes());

        assertThatThrownBy(() -> fileService.upload(null, exe, null, 7, List.of()))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessage("Extension non autorisée.");
    }

    @Test
    void upload_rejectsInvalidExpiration() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> fileService.upload(null, file, null, 0, List.of()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expiration");
        assertThatThrownBy(() -> fileService.upload(null, file, null, 8, List.of()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void upload_rejectsShortFilePassword() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> fileService.upload(null, file, "12345", 7, List.of()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("6 caractères");
    }

    @Test
    void upload_anonymousHasNoOwner() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());
        when(storedFileRepository.save(any(StoredFile.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = fileService.upload(null, file, null, 3, List.of());

        assertThat(response.downloadUrl()).startsWith("http://localhost:5173/d/");
        ArgumentCaptor<StoredFile> captor = ArgumentCaptor.forClass(StoredFile.class);
        verify(storedFileRepository).save(captor.capture());
        assertThat(captor.getValue().getOwnerId()).isNull();
        verify(storageService).store(eq(captor.getValue().getStorageKey()), eq(file));
    }

    @Test
    void upload_authenticatedWithPasswordAndTags() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());
        when(passwordEncoder.encode("secret1")).thenReturn("BCRYPT");
        when(storedFileRepository.save(any(StoredFile.class))).thenAnswer(inv -> inv.getArgument(0));

        fileService.upload(owner, file, "secret1", 7, Arrays.asList("cours", " devoir ", "", null));

        ArgumentCaptor<StoredFile> captor = ArgumentCaptor.forClass(StoredFile.class);
        verify(storedFileRepository).save(captor.capture());
        assertThat(captor.getValue().getOwnerId()).isEqualTo(owner.getId());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("BCRYPT");
        assertThat(captor.getValue().getTags()).containsExactlyInAnyOrder("cours", "devoir");
        assertThat(captor.getValue().isProtected()).isTrue();
    }

    @Test
    void upload_rejectsDuplicateTags() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> fileService.upload(owner, file, null, 7, List.of("a", "a")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("double");
    }

    @Test
    void upload_rejectsLongTag() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());
        String longTag = "x".repeat(31);

        assertThatThrownBy(() -> fileService.upload(owner, file, null, 7, List.of(longTag)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("30");
    }

    @Test
    void upload_anonymousCannotAddTags() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> fileService.upload(null, file, null, 7, List.of("tag")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("tags");
    }

    @Test
    void upload_allowsFileWithoutExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "README", "text/plain", "hello".getBytes());
        when(storedFileRepository.save(any(StoredFile.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = fileService.upload(owner, file, null, null, List.of());

        assertThat(response.name()).isEqualTo("README");
    }

    @Test
    void listMine_filtersByStatusAndTag() {
        Instant now = Instant.now();
        StoredFile active = stored(
                owner.getId(), "a.txt", now.plusSeconds(3600), null, List.of("cours"));
        StoredFile expired = stored(
                owner.getId(), "b.txt", now.minusSeconds(10), null, List.of("autre"));
        when(storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(owner.getId()))
                .thenReturn(List.of(active, expired));

        assertThat(fileService.listMine(owner, "active", null)).hasSize(1)
                .first().extracting(s -> s.name()).isEqualTo("a.txt");
        assertThat(fileService.listMine(owner, "expired", null)).hasSize(1)
                .first().satisfies(s -> {
                    assertThat(s.status()).isEqualTo("EXPIRED");
                    assertThat(s.downloadUrl()).isNull();
                });
        assertThat(fileService.listMine(owner, "all", "cours")).hasSize(1);
        assertThat(fileService.listMine(owner, null, null)).hasSize(2);
    }

    @Test
    void listMine_rejectsBadStatus() {
        assertThatThrownBy(() -> fileService.listMine(owner, "weird", null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void deleteMine_removesDiskAndRow() {
        UUID id = UUID.randomUUID();
        StoredFile file = stored(owner.getId(), "a.txt", Instant.now().plusSeconds(60), null, List.of());
        when(storedFileRepository.findById(id)).thenReturn(Optional.of(file));

        fileService.deleteMine(owner, id);

        verify(storageService).delete(file.getStorageKey());
        verify(storedFileRepository).delete(file);
    }

    @Test
    void deleteMine_notFoundForOtherOwner() {
        UUID id = UUID.randomUUID();
        StoredFile file = stored(UUID.randomUUID(), "a.txt", Instant.now().plusSeconds(60), null, List.of());
        when(storedFileRepository.findById(id)).thenReturn(Optional.of(file));

        assertThatThrownBy(() -> fileService.deleteMine(owner, id))
                .isInstanceOf(NotFoundException.class);
        verify(storageService, never()).delete(any());
    }

    @Test
    void purgeExpired_deletesStorageAndMarksPurged() {
        StoredFile expired = stored(
                owner.getId(), "old.txt", Instant.now().minusSeconds(60), null, List.of());
        when(storedFileRepository.findByExpiresAtBeforeAndPurgedAtIsNull(any())).thenReturn(List.of(expired));

        int count = fileService.purgeExpired();

        assertThat(count).isEqualTo(1);
        verify(storageService).delete(expired.getStorageKey());
        assertThat(expired.getPurgedAt()).isNotNull();
        assertThat(expired.isExpired()).isTrue();
        verify(storedFileRepository, never()).delete(any());
    }

    @Test
    void purgeExpired_removesAnonymousRow() {
        StoredFile expired = stored(null, "anon.txt", Instant.now().minusSeconds(60), null, List.of());
        when(storedFileRepository.findByExpiresAtBeforeAndPurgedAtIsNull(any())).thenReturn(List.of(expired));

        assertThat(fileService.purgeExpired()).isEqualTo(1);

        verify(storageService).delete(expired.getStorageKey());
        verify(storedFileRepository).delete(expired);
    }

    @Test
    void deleteMine_removesPurgedRow() {
        UUID id = UUID.randomUUID();
        StoredFile purged = stored(
                owner.getId(), "old.txt", Instant.now().minusSeconds(60), Instant.now(), List.of());
        when(storedFileRepository.findById(id)).thenReturn(Optional.of(purged));

        fileService.deleteMine(owner, id);

        verify(storedFileRepository).delete(purged);
    }

    @Test
    void upload_rejectsTooLongFilePassword() {
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> fileService.upload(null, file, "a".repeat(73), 7, List.of()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("trop long");
    }

    private StoredFile stored(
            UUID ownerId, String name, Instant expiresAt, Instant purgedAt, List<String> tags) {
        StoredFile file = new StoredFile(
                UUID.randomUUID(),
                ownerId,
                name,
                "text/plain",
                5,
                "key-" + name,
                "12345678901234567890123456789012",
                null,
                expiresAt,
                Instant.now().minusSeconds(120));
        file.getTags().addAll(tags);
        if (purgedAt != null) {
            file.markPurged(purgedAt);
        }
        return file;
    }
}
