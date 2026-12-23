package fr.datashare.file;

import fr.datashare.common.UnsupportedMediaException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileExtensionPolicyTest {

    @Test
    void allowsCommonSafeNames() {
        assertThatCode(() -> FileExtensionPolicy.assertAllowed("photo.jpg")).doesNotThrowAnyException();
        assertThatCode(() -> FileExtensionPolicy.assertAllowed("doc.pdf")).doesNotThrowAnyException();
        assertThatCode(() -> FileExtensionPolicy.assertAllowed("README")).doesNotThrowAnyException();
    }

    @Test
    void rejectsForbiddenFinalExtension() {
        assertThatThrownBy(() -> FileExtensionPolicy.assertAllowed("malware.exe"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessage("Extension non autorisée.");
    }

    @Test
    void rejectsDoubleExtension() {
        assertThatThrownBy(() -> FileExtensionPolicy.assertAllowed("invoice.pdf.exe"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessage("Extension non autorisée.");
        assertThatThrownBy(() -> FileExtensionPolicy.assertAllowed("note.exe.txt"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessage("Extension non autorisée.");
    }

    @Test
    void rejectsPathPrefixedDangerousName() {
        assertThatThrownBy(() -> FileExtensionPolicy.assertAllowed("../tmp/run.sh"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessage("Extension non autorisée.");
    }
}
