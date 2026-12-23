package fr.datashare.account;

import fr.datashare.file.StoredFile;
import fr.datashare.file.StoredFileRepository;
import fr.datashare.storage.StorageService;
import fr.datashare.user.User;
import fr.datashare.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private StoredFileRepository storedFileRepository;
    @Mock
    private StorageService storageService;
    @Mock
    private UserRepository userRepository;

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(storedFileRepository, storageService, userRepository);
    }

    @Test
    void deleteAccount_removesDiskFilesThenUser() {
        User user = new User(UUID.randomUUID(), "user@example.com", "HASH", Instant.now());
        StoredFile file = new StoredFile(
                UUID.randomUUID(),
                user.getId(),
                "doc.pdf",
                "application/pdf",
                10L,
                "key-1",
                "12345678901234567890123456789012",
                null,
                Instant.now().plusSeconds(3600),
                Instant.now());
        when(storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId()))
                .thenReturn(List.of(file));

        accountService.deleteAccount(user);

        verify(storageService).delete("key-1");
        verify(userRepository).delete(user);
    }

    @Test
    void export_returnsEmailAndFileMetadata() {
        Instant created = Instant.parse("2026-12-01T10:00:00Z");
        User user = new User(UUID.randomUUID(), "user@example.com", "HASH", created);
        StoredFile file = new StoredFile(
                UUID.randomUUID(),
                user.getId(),
                "doc.pdf",
                "application/octet-stream",
                10L,
                "key-1",
                "12345678901234567890123456789012",
                null,
                Instant.parse("2026-12-08T10:00:00Z"),
                created);
        when(storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId()))
                .thenReturn(List.of(file));

        AccountExport export = accountService.export(user);

        assertEquals("user@example.com", export.email());
        assertEquals(created, export.createdAt());
        assertEquals(1, export.files().size());
        assertEquals("doc.pdf", export.files().get(0).name());
        assertEquals(false, export.files().get(0).purged());
    }
}
