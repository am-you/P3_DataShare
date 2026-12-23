package fr.datashare.account;

import fr.datashare.file.StoredFile;
import fr.datashare.file.StoredFileRepository;
import fr.datashare.storage.StorageService;
import fr.datashare.user.User;
import fr.datashare.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Am.Yo : suppression de compte — fichiers disque puis user (CASCADE SQL)
@Service
public class AccountService {

    private final StoredFileRepository storedFileRepository;
    private final StorageService storageService;
    private final UserRepository userRepository;

    public AccountService(
            StoredFileRepository storedFileRepository,
            StorageService storageService,
            UserRepository userRepository) {
        this.storedFileRepository = storedFileRepository;
        this.storageService = storageService;
        this.userRepository = userRepository;
    }

    @Transactional
    public void deleteAccount(User user) {
        List<StoredFile> owned = storedFileRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId());
        for (StoredFile file : owned) {
            storageService.delete(file.getStorageKey());
        }
        // Am.Yo : ON DELETE CASCADE sur files / file_tags
        userRepository.delete(user);
    }
}
