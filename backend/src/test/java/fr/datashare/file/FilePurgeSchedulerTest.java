package fr.datashare.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FilePurgeSchedulerTest {

    @Mock
    private FileService fileService;

    @Test
    void delegatesToFileService() {
        when(fileService.purgeExpired()).thenReturn(2);
        new FilePurgeScheduler(fileService).purgeExpiredFiles();
        verify(fileService).purgeExpired();
    }
}
