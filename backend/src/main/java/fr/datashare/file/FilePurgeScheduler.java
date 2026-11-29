package fr.datashare.file;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Am.Yo : tâche planifiée quotidienne — expiration automatique (US10)
@Component
public class FilePurgeScheduler {

    private static final Logger log = LoggerFactory.getLogger(FilePurgeScheduler.class);

    private final FileService fileService;

    public FilePurgeScheduler(FileService fileService) {
        this.fileService = fileService;
    }

    // Am.Yo : tous les jours à 03:00 (heure du serveur)
    @Scheduled(cron = "0 0 3 * * *")
    public void purgeExpiredFiles() {
        int count = fileService.purgeExpired();
        log.info("Purge US10 terminée : {} fichier(s) expiré(s) retiré(s) du stockage", count);
    }
}
