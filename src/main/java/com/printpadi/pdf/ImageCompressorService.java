package com.printpadi.pdf;

import java.awt.image.BufferedImage;
import java.io.IOException;

/**
 * Compress a standalone JPG/PNG to a smaller JPEG.
 * Port of Django {@code tools.pdf_ops.compress_image}.
 */
public class ImageCompressorService {

    /**
     * @param imageBytes JPG or PNG bytes
     * @param level      {@code light} / {@code balanced} / {@code strong} (default balanced)
     * @return JPEG bytes, downscaled and re-encoded per level
     */
    public byte[] compressImage(byte[] imageBytes, String level) {
        int[] params = CompressionLevels.resolve(level);
        int quality = params[0];
        int maxPx = params[1];
        try {
            BufferedImage img = ImagePdfUtils.readImage(imageBytes, "image");
            img = ImagePdfUtils.toRgbOrGray(img);
            img = ImagePdfUtils.downscale(img, maxPx);
            return ImagePdfUtils.encodeJpeg(img, quality);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("“image” could not be read as an image.", e);
        }
    }

    /** Compress at the default {@code balanced} level. */
    public byte[] compressImage(byte[] imageBytes) {
        return compressImage(imageBytes, CompressionLevels.DEFAULT);
    }
}
