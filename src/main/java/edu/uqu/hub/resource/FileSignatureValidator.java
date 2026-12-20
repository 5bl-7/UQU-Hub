package edu.uqu.hub.resource;

import java.util.Locale;

/**
 * Checks that the first bytes of an uploaded file match the extension it claims (magic numbers), so a renamed
 * executable or script cannot be stored as "notes.pdf". The extension and the browser-declared MIME type can
 * both be forged; the file content cannot be faked as easily.
 */
public final class FileSignatureValidator {
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] ZIP = {0x50, 0x4B, 0x03, 0x04};                 // docx / pptx are ZIP containers
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private FileSignatureValidator() {}

    /** @param head the first bytes of the file (up to a few KB is enough) */
    public static boolean matches(String extension, byte[] head) {
        if (extension == null || head == null || head.length == 0) {
            return false;
        }
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case "pdf" -> startsWith(head, PDF);
            case "docx", "pptx" -> startsWith(head, ZIP);
            case "png" -> startsWith(head, PNG);
            case "jpg", "jpeg" -> startsWith(head, JPEG);
            case "txt" -> noNullBytes(head);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    /** Plain text must not contain NUL bytes (a strong sign of binary content). */
    private static boolean noNullBytes(byte[] data) {
        for (byte b : data) {
            if (b == 0) {
                return false;
            }
        }
        return true;
    }
}
