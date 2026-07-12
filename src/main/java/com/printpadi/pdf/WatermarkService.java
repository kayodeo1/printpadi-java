package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;

import java.io.IOException;

/**
 * Diagonal semi-transparent text watermark on every page.
 * Port of Django {@code tools.pdf_ops.watermark}: Helvetica-Bold 42, gray 0.75, alpha 0.25, 45°.
 */
public class WatermarkService {

    private static final float FONT_SIZE = 42f;
    private static final float GRAY = 0.75f;
    private static final float ALPHA = 0.25f;
    private static final float ROTATION_DEGREES = 45f;

    /**
     * @param text watermark text (required, max 60 chars after strip)
     */
    public byte[] watermark(byte[] pdfBytes, String text) {
        String t = text == null ? "" : text.strip();
        if (t.isEmpty()) {
            throw new PdfException("Enter the watermark text.");
        }
        if (t.length() > 60) {
            throw new PdfException("Keep the watermark under 60 characters.");
        }
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
            gs.setNonStrokingAlphaConstant(ALPHA);
            gs.setAlphaSourceFlag(true);

            for (PDPage page : doc.getPages()) {
                PDRectangle box = page.getMediaBox();
                float w = box.getWidth();
                float h = box.getHeight();
                float textWidth = font.getStringWidth(t) / 1000f * FONT_SIZE;

                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                    cs.saveGraphicsState();
                    cs.setGraphicsStateParameters(gs);
                    cs.setNonStrokingColor(GRAY, GRAY, GRAY);
                    // Centre of page, rotate 45° (matches reportlab translate + rotate)
                    cs.transform(Matrix.getTranslateInstance(w / 2f, h / 2f));
                    cs.transform(Matrix.getRotateInstance(
                            Math.toRadians(ROTATION_DEGREES), 0, 0));
                    cs.beginText();
                    cs.setFont(font, FONT_SIZE);
                    cs.newLineAtOffset(-textWidth / 2f, -FONT_SIZE / 3f);
                    cs.showText(t);
                    cs.endText();
                    cs.restoreGraphicsState();
                }
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not apply watermark.", e);
        }
    }
}
