package fr.datashare.download;

import fr.datashare.common.GoneException;
import fr.datashare.common.NotFoundException;
import fr.datashare.common.UnauthorizedException;
import fr.datashare.file.FileMetrics;
import fr.datashare.file.StoredFile;
import fr.datashare.file.StoredFileRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import fr.datashare.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

// Am.Yo : US02
@ExtendWith(MockitoExtension.class)
class DownloadServiceTest {

    @Mock
    private StoredFileRepository storedFileRepository;
    @Mock
    private StorageService storageService;
    @Mock
    private PasswordEncoder passwordEncoder;

    private DownloadService downloadService;

    @BeforeEach
    void setUp() {
        downloadService = new DownloadService(
                storedFileRepository,
                storageService,
                passwordEncoder,
                new FileMetrics(new SimpleMeterRegistry(), storedFileRepository));
    }

    @Test
    void getInfo_returnsMetadata() {
        StoredFile file = activeFile(null);
        when(storedFileRepository.findByDownloadToken("tok")).thenReturn(Optional.of(file));

        var info = downloadService.getInfo("tok");

        assertThat(info.name()).isEqualTo("doc.pdf");
        assertThat(info.protectedFile()).isFalse();
        assertThat(info.sizeBytes()).isEqualTo(4);
    }

    @Test
    void getInfo_notFound() {
        when(storedFileRepository.findByDownloadToken("bad")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> downloadService.getInfo("bad"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getInfo_expired() {
        StoredFile file = expiredFile();
        when(storedFileRepository.findByDownloadToken("tok")).thenReturn(Optional.of(file));

        assertThatThrownBy(() -> downloadService.getInfo("tok"))
                .isInstanceOf(GoneException.class);
    }

    @Test
    void download_withoutPassword() {
        StoredFile file = activeFile(null);
        when(storedFileRepository.findByDownloadToken("tok")).thenReturn(Optional.of(file));
        when(storageService.open(file.getStorageKey())).thenReturn(new ByteArrayInputStream("data".getBytes()));

        ResponseEntity<Resource> response = downloadService.download("tok", null);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getHeaders().getFirst("Content-Disposition")).contains("doc.pdf");
    }

    @Test
    void download_requiresPassword() {
        StoredFile file = activeFile("HASH");
        when(storedFileRepository.findByDownloadToken("tok")).thenReturn(Optional.of(file));

        assertThatThrownBy(() -> downloadService.download("tok", null))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> downloadService.download("tok", "wrong"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void download_withCorrectPassword() {
        StoredFile file = activeFile("HASH");
        when(storedFileRepository.findByDownloadToken("tok")).thenReturn(Optional.of(file));
        when(passwordEncoder.matches("secret1", "HASH")).thenReturn(true);
        when(storageService.open(file.getStorageKey())).thenReturn(new ByteArrayInputStream("data".getBytes()));

        ResponseEntity<Resource> response = downloadService.download("tok", "secret1");

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
    }

    private StoredFile activeFile(String passwordHash) {
        return new StoredFile(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "doc.pdf",
                "application/pdf",
                4,
                "storage",
                "12345678901234567890123456789012",
                passwordHash,
                Instant.now().plusSeconds(3600),
                Instant.now());
    }

    private StoredFile expiredFile() {
        return new StoredFile(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "old.pdf",
                "application/pdf",
                4,
                "storage",
                "12345678901234567890123456789012",
                null,
                Instant.now().minusSeconds(10),
                Instant.now().minusSeconds(100));
    }
}
