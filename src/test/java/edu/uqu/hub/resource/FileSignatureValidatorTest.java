package edu.uqu.hub.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FileSignatureValidatorTest {
    private static byte[] bytes(int... values) {
        byte[] b = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            b[i] = (byte) values[i];
        }
        return b;
    }

    @Test
    void acceptsRealSignatures() {
        assertTrue(FileSignatureValidator.matches("pdf", "%PDF-1.7\n...".getBytes(StandardCharsets.US_ASCII)));
        assertTrue(FileSignatureValidator.matches("docx", bytes(0x50, 0x4B, 0x03, 0x04, 0x14)));
        assertTrue(FileSignatureValidator.matches("pptx", bytes(0x50, 0x4B, 0x03, 0x04, 0x14)));
        assertTrue(FileSignatureValidator.matches("png", bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0)));
        assertTrue(FileSignatureValidator.matches("jpg", bytes(0xFF, 0xD8, 0xFF, 0xE0)));
        assertTrue(FileSignatureValidator.matches("JPEG", bytes(0xFF, 0xD8, 0xFF, 0xE1)));
        assertTrue(FileSignatureValidator.matches("txt", "plain study notes".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsContentThatDoesNotMatchTheExtension() {
        byte[] windowsExecutable = bytes('M', 'Z', 0x90, 0x00, 0x03);
        assertFalse(FileSignatureValidator.matches("pdf", windowsExecutable));
        assertFalse(FileSignatureValidator.matches("png", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII)));
        assertFalse(FileSignatureValidator.matches("docx", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII)));
        assertFalse(FileSignatureValidator.matches("txt", bytes('a', 'b', 0x00, 'c')));
    }

    @Test
    void rejectsEmptyUnknownAndNullInput() {
        assertFalse(FileSignatureValidator.matches("pdf", new byte[0]));
        assertFalse(FileSignatureValidator.matches("pdf", new byte[]{'%', 'P'}));
        assertFalse(FileSignatureValidator.matches("exe", bytes('M', 'Z')));
        assertFalse(FileSignatureValidator.matches(null, bytes(1)));
        assertFalse(FileSignatureValidator.matches("pdf", null));
    }

    @Test
    void fileNameHelpersStripPathsAndFindTheExtension() {
        assertEquals("notes.pdf", ResourceController.sanitizeFileName("../../etc/notes.pdf"));
        assertEquals("notes.pdf", ResourceController.sanitizeFileName("C:\\Users\\me\\notes.pdf"));
        assertEquals("file", ResourceController.sanitizeFileName(null));
        assertEquals("file", ResourceController.sanitizeFileName("   "));
        assertEquals("pdf", ResourceController.extensionOf("a.b.PDF"));
        assertEquals("", ResourceController.extensionOf("noextension"));
    }
}
