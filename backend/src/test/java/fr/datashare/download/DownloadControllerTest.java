package fr.datashare.download;

import fr.datashare.download.dto.DownloadInfo;
import fr.datashare.download.dto.DownloadRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DownloadControllerTest {

    @Mock
    private DownloadService downloadService;

    private DownloadController controller;

    @BeforeEach
    void setUp() {
        controller = new DownloadController(downloadService);
    }

    @Test
    void info_delegates() {
        DownloadInfo info = new DownloadInfo("a.txt", 1, "text/plain", Instant.now().plusSeconds(10), false);
        when(downloadService.getInfo("tok")).thenReturn(info);

        assertThat(controller.info("tok").name()).isEqualTo("a.txt");
    }

    @Test
    void download_withAndWithoutBody() {
        when(downloadService.download("tok", null))
                .thenReturn(ResponseEntity.ok(new ByteArrayResource("x".getBytes())));
        when(downloadService.download("tok", "pwd"))
                .thenReturn(ResponseEntity.ok(new ByteArrayResource("x".getBytes())));

        assertThat(controller.download("tok", null).getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(controller.download("tok", new DownloadRequest("pwd")).getStatusCode().is2xxSuccessful()).isTrue();

        verify(downloadService).download("tok", null);
        verify(downloadService).download("tok", "pwd");
    }
}
