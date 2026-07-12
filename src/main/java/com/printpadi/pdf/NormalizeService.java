package com.printpadi.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.IOException;
import java.util.Set;

/**
 * Upload normalization: JPG/PNG → single-page PDF; PDF passthrough with validation.
 * Port of Django {@code printing.files.prepare_print_file} (minus Django file wrapping).
 *
 * <p>Stateless — safe as a {@code @Stateless} EJB with no constructor injection.
 */
public class NormalizeService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    /**
     * Result of normalizing an upload to a print-ready PDF.
     */
    public static final class Result {
        private final byte[] pdfBytes;
        private final String originalFilename;
        private final int pageCount;

        public Result(byte[] pdfBytes, String originalFilename, int pageCount) {
            this.pdfBytes = pdfBytes;
            this.originalFilename = originalFilename;
            this.pageCount = pageCount;
        }

        public byte[] getPdfBytes() {
            return pdfBytes;
        }

        public String getOriginalFilename() {
            return originalFilename;
        }

        public int getPageCount() {
            return pageCount;
        }
    }

    /**
     * Validate and normalise an upload to a print-ready PDF.
     *
     * @param data     raw upload bytes
     * @param filename original filename (used for extension detection and error messages)
     * @return PDF bytes, original filename, and page count
     */
    public Result preparePrintFile(byte[] data, String filename) {
        String ext = PdfSupport.extensionOf(filename);
        String name = PdfSupport.safeName(filename);

        if (IMAGE_EXTENSIONS.contains(ext)) {
            byte[] pdf = ImagePdfUtils.imageToSinglePagePdf(data, name);
            return new Result(pdf, name, 1);
        }

        if ("pdf".equals(ext)) {
            return validatePdf(data, name);
        }

        // Extensionless / misnamed: sniff content
        if (data != null && looksLikePdf(data)) {
            return validatePdf(data, name);
        }
        if (data != null && (ImagePdfUtils.isJpeg(data) || ImagePdfUtils.isPng(data))) {
            byte[] pdf = ImagePdfUtils.imageToSinglePagePdf(data, name);
            return new Result(pdf, name, 1);
        }
        throw new PdfException(
                "“" + name + "”: only PDF, JPG and PNG files are supported for now.");
    }

    /**
     * Convenience: normalise by content when the extension is known.
     */
    public Result normalize(byte[] data, String filename) {
        return preparePrintFile(data, filename);
    }

    private Result validatePdf(byte[] data, String name) {
        try (PDDocument doc = PdfSupport.loadReadable(data, name)) {
            int pageCount = doc.getNumberOfPages();
            if (pageCount == 0) {
                throw new PdfException("“" + name + "” has no pages.");
            }
            return new Result(data, name, pageCount);
        } catch (PdfException e) {
            // Re-map generic encrypted message to print-flow wording
            if (e.getMessage() != null && e.getMessage().contains("password-protected")) {
                throw new PdfException(
                        "“" + name
                                + "” is password-protected. Remove the password and try again.");
            }
            throw e;
        } catch (IOException e) {
            throw new PdfException(
                    "“" + name + "” could not be read as a PDF — is the file corrupted?", e);
        }
    }

    private static boolean looksLikePdf(byte[] data) {
        if (data == null || data.length < 5) {
            return false;
        }
        return data[0] == '%' && data[1] == 'P' && data[2] == 'D'
                && data[3] == 'F' && data[4] == '-';
    }
}
