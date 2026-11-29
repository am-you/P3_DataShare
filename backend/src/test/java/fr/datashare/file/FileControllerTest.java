package fr.datashare.file;

import fr.datashare.file.dto.FileSummary;
import fr.datashare.file.dto.UploadResponse;
import fr.datashare.security.CurrentUserService;
import fr.datashare.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileControllerTest {

    @Mock
    private FileService fileService;
    @Mock
    private CurrentUserService currentUserService;

    private FileController controller;
    private User owner;

    @BeforeEach
    void setUp() {
        controller = new FileController(fileService, currentUserService);
        owner = new User(UUID.randomUUID(), "u@example.com", "hash", Instant.now());
    }

    @Test
    void upload_anonymous() {
        MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes());
        when(currentUserService.findCurrentUser()).thenReturn(Optional.empty());
        when(fileService.upload(isNull(), eq(file), isNull(), eq(7), eq(List.of())))
                .thenReturn(new UploadResponse(UUID.randomUUID(), "a.txt", 1, "http://localhost/d/tok", Instant.now().plusSeconds(10)));

        UploadResponse response = controller.upload(file, null, 7, null);

        assertThat(response.downloadUrl()).contains("/d/");
    }

    @Test
    void upload_splitsCsvTagsForAuthenticated() {
        MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes());
        when(currentUserService.findCurrentUser()).thenReturn(Optional.of(owner));
        when(fileService.upload(eq(owner), eq(file), eq("pwd"), eq(3), any()))
                .thenReturn(new UploadResponse(UUID.randomUUID(), "a.txt", 1, "http://localhost/d/tok", Instant.now().plusSeconds(10)));

        controller.upload(file, "pwd", 3, List.of("a, b, c"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> tags = ArgumentCaptor.forClass(List.class);
        verify(fileService).upload(eq(owner), eq(file), eq("pwd"), eq(3), tags.capture());
        assertThat(tags.getValue()).containsExactly("a", "b", "c");
    }

    @Test
    void listAndDelete_delegate() {
        when(currentUserService.requireCurrentUser()).thenReturn(owner);
        UUID id = UUID.randomUUID();
        when(fileService.listMine(owner, "active", "cours"))
                .thenReturn(List.of(new FileSummary(
                        id, "a.txt", 1, "text/plain", Instant.now(), Instant.now().plusSeconds(10),
                        "ACTIVE", false, "http://localhost/d/tok", List.of("cours"))));

        List<FileSummary> list = controller.list("active", "cours");
        assertThat(list).hasSize(1);

        controller.delete(id);
        verify(fileService).deleteMine(owner, id);
    }
}
