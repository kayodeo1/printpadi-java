package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;

import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Rotate PDF pages. Port of Django {@code tools.pdf_ops.rotate}, plus optional per-page selection.
 * Angles: 90, 180, 270 (clockwise), matching the Django select options.
 */
public class RotateService {

    /**
     * Rotate every page by the given clockwise angle.
     */
    public byte[] rotate(byte[] pdfBytes, int angle) {
        return rotate(pdfBytes, angle, null);
    }

    /**
     * Rotate selected pages (1-based), or all pages if {@code pageNumbers1Based} is null/empty.
     *
     * @param angle              90, 180, or 270 (clockwise)
     * @param pageNumbers1Based  pages to rotate; null or empty means all pages
     */
    public byte[] rotate(byte[] pdfBytes, int angle, Collection<Integer> pageNumbers1Based) {
        if (angle != 90 && angle != 180 && angle != 270) {
            throw new PdfException("Rotation must be 90, 180 or 270 degrees.");
        }
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            int pageCount = doc.getNumberOfPages();
            Set<Integer> targets = null;
            if (pageNumbers1Based != null && !pageNumbers1Based.isEmpty()) {
                targets = new HashSet<>();
                for (int oneBased : pageNumbers1Based) {
                    if (oneBased < 1 || oneBased > pageCount) {
                        throw new PdfException(
                                "This document only has " + pageCount + " pages.");
                    }
                    targets.add(oneBased - 1);
                }
            }
            for (int i = 0; i < pageCount; i++) {
                if (targets == null || targets.contains(i)) {
                    PDPage page = doc.getPage(i);
                    int current = page.getRotation();
                    page.setRotation((current + angle) % 360);
                }
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not rotate PDF.", e);
        }
    }
}
