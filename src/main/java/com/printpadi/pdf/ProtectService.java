package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;

import java.io.IOException;

/**
 * Password-protect a PDF with AES-256. Port of Django {@code tools.pdf_ops.protect}
 * (pikepdf Encryption with user=owner password; AES is pikepdf default).
 */
public class ProtectService {

    private static final int AES_KEY_LENGTH = 256;

    /**
     * @param password user (and owner) password — at least 4 characters
     * @return encrypted PDF bytes
     */
    public byte[] protect(byte[] pdfBytes, String password) {
        if (password == null || password.length() < 4) {
            throw new PdfException("Choose a password of at least 4 characters.");
        }
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            AccessPermission ap = new AccessPermission();
            StandardProtectionPolicy policy =
                    new StandardProtectionPolicy(password, password, ap);
            policy.setEncryptionKeyLength(AES_KEY_LENGTH);
            policy.setPreferAES(true);
            doc.protect(policy);
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not protect PDF.", e);
        }
    }
}
