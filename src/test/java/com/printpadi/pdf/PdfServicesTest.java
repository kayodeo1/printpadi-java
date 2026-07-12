package com.printpadi.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behavioural tests ported from Django {@code tools/tests.py} for the PDF engine.
 */
class PdfServicesTest {

    private MergeService mergeService;
    private ExtractPagesService extractPagesService;
    private RotateService rotateService;
    private PageNumberService pageNumberService;
    private WatermarkService watermarkService;
    private UnlockService unlockService;
    private ProtectService protectService;
    private ImagesToPdfService imagesToPdfService;
    private CompressService compressService;
    private ImageCompressorService imageCompressorService;
    private StampMergeService stampMergeService;
    private NormalizeService normalizeService;

    @BeforeEach
    void setUp() {
        mergeService = new MergeService();
        extractPagesService = new ExtractPagesService();
        rotateService = new RotateService();
        pageNumberService = new PageNumberService();
        watermarkService = new WatermarkService();
        unlockService = new UnlockService();
        protectService = new ProtectService();
        imagesToPdfService = new ImagesToPdfService();
        compressService = new CompressService();
        imageCompressorService = new ImageCompressorService();
        stampMergeService = new StampMergeService();
        normalizeService = new NormalizeService();
    }

    // ── Merge ──────────────────────────────────────────────────────────

    @Test
    void mergeCombinesInOrder() throws Exception {
        byte[] a = PdfTestSupport.pdfBytes(2);
        byte[] b = PdfTestSupport.pdfBytes(3);
        byte[] merged = mergeService.merge(a, b);
        try (PDDocument doc = Loader.loadPDF(merged)) {
            assertEquals(5, doc.getNumberOfPages());
        }
    }

    @Test
    void mergeNeedsTwoFiles() {
        PdfException ex = assertThrows(PdfException.class,
                () -> mergeService.merge(PdfTestSupport.pdfBytes(1)));
        assertTrue(ex.getMessage().contains("at least two"));
    }

    // ── Extract / split ────────────────────────────────────────────────

