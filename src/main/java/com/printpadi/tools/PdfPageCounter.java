package com.printpadi.tools;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.IOException;

/** Best-effort page count for tool results (protected PDFs return null). */
public final class PdfPageCounter {

    private PdfPageCounter() {
    }

    /**
     * @return page count, or null if the PDF is encrypted / unreadable
     *         (matches Django: protected PDFs are not printable).
     */
    public static Integer countPages(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return null;
        }
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            if (doc.isEncrypted()) {
                // Try empty password like Django PdfReader path
                try (PDDocument again = Loader.loadPDF(pdfBytes, "")) {
                    if (again.isEncrypted() && again.getCurrentAccessPermission() != null
                            && !again.getCurrentAccessPermission().canExtractContent()) {
                        // still locked for content
                    }
                    return again.getNumberOfPages();
                } catch (IOException e) {
                    return null;
                }
            }
            return doc.getNumberOfPages();
        } catch (IOException e) {
            // password-required or corrupt
            return null;
        }
    }
}
