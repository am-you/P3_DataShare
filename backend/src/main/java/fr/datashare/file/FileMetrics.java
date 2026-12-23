package fr.datashare.file;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Am.Yo : métriques métier fichiers (uploads, refus, stock, purge, downloads).
 */
@Component
public class FileMetrics {

    private final Counter accepted;
    private final Counter purged;
    private final Counter downloads;
    private final Map<String, Counter> rejected;

    public FileMetrics(MeterRegistry registry, StoredFileRepository files) {
        this.accepted = Counter.builder("datashare.uploads.accepted")
                .description("Fichiers stockés")
                .register(registry);
        this.purged = Counter.builder("datashare.files.purged")
                .description("Fichiers retirés par la purge")
                .register(registry);
        this.downloads = Counter.builder("datashare.downloads")
                .description("Téléchargements réussis")
                .register(registry);
        this.rejected = Map.of(
                "extension", rejectCounter(registry, "extension"),
                "content", rejectCounter(registry, "content"),
                "size", rejectCounter(registry, "size"));
        Gauge.builder("datashare.storage.bytes", files, f -> (double) f.sumActiveBytes())
                .description("Octets encore stockés (non purgés)")
                .register(registry);
        Gauge.builder("datashare.files.active", files, f -> (double) f.countByPurgedAtIsNull())
                .description("Fichiers encore en base (non purgés)")
                .register(registry);
    }

    public void accepted() {
        accepted.increment();
    }

    public void rejected(String reason) {
        rejected.get(reason).increment();
    }

    public void purged(int count) {
        if (count > 0) {
            purged.increment(count);
        }
    }

    public void downloaded() {
        downloads.increment();
    }

    private static Counter rejectCounter(MeterRegistry registry, String reason) {
        return Counter.builder("datashare.uploads.rejected")
                .description("Uploads refusés")
                .tag("reason", reason)
                .register(registry);
    }
}
