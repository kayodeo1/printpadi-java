package com.printpadi.tools;

import com.printpadi.pdf.CompressService;
import com.printpadi.pdf.ExtractPagesService;
import com.printpadi.pdf.ImageCompressorService;
import com.printpadi.pdf.ImagesToPdfService;
import com.printpadi.pdf.MergeService;
import com.printpadi.pdf.PageNumberService;
import com.printpadi.pdf.PdfException;
import com.printpadi.pdf.ProtectService;
import com.printpadi.pdf.RotateService;
import com.printpadi.pdf.StampMergeService;
import com.printpadi.pdf.UnlockService;
import com.printpadi.pdf.WatermarkService;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Dispatches a tool slug to the Phase-1 PDF services. Parameter names, defaults,
 * and validation messages match {@code tools.views._run_tool}.
 */
@ApplicationScoped
public class ToolRunner {

    private final MergeService mergeService = new MergeService();
    private final ExtractPagesService extractPagesService = new ExtractPagesService();
    private final CompressService compressService = new CompressService();
    private final ImagesToPdfService imagesToPdfService = new ImagesToPdfService();
    private final RotateService rotateService = new RotateService();
    private final UnlockService unlockService = new UnlockService();
    private final ProtectService protectService = new ProtectService();
    private final PageNumberService pageNumberService = new PageNumberService();
    private final WatermarkService watermarkService = new WatermarkService();
    private final ImageCompressorService imageCompressorService = new ImageCompressorService();
    private final StampMergeService stampMergeService = new StampMergeService();

    public ToolResult run(String slug, List<ToolInputFile> files, Map<String, String> params)
            throws ToolValidationException {
        if (files == null || files.isEmpty()) {
            throw new ToolValidationException("Choose a file first.");
        }
        for (ToolInputFile f : files) {
            UploadValidator.validate(f);
        }
        String stem = files.get(0).stem();
        try {
            return switch (slug) {
                case "merge" -> runMerge(files);
                case "split" -> runSplit(files.get(0), params.getOrDefault("pages", ""), stem);
                case "compress" -> runCompress(files.get(0), params.getOrDefault("level", "balanced"), stem);
                case "images" -> runImages(files);
                case "rotate" -> runRotate(files.get(0), params.getOrDefault("angle", "90"), stem);
                case "unlock" -> runUnlock(files.get(0), params.getOrDefault("password", ""), stem);
                case "protect" -> runProtect(files.get(0), params.getOrDefault("password", ""), stem);
                case "pagenumbers" -> new ToolResult(
                        pageNumberService.addPageNumbers(files.get(0).getData()),
                        stem + "-numbered.pdf");
                case "watermark" -> new ToolResult(
                        watermarkService.watermark(files.get(0).getData(), params.getOrDefault("text", "")),
                        stem + "-watermarked.pdf");
                case "compress-image" -> runCompressImage(
                        files.get(0), params.getOrDefault("level", "balanced"), stem);
                case "stamp" -> runStamp(files.get(0), params, stem);
                default -> throw new ToolValidationException("Unknown tool.");
            };
        } catch (PdfException e) {
            throw new ToolValidationException(e.getMessage());
        }
    }

    private ToolResult runMerge(List<ToolInputFile> files) throws ToolValidationException {
        if (files.size() < 2) {
            throw new ToolValidationException("Pick at least two PDFs to merge.");
        }
        List<byte[]> pdfs = new ArrayList<>(files.size());
        for (ToolInputFile f : files) {
            pdfs.add(f.getData());
        }
        return new ToolResult(mergeService.merge(pdfs), "merged.pdf");
    }

    private ToolResult runSplit(ToolInputFile file, String pages, String stem) {
        return new ToolResult(
                extractPagesService.extractPages(file.getData(), pages == null ? "" : pages),
                stem + "-pages.pdf");
    }

    private ToolResult runCompress(ToolInputFile file, String level, String stem) {
        return new ToolResult(
                compressService.compress(file.getData(), level),
                stem + "-compressed.pdf");
    }

    private ToolResult runImages(List<ToolInputFile> files) {
        List<byte[]> images = new ArrayList<>(files.size());
        for (ToolInputFile f : files) {
            images.add(f.getData());
        }
        return new ToolResult(imagesToPdfService.imagesToPdf(images), "photos.pdf");
    }

    private ToolResult runRotate(ToolInputFile file, String angleRaw, String stem)
            throws ToolValidationException {
        int angle;
        try {
            angle = Integer.parseInt(angleRaw == null ? "90" : angleRaw.trim());
        } catch (NumberFormatException e) {
            throw new ToolValidationException("Rotation must be 90, 180 or 270 degrees.");
        }
        return new ToolResult(rotateService.rotate(file.getData(), angle), stem + "-rotated.pdf");
    }

    private ToolResult runUnlock(ToolInputFile file, String password, String stem) {
        return new ToolResult(
                unlockService.unlock(file.getData(), password == null ? "" : password),
                stem + "-unlocked.pdf");
    }

    private ToolResult runProtect(ToolInputFile file, String password, String stem) {
        return new ToolResult(
                protectService.protect(file.getData(), password == null ? "" : password),
                stem + "-protected.pdf");
    }

    private ToolResult runCompressImage(ToolInputFile file, String level, String stem) {
        return new ToolResult(
                imageCompressorService.compressImage(file.getData(), level),
                stem + "-compressed.jpg");
    }

    private ToolResult runStamp(ToolInputFile file, Map<String, String> params, String stem)
            throws ToolValidationException {
        String dataUrl = params.getOrDefault("stamp_png", "");
        if (!dataUrl.startsWith("data:image/png;base64,")) {
            throw new ToolValidationException(
                    "Design your stamp first — it appears in the preview box.");
        }
        byte[] png;
        try {
            png = Base64.getDecoder().decode(dataUrl.substring(dataUrl.indexOf(',') + 1));
        } catch (IllegalArgumentException e) {
            throw new ToolValidationException("The stamp image couldn't be read — design it again.");
        }
        if (png.length > 3 * 1024 * 1024) {
            throw new ToolValidationException("The stamp image is too large.");
        }
        int page;
        double x;
        double y;
        double scale;
        try {
            page = Integer.parseInt(params.getOrDefault("page", "1").trim());
            x = Double.parseDouble(params.getOrDefault("x", "0.5").trim());
            y = Double.parseDouble(params.getOrDefault("y", "0.5").trim());
            scale = Double.parseDouble(params.getOrDefault("scale", "0.3").trim());
        } catch (NumberFormatException e) {
            throw new ToolValidationException("Stamp position is invalid — place it again.");
        }
        return new ToolResult(
                stampMergeService.stamp(file.getData(), png, page, x, y, scale),
                stem + "-stamped.pdf");
    }
}
