package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;

/**
 * In-memory fixture builders for PDF unit tests (no binary fixtures on disk).
 */
final class PdfTestSupport {

    private PdfTestSupport() {
    }

    /** Multi-page text PDF of the given page count (A4-ish). */
    static byte[] pdfBytes(int pages) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int i = 0; i < pages; i++) {
                PDPage page = new PDPage(PDRectangle.LETTER);
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 14);
                    cs.newLineAtOffset(72, 720);
                    cs.showText("Page " + (i + 1) + " of " + pages);
                    cs.endText();
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    /** Small solid-colour PNG. */
    static byte[] pngBytes() throws IOException {
        return pngBytes(40, 40, new Color(200, 30, 30, 180));
    }

    static byte[] pngBytes(int w, int h, Color color) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "PNG", out);
        return out.toByteArray();
    }

    /**
     * A photo-like noisy JPEG that does not compress for free — good for size assertions.
     * Mirrors Django {@code noisy_jpeg_bytes}.
     */
    static byte[] noisyJpegBytes(int size) throws IOException {
        Random random = new Random(42);
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        int[] pixels = new int[size * size];
        for (int i = 0; i < pixels.length; i++) {
            int r = random.nextInt(256);
            int gr = random.nextInt(256);
            int b = random.nextInt(256);
            pixels[i] = (r << 16) | (gr << 8) | b;
        }
        img.setRGB(0, 0, size, size, pixels, 0, size);
        return ImagePdfUtils.encodeJpeg(img, 95);
    }

    /** Image-heavy multi-page PDF (embedded JPEGs) for compression tests. */
    static byte[] imageHeavyPdfBytes() throws IOException {
        byte[] jpeg1 = noisyJpegBytes(900);
        byte[] jpeg2 = noisyJpegBytes(700);
        try (PDDocument doc = new PDDocument()) {
            addJpegPage(doc, jpeg1, 900, 900);
            addJpegPage(doc, jpeg2, 700, 700);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    private static void addJpegPage(PDDocument doc, byte[] jpeg, int w, int h)
            throws IOException {
        PDPage page = new PDPage(new PDRectangle(w, h));
        doc.addPage(page);
        PDImageXObject img = JPEGFactory.createFromByteArray(doc, jpeg);
        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            cs.drawImage(img, 0, 0, w, h);
        }
    }
}
