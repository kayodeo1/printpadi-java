package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Shared image load / resize / JPEG encode / image→PDF helpers.
 */
final class ImagePdfUtils {

    private ImagePdfUtils() {
    }

    static BufferedImage readImage(byte[] data, String displayName) {
        if (data == null || data.length == 0) {
            throw new PdfException(
                    "“" + PdfSupport.safeName(displayName) + "” could not be read as an image.");
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
            if (img == null) {
                throw new PdfException(
                        "“" + PdfSupport.safeName(displayName)
                                + "” could not be read as an image.");
            }
            return img;
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException(
                    "“" + PdfSupport.safeName(displayName) + "” could not be read as an image.",
                    e);
        }
    }

    /**
     * Convert to RGB or grayscale (matching Pillow: keep L, convert everything else to RGB).
     */
    static BufferedImage toRgbOrGray(BufferedImage src) {
        int type = src.getType();
        if (type == BufferedImage.TYPE_BYTE_GRAY) {
            return src;
        }
        // Detect single-band gray without alpha
        if (src.getColorModel().getNumColorComponents() == 1
                && src.getColorModel().getNumComponents() == 1) {
            return src;
        }
        BufferedImage rgb = new BufferedImage(
                src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return rgb;
    }

    /**
     * Downscale so the longest side is at most {@code maxPx} (LANCZOS-like bicubic).
     */
    static BufferedImage downscale(BufferedImage src, int maxPx) {
        int w = src.getWidth();
        int h = src.getHeight();
        int longest = Math.max(w, h);
        if (longest <= maxPx) {
            return src;
        }
        double ratio = (double) maxPx / longest;
        int nw = Math.max(1, (int) Math.round(w * ratio));
        int nh = Math.max(1, (int) Math.round(h * ratio));
        int outType = src.getType() == BufferedImage.TYPE_BYTE_GRAY
                ? BufferedImage.TYPE_BYTE_GRAY
                : BufferedImage.TYPE_INT_RGB;
        if (src.getType() == BufferedImage.TYPE_CUSTOM) {
            outType = BufferedImage.TYPE_INT_RGB;
        }
        BufferedImage out = new BufferedImage(nw, nh, outType);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        return out;
    }

    static byte[] encodeJpeg(BufferedImage image, int qualityPercent) throws IOException {
        BufferedImage toWrite = toRgbOrGray(image);
        // JPEG writer needs INT_RGB or BYTE_GRAY
        if (toWrite.getType() != BufferedImage.TYPE_INT_RGB
                && toWrite.getType() != BufferedImage.TYPE_BYTE_GRAY
                && toWrite.getType() != BufferedImage.TYPE_3BYTE_BGR) {
            BufferedImage conv = new BufferedImage(
                    toWrite.getWidth(), toWrite.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = conv.createGraphics();
            g.drawImage(toWrite, 0, 0, null);
            g.dispose();
            toWrite = conv;
        }
        float quality = Math.max(0.01f, Math.min(1f, qualityPercent / 100f));
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG ImageWriter available");
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(toWrite, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    /**
     * Wrap one image as a single-page PDF. Page size matches the image in points
     * (1 pixel = 1 point at 72 DPI), which is the common PDFBox layout; img2pdf
     * defaults to 96 DPI so absolute page dimensions may differ slightly.
     */
    static byte[] imageToSinglePagePdf(byte[] imageBytes, String displayName) {
        BufferedImage img = readImage(imageBytes, displayName);
        try (PDDocument doc = new PDDocument()) {
            addImagePage(doc, img, imageBytes);
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException(
                    "“" + PdfSupport.safeName(displayName)
                            + "” could not be read as an image — is the file corrupted?",
                    e);
        }
    }

    static void addImagePage(PDDocument doc, BufferedImage img, byte[] originalBytes)
            throws IOException {
        float w = img.getWidth();
        float h = img.getHeight();
        PDPage page = new PDPage(new PDRectangle(w, h));
        doc.addPage(page);
        PDImageXObject xobj = createImageXObject(doc, img, originalBytes);
        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            cs.drawImage(xobj, 0, 0, w, h);
        }
    }

    static PDImageXObject createImageXObject(
            PDDocument doc, BufferedImage img, byte[] originalBytes) throws IOException {
        // Prefer embedding original JPEG bytes when the source is already JPEG
        if (originalBytes != null && isJpeg(originalBytes)) {
            return JPEGFactory.createFromByteArray(doc, originalBytes);
        }
        if (img.getColorModel().hasAlpha()) {
            // Flatten alpha onto white for PDF embedding without soft mask complexity
            BufferedImage flat = new BufferedImage(
                    img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = flat.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            g.drawImage(img, 0, 0, null);
            g.dispose();
            return LosslessFactory.createFromImage(doc, flat);
        }
        return LosslessFactory.createFromImage(doc, img);
    }

    static boolean isJpeg(byte[] data) {
        return data != null
                && data.length >= 3
                && (data[0] & 0xFF) == 0xFF
                && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF;
    }

    static boolean isPng(byte[] data) {
        return data != null
                && data.length >= 8
                && (data[0] & 0xFF) == 0x89
                && data[1] == 0x50
                && data[2] == 0x4E
                && data[3] == 0x47;
    }
}
