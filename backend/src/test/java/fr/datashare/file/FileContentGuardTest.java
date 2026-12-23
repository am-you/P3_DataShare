package fr.datashare.file;

import fr.datashare.common.UnsupportedMediaException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileContentGuardTest {

    private final FileContentGuard guard = new FileContentGuard();

    @Test
    void acceptsPlainText() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "note.txt", "text/plain", "hello world".getBytes());
        assertThatCode(() -> guard.assertSafeContent(file, "note.txt")).doesNotThrowAnyException();
    }

    @Test
    void acceptsPdfSignature() {
        byte[] pdf = "%PDF-1.4 hello".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", pdf);
        assertThatCode(() -> guard.assertSafeContent(file, "doc.pdf")).doesNotThrowAnyException();
    }

    @Test
    void rejectsMzExecutableDisguisedAsPdf() {
        byte[] mz = new byte[] {0x4D, 0x5A, 0x00, 0x00, 0x01};
        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", mz);
        assertThatThrownBy(() -> guard.assertSafeContent(file, "doc.pdf"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessageContaining("MZ");
    }

    @Test
    void rejectsPdfExtensionWithoutPdfSignature() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "not a pdf".getBytes());
        assertThatThrownBy(() -> guard.assertSafeContent(file, "doc.pdf"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessageContaining("incohérent");
    }

    @Test
    void rejectsShebangScriptEvenAsTxt() {
        byte[] script = "#!/bin/bash\necho boom\n".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "run.txt", "text/plain", script);
        assertThatThrownBy(() -> guard.assertSafeContent(file, "run.txt"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessageContaining("script");
    }

    @Test
    void rejectsEnvShebangAndBom() {
        byte[] bom = new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] script = "#!/usr/bin/env python3\nprint(1)\n".getBytes();
        byte[] withBom = new byte[bom.length + script.length];
        System.arraycopy(bom, 0, withBom, 0, bom.length);
        System.arraycopy(script, 0, withBom, bom.length, script.length);
        MockMultipartFile file = new MockMultipartFile(
                "file", "x.txt", "text/plain", withBom);
        assertThatThrownBy(() -> guard.assertSafeContent(file, "x.txt"))
                .isInstanceOf(UnsupportedMediaException.class)
                .hasMessageContaining("script");
    }
}
