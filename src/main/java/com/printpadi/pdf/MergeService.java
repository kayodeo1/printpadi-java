package com.printpadi.pdf;

import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Merge multiple PDFs into one. Port of Django {@code tools.pdf_ops.merge}.
 */
public class MergeService {

    /**
     * Merge PDFs in order. Requires at least two inputs.
     *
     * @param pdfFiles list of PDF byte arrays
     * @return merged PDF bytes
     */
    public byte[] merge(List<byte[]> pdfFiles) {
        if (pdfFiles == null || pdfFiles.isEmpty()) {
            throw new PdfException("Choose a file first.");
        }
        if (pdfFiles.size() < 2) {
            throw new PdfException("Pick at least two PDFs to merge.");
        }
        try {
            // Validate each source is readable / not encrypted
            int i = 0;
            for (byte[] pdf : pdfFiles) {
                String name = "file-" + (++i) + ".pdf";
                try (PDDocument ignored = PdfSupport.loadReadable(pdf, name)) {
                    // validation only
                }
            }

            PDFMergerUtility merger = new PDFMergerUtility();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            merger.setDestinationStream(out);
            for (byte[] pdf : pdfFiles) {
                merger.addSource(new RandomAccessReadBuffer(pdf));
            }
            merger.mergeDocuments(null);
            return out.toByteArray();
        } catch (PdfException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfException("Could not merge PDFs.", e);
        }
    }

    /**
     * Merge PDFs from input streams into the given output stream.
     */
    public void merge(List<InputStream> inputs, OutputStream output) {
        if (inputs == null || inputs.size() < 2) {
            throw new PdfException("Pick at least two PDFs to merge.");
        }
        try {
            PDFMergerUtility merger = new PDFMergerUtility();
            merger.setDestinationStream(output);
            for (InputStream in : inputs) {
                merger.addSource(new RandomAccessReadBuffer(in));
            }
            merger.mergeDocuments(null);
        } catch (IOException e) {
            throw new PdfException("Could not merge PDFs.", e);
        }
    }

    /**
     * Varargs convenience.
     */
    public byte[] merge(byte[]... pdfFiles) {
        if (pdfFiles == null) {
            throw new PdfException("Choose a file first.");
        }
        return merge(List.of(pdfFiles));
    }
}
