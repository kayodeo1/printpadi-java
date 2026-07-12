package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

/**
 * Convert one or more JPG/PNG images into a multi-page PDF (one image per page).
 * Port of Django {@code tools.pdf_ops.images_to_pdf} (img2pdf).
 */
public class ImagesToPdfService {

    /**
     * @param images image byte arrays (JPG or PNG), in page order
     * @return multi-page PDF
     */
    public byte[] imagesToPdf(List<byte[]> images) {
        if (images == null || images.isEmpty()) {
            throw new PdfException(
                    "One of the files couldn't be read as an image — only JPG and PNG are supported.");
        }
        try (PDDocument doc = new PDDocument()) {
            int i = 0;
            for (byte[] imageBytes : images) {
                String name = "image-" + (++i);
                try {
                    BufferedImage img = ImagePdfUtils.readImage(imageBytes, name);
                    ImagePdfUtils.addImagePage(doc, img, imageBytes);
                } catch (PdfException e) {
                    throw new PdfException(
                            "One of the files couldn't be read as an image — only JPG and PNG are supported.",
                            e);
                }
            }
            return PdfSupport.save(doc);
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException(
                    "One of the files couldn't be read as an image — only JPG and PNG are supported.",
                    e);
        }
    }

    public byte[] imagesToPdf(byte[]... images) {
        if (images == null) {
            throw new PdfException(
                    "One of the files couldn't be read as an image — only JPG and PNG are supported.");
        }
        return imagesToPdf(List.of(images));
    }
}
