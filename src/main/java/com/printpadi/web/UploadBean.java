package com.printpadi.web;

import com.printpadi.domain.SiteSettingsLoader;
import com.printpadi.pdf.NormalizeService;
import com.printpadi.pdf.PdfException;
import com.printpadi.storage.StorageKeys;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.primefaces.model.file.UploadedFile;
import org.primefaces.model.file.UploadedFiles;

import java.io.Serializable;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Step 1 backing bean — port of {@code printing.views.upload} +
 * {@code UploadForm}/{@code files.validate_upload}: multiple PDF/JPG/PNG uploads,
 * validated and normalized to print-ready PDFs, stored as session drafts.
 */
@Named("uploadBean")
@ViewScoped
public class UploadBean implements Serializable {

    /** printing.forms.MAX_FILES_PER_ORDER. */
    static final int MAX_FILES_PER_ORDER = 10;
    /** settings.ALLOWED_UPLOAD_EXTENSIONS. */
    static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");

    @Inject
    private DraftStore draftStore;

    @Inject
    private SiteSettingsLoader siteSettings;

    private transient UploadedFiles files;
    private String error;

    /** viewAction guard: orders paused renders the closed page (same URL, like Django). */
    public void checkOpen() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (!siteSettings.load().isOrdersOpen()) {
            Pages.render(fc, "/print/orders_closed");
        }
    }

    public String submit() {
        FacesContext fc = FacesContext.getCurrentInstance();
        error = null;
        List<UploadedFile> uploaded = files == null ? List.of() : files.getFiles();
        if (uploaded.isEmpty()) {
            error = "This field is required.";
            return null;
        }
        if (uploaded.size() > MAX_FILES_PER_ORDER) {
            error = "You can upload at most " + MAX_FILES_PER_ORDER + " files per order.";
            return null;
        }
        long maxBytes = (long) WebEnv.maxUploadMb() * 1024 * 1024;
        NormalizeService normalizer = new NormalizeService();
        try {
            for (UploadedFile file : uploaded) {
                String name = baseName(file.getFileName());
                String ext = extension(name);
                if (!ALLOWED_EXTENSIONS.contains(ext)) {
                    throw new PdfException(
                            "“" + name + "”: only PDF, JPG and PNG files are supported for now.");
                }
                if (file.getSize() > maxBytes) {
                    throw new PdfException(
                            "“" + name + "” is too large — max " + WebEnv.maxUploadMb() + " MB.");
                }
                byte[] content = file.getContent();
                NormalizeService.Result result = normalizer.preparePrintFile(content, name);
                // Images are wrapped into a one-page PDF so every stored draft is a PDF.
                String storedName = StorageKeys.stemOf(name) + ".pdf";
                draftStore.addDraft(result.getPdfBytes(), name, result.getPageCount(),
                        StorageKeys.extensionOf(storedName));
            }
        } catch (PdfException e) {
            error = e.getMessage();
            return null;
        }
        Pages.redirect(fc, "/print/options.xhtml");
        return null;
    }

    private static String baseName(String filename) {
        if (filename == null) {
            return "";
        }
        int slash = Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\'));
        return slash >= 0 ? filename.substring(slash + 1) : filename;
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public UploadedFiles getFiles() {
        return files;
    }

    public void setFiles(UploadedFiles files) {
        this.files = files;
    }

    public String getError() {
        return error;
    }
}
