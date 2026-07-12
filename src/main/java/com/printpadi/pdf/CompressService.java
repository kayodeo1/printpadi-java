package com.printpadi.pdf;

import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Compress a PDF by downscaling and JPEG-re-encoding embedded images.
 * Port of Django {@code tools.pdf_ops.compress} (Pillow-in-pikepdf approach).
 * Levels: {@code light} (85/1800), {@code balanced} (70/1300), {@code strong} (50/950).
 */
public class CompressService {

    /**
     * Compress at the given level (default {@code balanced} if null/unknown).
     */
    public byte[] compress(byte[] pdfBytes, String level) {
        int[] params = CompressionLevels.resolve(level);
        int quality = params[0];
        int maxPx = params[1];
        try (PDDocument doc = PdfSupport.loadReadable(pdfBytes)) {
            for (PDPage page : doc.getPages()) {
                compressResources(doc, page.getResources(), quality, maxPx);
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not compress PDF.", e);
        }
    }

    /** Compress at default {@code balanced} level. */
    public byte[] compress(byte[] pdfBytes) {
        return compress(pdfBytes, CompressionLevels.DEFAULT);
    }

    private void compressResources(
            PDDocument doc, PDResources resources, int quality, int maxPx) throws IOException {
        if (resources == null) {
            return;
        }
        List<COSName> names = new ArrayList<>();
        for (COSName name : resources.getXObjectNames()) {
            names.add(name);
        }
        for (COSName name : names) {
            PDXObject xobject;
            try {
                xobject = resources.getXObject(name);
            } catch (IOException e) {
                continue;
            }
            if (xobject instanceof PDImageXObject image) {
                try {
                    recompressImage(doc, resources, name, image, quality, maxPx);
                } catch (Exception e) {
                    // skip any image we can't safely re-encode (Django does the same)
                }
            } else if (xobject instanceof PDFormXObject form) {
                try {
                    compressResources(doc, form.getResources(), quality, maxPx);
                } catch (Exception e) {
                    // skip nested form resources that fail
                }
            }
        }
    }

    private void recompressImage(
            PDDocument doc,
            PDResources resources,
            COSName name,
            PDImageXObject image,
            int quality,
            int maxPx) throws IOException {
        // Skip transparency / unusual depth — don't risk corrupting
        if (image.getSoftMask() != null) {
            return;
        }
        if (image.getBitsPerComponent() != 8) {
            return;
        }
        // Mask (color-key) also indicates transparency handling we should not touch
        if (image.getCOSObject().containsKey(COSName.MASK)
                || image.getCOSObject().containsKey(COSName.SMASK)) {
            return;
        }

        // Compare against the on-disk (filter-encoded) stream length, like pikepdf read_raw_bytes()
        int originalSize;
        try {
            long len = image.getStream().getLength();
            originalSize = len > 0 && len <= Integer.MAX_VALUE ? (int) len : Integer.MAX_VALUE;
        } catch (Exception e) {
            originalSize = Integer.MAX_VALUE;
        }

        BufferedImage bi;
        try {
            bi = image.getImage();
        } catch (Exception e) {
            return;
        }
        if (bi == null) {
            return;
        }

        bi = ImagePdfUtils.toRgbOrGray(bi);
        bi = ImagePdfUtils.downscale(bi, maxPx);
        byte[] jpegBytes = ImagePdfUtils.encodeJpeg(bi, quality);

        // Keep only if genuinely smaller (Django: len(data) >= len(raw.read_raw_bytes()) → skip)
        if (jpegBytes.length >= originalSize) {
            return;
        }

        PDImageXObject replacement = JPEGFactory.createFromByteArray(doc, jpegBytes);
        resources.put(name, replacement);
    }
}
