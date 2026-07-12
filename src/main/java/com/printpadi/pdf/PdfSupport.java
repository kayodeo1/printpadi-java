package com.printpadi.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Shared load/save helpers for PDFBox 3. Stateless pure utilities.
 */
final class PdfSupport {

    private PdfSupport() {
    }

    /**
     * Load a PDF; reject password-protected files (empty-password open only),
     * matching Django {@code _read_pdf} / {@code _open_pikepdf} without password.
     */
    static PDDocument loadReadable(byte[] pdfBytes, String displayName) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new PdfException(
                    "“" + safeName(displayName) + "” could not be read as a PDF.");
        }
        try {
            // Loader with no password ≡ Django decrypt("") / pikepdf password=""
            PDDocument doc = Loader.loadPDF(pdfBytes);
            if (doc.isEncrypted()) {
                // Encrypted but openable with empty user password — strip on save
                // (Django: is_encrypted and decrypt("") succeeds → allow)
                doc.setAllSecurityToBeRemoved(true);
            }
            return doc;
        } catch (PdfException e) {
            throw e;
        } catch (InvalidPasswordException e) {
            throw new PdfException(
                    "“" + safeName(displayName) + "” is password-protected.", e);
        } catch (IOException e) {
            // Retry explicit empty password in case the no-arg path is pickier
            try {
                PDDocument doc = Loader.loadPDF(pdfBytes, "");
                if (doc.isEncrypted()) {
                    doc.setAllSecurityToBeRemoved(true);
                }
                return doc;
            } catch (InvalidPasswordException ipe) {
                throw new PdfException(
                        "“" + safeName(displayName) + "” is password-protected.", ipe);
            } catch (Exception ignored) {
                // fall through
            }
            throw new PdfException(
                    "“" + safeName(displayName) + "” could not be read as a PDF.", e);
        }
    }

    static PDDocument loadReadable(byte[] pdfBytes) {
        return loadReadable(pdfBytes, "document.pdf");
    }

    static byte[] save(PDDocument doc) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        doc.save(out);
        return out.toByteArray();
    }

    static String safeName(String name) {
        return name == null || name.isBlank() ? "document.pdf" : name;
    }

    static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase();
    }
}
