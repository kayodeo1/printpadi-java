package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.image.BufferedImage;
import java.io.IOException;

/**
 * Draw a PNG stamp onto a chosen PDF page.
 * <p>
 * Low-level API uses PDF points (bottom-left origin), matching reportlab
 * {@code canvas.drawImage(img, x, y, width, height)}.
 * <p>
 * Also exposes the Django-compatible fractional API used by the stamp designer
 * ({@code x}/{@code y} as centre fractions from top-left, {@code scale} as
 * stamp width / page width).
 */
public class StampMergeService {

    /**
     * Draw a PNG at absolute PDF coordinates on page {@code pageNumber} (1-based).
     *
     * @param pdfBytes    source PDF
     * @param pngBytes    stamp image (PNG preferred; any ImageIO format accepted)
     * @param pageNumber  1-based page index
     * @param x           lower-left x of the stamp in PDF points
     * @param y           lower-left y of the stamp in PDF points
     * @param width       stamp width in PDF points
     * @param height      stamp height in PDF points
     */
    public byte[] drawImage(
            byte[] pdfBytes,
            byte[] pngBytes,
            int pageNumber,
            float x,
            float y,
            float width,
            float height) {
        BufferedImage stamp = loadStamp(pngBytes);
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            int pageCount = doc.getNumberOfPages();
            if (pageNumber < 1 || pageNumber > pageCount) {
                throw new PdfException("This document only has " + pageCount + " pages.");
            }
            PDPage page = doc.getPage(pageNumber - 1);
            PDImageXObject xobj = LosslessFactory.createFromImage(doc, stamp);
            try (PDPageContentStream cs = new PDPageContentStream(
                    doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                cs.drawImage(xobj, x, y, width, height);
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not stamp PDF.", e);
        }
    }

    /**
     * Django {@code tools.pdf_ops.stamp} semantics:
     * <ul>
     *   <li>{@code x}/{@code y} — stamp centre as fractions of page size from the TOP-left</li>
     *   <li>{@code scale} — stamp width as a fraction of page width (0.03–0.9)</li>
     * </ul>
     */
    public byte[] stamp(
            byte[] pdfBytes,
            byte[] pngBytes,
            int pageNumber,
            double x,
            double y,
            double scale) {
        BufferedImage stampImg = loadStamp(pngBytes);
        if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1 && scale >= 0.03 && scale <= 0.9)) {
            throw new PdfException("Stamp position is out of range — place it again.");
        }
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            int pageCount = doc.getNumberOfPages();
            if (pageNumber < 1 || pageNumber > pageCount) {
                throw new PdfException("This document only has " + pageCount + " pages.");
            }
            PDPage page = doc.getPage(pageNumber - 1);
            PDRectangle box = page.getMediaBox();
            float w = box.getWidth();
            float h = box.getHeight();
            float stampW = (float) (w * scale);
            float stampH = stampW * stampImg.getHeight() / (float) stampImg.getWidth();
            float pdfX = (float) (x * w - stampW / 2.0);
            float pdfY = (float) (h - y * h - stampH / 2.0);

            PDImageXObject xobj = LosslessFactory.createFromImage(doc, stampImg);
            try (PDPageContentStream cs = new PDPageContentStream(
                    doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                cs.drawImage(xobj, pdfX, pdfY, stampW, stampH);
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not stamp PDF.", e);
        }
    }

    private static BufferedImage loadStamp(byte[] pngBytes) {
        try {
            BufferedImage img = ImagePdfUtils.readImage(pngBytes, "stamp");
            // Preserve ARGB for transparent stamps when possible
            return img;
        } catch (PdfException e) {
            throw new PdfException("The stamp image is invalid — design it again.", e);
        }
    }
}
