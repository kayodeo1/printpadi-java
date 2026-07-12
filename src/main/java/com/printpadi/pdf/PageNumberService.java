package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;

/**
 * Add centred bottom page numbers in the form {@code "i / n"}.
 * Port of Django {@code tools.pdf_ops.add_page_numbers}: Helvetica 9, gray 0.35, y=18.
 */
public class PageNumberService {

    private static final float FONT_SIZE = 9f;
    private static final float GRAY = 0.35f;
    private static final float BASELINE_Y = 18f;

    /**
     * Stamp {@code "1 / N"} … {@code "N / N"} on every page, centred at the bottom.
     */
    public byte[] addPageNumbers(byte[] pdfBytes) {
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            int n = doc.getNumberOfPages();
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int i = 0; i < n; i++) {
                PDPage page = doc.getPage(i);
                PDRectangle box = page.getMediaBox();
                float w = box.getWidth();
                String text = (i + 1) + " / " + n;
                float textWidth = font.getStringWidth(text) / 1000f * FONT_SIZE;
                float x = (w / 2f) - (textWidth / 2f);
                // Append content so we don't wipe existing page content
                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                    cs.beginText();
                    cs.setFont(font, FONT_SIZE);
                    cs.setNonStrokingColor(GRAY, GRAY, GRAY);
                    cs.newLineAtOffset(x, BASELINE_Y);
                    cs.showText(text);
                    cs.endText();
                }
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not add page numbers.", e);
        }
    }
}
