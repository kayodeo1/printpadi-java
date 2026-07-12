package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;

import java.io.IOException;
import java.util.List;

/**
 * Extract selected pages into a new PDF. Port of Django {@code tools.pdf_ops.extract_pages}.
 */
public class ExtractPagesService {

    /**
     * @param pdfBytes source PDF
     * @param spec     1-indexed range string, e.g. {@code "1-3,5"}
     * @return PDF containing only the selected pages, in the given order
     */
    public byte[] extractPages(byte[] pdfBytes, String spec) {
        try (PDDocument source = PdfSupport.loadReadable(pdfBytes)) {
            int pageCount = source.getNumberOfPages();
            List<Integer> indices = PageRangeParser.parse(spec, pageCount);
            try (PDDocument outDoc = new PDDocument()) {
                for (int idx : indices) {
                    PDPage page = source.getPage(idx);
                    outDoc.importPage(page);
                }
                return PdfSupport.save(outDoc);
            }
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not extract pages.", e);
        }
    }

    /**
     * Extract by explicit 1-based page numbers (duplicates allowed, order preserved).
     */
    public byte[] extractPages(byte[] pdfBytes, List<Integer> pageNumbers1Based) {
        if (pageNumbers1Based == null || pageNumbers1Based.isEmpty()) {
            throw new PdfException("Enter which pages you want, e.g. 1-3,5.");
        }
        try (PDDocument source = PdfSupport.loadReadable(pdfBytes)) {
            int pageCount = source.getNumberOfPages();
            try (PDDocument outDoc = new PDDocument()) {
                for (int oneBased : pageNumbers1Based) {
                    int idx = oneBased - 1;
                    if (idx < 0 || idx >= pageCount) {
                        throw new PdfException(
                                "This document only has " + pageCount + " pages.");
                    }
                    outDoc.importPage(source.getPage(idx));
                }
                return PdfSupport.save(outDoc);
            }
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not extract pages.", e);
        }
    }
}
