package fr.datashare.file;

import fr.datashare.file.dto.FileSummary;
import fr.datashare.file.dto.UploadResponse;
import fr.datashare.security.CurrentUserService;
import fr.datashare.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

// Am.Yo : dépôt (US01/US07) / historique / suppression
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;
    private final CurrentUserService currentUserService;

    public FileController(FileService fileService, CurrentUserService currentUserService) {
        this.fileService = fileService;
        this.currentUserService = currentUserService;
    }

    // Am.Yo : JWT optionnel — connecté = US01+tags, anonyme = US07
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public UploadResponse upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "expirationDays", required = false) Integer expirationDays,
            @RequestParam(value = "tags", required = false) List<String> tags) {
        User owner = currentUserService.findCurrentUser().orElse(null);
        List<String> tagList = tags == null ? List.of() : tags;
        // Am.Yo : un seul champ "tags" peut arriver en CSV selon les clients
        if (tagList.size() == 1 && tagList.getFirst().contains(",")) {
            tagList = Arrays.stream(tagList.getFirst().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
        }
        return fileService.upload(owner, file, password, expirationDays, tagList);
    }

    // Am.Yo : US05 (+ filtre tag US08)
    @GetMapping
    public List<FileSummary> list(
            @RequestParam(value = "status", required = false, defaultValue = "all") String status,
            @RequestParam(value = "tag", required = false) String tag) {
        return fileService.listMine(currentUserService.requireCurrentUser(), status, tag);
    }

    // Am.Yo : US06
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        fileService.deleteMine(currentUserService.requireCurrentUser(), id);
    }
}