    @Test
    void extractPagesKeepsSelection() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(5);
        byte[] out = extractPagesService.extractPages(src, "1-2,4");
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertEquals(3, doc.getNumberOfPages());
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("Page 1"));
            assertTrue(text.contains("Page 2"));
            assertTrue(text.contains("Page 4"));
            assertFalse(text.contains("Page 3 of"));
            assertFalse(text.contains("Page 5"));
        }
    }

    @Test
    void extractRejectsOutOfRange() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(2);
        PdfException ex = assertThrows(PdfException.class,
                () -> extractPagesService.extractPages(src, "1-9"));
        assertTrue(ex.getMessage().contains("only has 2 pages"));
    }

    @Test
    void extractByExplicitList() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(4);
        byte[] out = extractPagesService.extractPages(src, List.of(2, 4));
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertEquals(2, doc.getNumberOfPages());
        }
    }

    // ── Rotate ─────────────────────────────────────────────────────────

    @Test
    void rotateSetsRotationOnAllPages() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(2);
        byte[] out = rotateService.rotate(src, 90);
        try (PDDocument doc = Loader.loadPDF(out)) {
            for (PDPage page : doc.getPages()) {
                assertEquals(90, page.getRotation());
            }
        }
    }

    @Test
    void rotatePerPageOnlyAffectsSelected() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(3);
        byte[] out = rotateService.rotate(src, 180, List.of(2));
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertEquals(0, doc.getPage(0).getRotation());
            assertEquals(180, doc.getPage(1).getRotation());
            assertEquals(0, doc.getPage(2).getRotation());
        }
    }

    @Test
    void rotateRejectsBadAngle() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(1);
        PdfException ex = assertThrows(PdfException.class,
                () -> rotateService.rotate(src, 45));
        assertTrue(ex.getMessage().contains("90, 180 or 270"));
    }

    // ── Page numbers ───────────────────────────────────────────────────

    @Test
    void pageNumbersStamped() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(2);
        byte[] out = pageNumberService.addPageNumbers(src);
        try (PDDocument doc = Loader.loadPDF(out)) {
            String p1 = pageText(doc, 1);
            String p2 = pageText(doc, 2);
            assertTrue(p1.contains("1 / 2"), "page1=" + p1);
            assertTrue(p2.contains("2 / 2"), "page2=" + p2);
        }
    }

    // ── Watermark ──────────────────────────────────────────────────────

    @Test
    void watermarkOnEveryPage() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(3);
        byte[] out = watermarkService.watermark(src, "DRAFT COPY");
        try (PDDocument doc = Loader.loadPDF(out)) {
            for (int i = 1; i <= 3; i++) {
                // Rotated text may extract with line breaks (e.g. "DRAFT C\nOPY")
                String normalized = pageText(doc, i).replaceAll("\\s+", "");
                assertTrue(normalized.contains("DRAFTCOPY"), "page " + i + " missing watermark");
            }
        }
    }

    @Test
    void watermarkRequiresText() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(1);
        PdfException ex = assertThrows(PdfException.class,
                () -> watermarkService.watermark(src, "  "));
        assertTrue(ex.getMessage().contains("Enter the watermark text"));
    }

    // ── Protect / Unlock ───────────────────────────────────────────────

    @Test
    void protectThenUnlockRoundtrip() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(3);
        byte[] locked = protectService.protect(src, "secret1");

        // PDFBox 3 refuses to load without the password (throws) — that is encryption
        assertThrows(IOException.class, () -> Loader.loadPDF(locked));

        // Correct password decrypts and yields a readable page count
        try (PDDocument doc = Loader.loadPDF(locked, "secret1")) {
            assertTrue(doc.isEncrypted());
            assertEquals(3, doc.getNumberOfPages());
        }

        byte[] unlocked = unlockService.unlock(locked, "secret1");
        try (PDDocument doc = Loader.loadPDF(unlocked)) {
            assertFalse(doc.isEncrypted());
            assertEquals(3, doc.getNumberOfPages());
        }
    }

    @Test
    void unlockWrongPassword() throws Exception {
        byte[] locked = protectService.protect(PdfTestSupport.pdfBytes(1), "secret1");
        PdfException ex = assertThrows(PdfException.class,
                () -> unlockService.unlock(locked, "wrong"));
        assertTrue(ex.getMessage().contains("Wrong password"));
    }

    @Test
    void protectRequiresDecentPassword() throws Exception {
        PdfException ex = assertThrows(PdfException.class,
                () -> protectService.protect(PdfTestSupport.pdfBytes(1), "ab"));
        assertTrue(ex.getMessage().contains("at least 4 characters"));
    }

    // ── Images → PDF ───────────────────────────────────────────────────

    @Test
    void imagesToPdfPageCount() throws Exception {
        byte[] out = imagesToPdfService.imagesToPdf(
                PdfTestSupport.pngBytes(), PdfTestSupport.pngBytes());
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertEquals(2, doc.getNumberOfPages());
        }
    }

    // ── Compress PDF ───────────────────────────────────────────────────

    @Test
    void compressionLevelsShrinkImageHeavyPdf() throws Exception {
        byte[] original = PdfTestSupport.imageHeavyPdfBytes();
        int light = compressService.compress(original, "light").length;
        int balanced = compressService.compress(original, "balanced").length;
        int strong = compressService.compress(original, "strong").length;

        assertTrue(light < original.length, "light should shrink: " + light + " vs " + original.length);
        assertTrue(balanced < light, "balanced < light: " + balanced + " vs " + light);
        assertTrue(strong < balanced, "strong < balanced: " + strong + " vs " + balanced);

        try (PDDocument doc = Loader.loadPDF(compressService.compress(original, "strong"))) {
            assertEquals(2, doc.getNumberOfPages());
        }
    }

    @Test
    void compressNeverCorruptsTextPdf() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(4);
        byte[] out = compressService.compress(src, "strong");
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertEquals(4, doc.getNumberOfPages());
        }
    }

    // ── Image compressor ───────────────────────────────────────────────

    @Test
    void imageCompressorShrinksAndCapsDimensions() throws Exception {
        byte[] original = PdfTestSupport.noisyJpegBytes(2400);
        byte[] result = imageCompressorService.compressImage(original, "strong");
        assertTrue(result.length < original.length);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(result));
        assertTrue(Math.max(img.getWidth(), img.getHeight()) <= 950);
        // JPEG magic
        assertEquals((byte) 0xFF, result[0]);
        assertEquals((byte) 0xD8, result[1]);
    }

    // ── Stamp ──────────────────────────────────────────────────────────

    @Test
    void stampLandsOnChosenPageOnly() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(3);
        byte[] stampPng = PdfTestSupport.pngBytes(200, 200,
                new java.awt.Color(200, 30, 30, 180));
        byte[] out = stampMergeService.stamp(src, stampPng, 2, 0.7, 0.2, 0.3);
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertEquals(3, doc.getNumberOfPages());
            assertFalse(pageHasImageXObject(doc.getPage(0)));
            assertTrue(pageHasImageXObject(doc.getPage(1)));
            assertFalse(pageHasImageXObject(doc.getPage(2)));
        }
    }

    @Test
    void stampDrawImageAtPdfPoints() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(1);
        byte[] stampPng = PdfTestSupport.pngBytes(50, 50, java.awt.Color.BLUE);
        byte[] out = stampMergeService.drawImage(src, stampPng, 1, 100f, 200f, 50f, 50f);
        try (PDDocument doc = Loader.loadPDF(out)) {
            assertTrue(pageHasImageXObject(doc.getPage(0)));
        }
    }

    @Test
    void stampRejectsOutOfRangePage() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(2);
        byte[] stampPng = PdfTestSupport.pngBytes();
        PdfException ex = assertThrows(PdfException.class,
                () -> stampMergeService.stamp(src, stampPng, 9, 0.5, 0.5, 0.3));
        assertTrue(ex.getMessage().contains("only has 2 pages"));
    }

    @Test
    void stampRejectsBadPosition() throws Exception {
        byte[] src = PdfTestSupport.pdfBytes(1);
        byte[] stampPng = PdfTestSupport.pngBytes();
        PdfException ex = assertThrows(PdfException.class,
                () -> stampMergeService.stamp(src, stampPng, 1, 7, 0.5, 0.3));
        assertTrue(ex.getMessage().contains("out of range"));
    }

    // ── Normalize ──────────────────────────────────────────────────────

    @Test
    void normalizeImageBecomesSinglePagePdf() throws Exception {
        byte[] png = PdfTestSupport.pngBytes();
        NormalizeService.Result r = normalizeService.preparePrintFile(png, "photo.png");
        assertEquals(1, r.getPageCount());
        try (PDDocument doc = Loader.loadPDF(r.getPdfBytes())) {
            assertEquals(1, doc.getNumberOfPages());
        }
    }

    @Test
    void normalizePdfPassthroughWithPageCount() throws Exception {
        byte[] pdf = PdfTestSupport.pdfBytes(4);
        NormalizeService.Result r = normalizeService.preparePrintFile(pdf, "doc.pdf");
        assertEquals(4, r.getPageCount());
        assertEquals(pdf.length, r.getPdfBytes().length);
    }

    @Test
    void normalizeRejectsEncryptedPdf() throws Exception {
        byte[] locked = protectService.protect(PdfTestSupport.pdfBytes(1), "secret1");
        PdfException ex = assertThrows(PdfException.class,
                () -> normalizeService.preparePrintFile(locked, "locked.pdf"));
        assertTrue(ex.getMessage().toLowerCase().contains("password"));
    }

    // ── Page range parser ──────────────────────────────────────────────

    @Test
    void pageRangeParserBasic() {
        assertEquals(List.of(0, 1, 2, 4), PageRangeParser.parse("1-3,5", 10));
    }

    // ── helpers ────────────────────────────────────────────────────────

    private static String pageText(PDDocument doc, int pageOneBased) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(pageOneBased);
        stripper.setEndPage(pageOneBased);
        return stripper.getText(doc);
    }

    private static boolean pageHasImageXObject(PDPage page) throws IOException {
        PDResources resources = page.getResources();
        if (resources == null) {
            return false;
        }
        for (COSName name : resources.getXObjectNames()) {
            PDXObject xo = resources.getXObject(name);
            if (xo instanceof PDImageXObject) {
                return true;
            }
        }
        return false;
    }
}
