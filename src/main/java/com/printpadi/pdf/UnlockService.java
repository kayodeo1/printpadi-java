package com.printpadi.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;

import java.io.IOException;

/**
 * Remove password protection from a PDF given the correct password.
 * Port of Django {@code tools.pdf_ops.unlock}.
 */
public class UnlockService {

    /**
     * @param password current user/owner password (required, non-empty)
     * @return unencrypted PDF bytes
     */
    public byte[] unlock(byte[] pdfBytes, String password) {
        if (password == null || password.isEmpty()) {
            throw new PdfException("Enter the PDF's current password.");
        }
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new PdfException("“document.pdf” could not be read as a PDF.");
        }
        try (PDDocument doc = Loader.loadPDF(pdfBytes, password)) {
            doc.setAllSecurityToBeRemoved(true);
            return PdfSupport.save(doc);
        } catch (InvalidPasswordException e) {
            throw new PdfException("Wrong password for this PDF.", e);
        } catch (IOException e) {
            // PDFBox sometimes wraps wrong password differently
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (msg.contains("password") || msg.contains("cannot decrypt")) {
                throw new PdfException("Wrong password for this PDF.", e);
            }
            throw new PdfException("“document.pdf” could not be read as a PDF.", e);
        }
    }
}
