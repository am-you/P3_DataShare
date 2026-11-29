package fr.datashare.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Am.Yo : stockage local
class LocalStorageServiceTest {

    @TempDir
    Path tempDir;

    private LocalStorageService storageService;

    @BeforeEach
    void setUp() throws Exception {
        storageService = new LocalStorageService(tempDir.toString());
    }

    @Test
    void storeOpenAndDelete() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "a.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));

        storageService.store("abc123", file);
        assertThat(Files.exists(tempDir.resolve("abc123"))).isTrue();

        try (var in = storageService.open("abc123")) {
            assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("hello");
        }

        storageService.delete("abc123");
        assertThat(Files.exists(tempDir.resolve("abc123"))).isFalse();
        storageService.delete("missing"); // no-op
    }

    @Test
    void rejectsPathTraversal() {
        assertThatThrownBy(() -> storageService.open("../outside"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
