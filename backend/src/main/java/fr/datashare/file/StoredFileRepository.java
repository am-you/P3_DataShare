package fr.datashare.file;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Am.Yo : accès base pour les fichiers déposés
public interface StoredFileRepository extends JpaRepository<StoredFile, UUID> {

    Optional<StoredFile> findByDownloadToken(String downloadToken);

    // Am.Yo : historique du propriétaire, y compris expirés/purgés (US05)
    List<StoredFile> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    // Am.Yo : candidats à la purge quotidienne (US10)
    List<StoredFile> findByExpiresAtBeforeAndPurgedAtIsNull(Instant instant);
}
