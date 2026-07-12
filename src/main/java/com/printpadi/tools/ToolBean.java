package com.printpadi.tools;

import com.printpadi.web.Draft;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.primefaces.model.file.UploadedFile;
import org.primefaces.model.file.UploadedFiles;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Generic tool page (tools/tool.xhtml) + stamp form posts that share the same
 * run pipeline. Port of {@code tools.views.tool}.
 */
@Named("toolBean")
@ViewScoped
public class ToolBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private ToolRunner toolRunner;

    @Inject
    private DraftStore draftStore;

    @Inject
    private ToolResultHolder resultHolder;

    private String slug;
    private ToolDef tool;
    private String error;

    /** Draft index from {@code ?draft=N} (or hidden field). */
    private Integer draftIndex;
    private Draft draft;

    // form fields matching tools.views parameter names
    private String level = "balanced";
    private String pages = "";
    private String angle = "90";
    private String password = "";
    private String text = "";

    // stamp designer
    private String stampPng = "";
    private String page = "1";
    private String x = "0.5";
    private String y = "0.5";
    private String scale = "0.3";

    private UploadedFile uploadedFile;
    private UploadedFiles uploadedFiles;

    public void init() {
        if (slug == null || slug.isBlank()) {
            return;
        }
        tool = ToolsCatalog.get(slug);
        if (tool == null) {
            try {
                FacesContext.getCurrentInstance().getExternalContext()
                        .responseSendError(404, "Unknown tool");
            } catch (IOException ignored) {
                // fall through
            }
            return;
        }
        bindDraft();
    }

    /** Stamp page always uses the stamp tool config. */
    public void prepareStamp() {
        slug = "stamp";
        tool = ToolsCatalog.get("stamp");
        bindDraft();
    }

    private void bindDraft() {
        if (tool == null || draftIndex == null) {
            return;
        }
        Draft d = draftStore.get(draftIndex);
        if (d != null && tool.acceptsExtension(extOf(d))) {
            draft = d;
        } else {
            draftIndex = null;
            draft = null;
        }
    }

    private static String extOf(Draft d) {
        if (d.getExt() != null && !d.getExt().isBlank()) {
            return d.getExt().replaceFirst("^\\.", "").toLowerCase();
        }
        String name = d.getName() == null ? "" : d.getName();
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1).toLowerCase() : "";
    }

    public String run() {
        if (tool == null) {
            error = "Unknown tool.";
            return null;
        }
        try {
            List<ToolInputFile> inputs = resolveInputs();
            long inputSize = 0;
            for (ToolInputFile f : inputs) {
                inputSize += f.getSize();
            }
            ToolResult result = toolRunner.run(slug, inputs, collectParams());
            byte[] bytes = result.getBytes();
            String outName = result.getOutName();

            Integer pageCount = null;
            boolean printable = outName.toLowerCase().endsWith(".pdf");
            if (printable) {
                pageCount = PdfPageCounter.countPages(bytes);
            }
            printable = printable && pageCount != null;

            int pagesForDraft = pageCount != null ? pageCount : 1;
            int downloadIndex = draftStore.add(bytes, outName, pagesForDraft);

            Integer savedPercent = null;
            if (inputSize > 0 && bytes.length < inputSize) {
                savedPercent = (int) Math.round((1.0 - (double) bytes.length / inputSize) * 100.0);
            }

            String kind;
            if (!outName.toLowerCase().endsWith(".pdf")) {
                kind = "image";
            } else if (pageCount == null) {
                kind = "locked-pdf";
            } else {
                kind = "pdf";
            }

            ToolOutcome outcome = ToolOutcome.from(
                    tool, slug, outName, pageCount, printable,
                    bytes.length, savedPercent, downloadIndex, kind);
            resultHolder.setOutcome(outcome);
            return "/tools/result.xhtml?faces-redirect=true";
        } catch (ToolValidationException e) {
            error = e.getMessage();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, error, null));
            return null;
        } catch (IOException e) {
            error = "Could not save the result — please try again.";
            return null;
        }
    }

    private List<ToolInputFile> resolveInputs() throws ToolValidationException, IOException {
        List<ToolInputFile> fromUpload = readUploads();
        if (!fromUpload.isEmpty()) {
            return fromUpload;
        }
        if (draftIndex != null) {
            Draft d = draftStore.get(draftIndex);
            byte[] data = draftStore.readBytes(draftIndex);
            if (d != null && data != null) {
                String name = d.getName();
                String pathExt = d.getExt() == null ? "" : d.getExt().toLowerCase();
                if (!pathExt.isEmpty() && !pathExt.startsWith(".")) {
                    pathExt = "." + pathExt;
                }
                if (!pathExt.isEmpty() && !name.toLowerCase().endsWith(pathExt)) {
                    int dot = name.lastIndexOf('.');
                    String stem = dot > 0 ? name.substring(0, dot) : name;
                    name = stem + pathExt;
                }
                return List.of(new ToolInputFile(name, data));
            }
        }
        throw new ToolValidationException("Choose a file first.");
    }

    private List<ToolInputFile> readUploads() throws IOException {
        List<ToolInputFile> out = new ArrayList<>();
        if (tool != null && tool.isMultiple() && uploadedFiles != null
                && uploadedFiles.getFiles() != null) {
            for (UploadedFile uf : uploadedFiles.getFiles()) {
                if (uf != null && uf.getContent() != null && uf.getContent().length > 0) {
                    out.add(new ToolInputFile(uf.getFileName(), uf.getContent()));
                }
            }
        } else if (uploadedFile != null && uploadedFile.getContent() != null
                && uploadedFile.getContent().length > 0) {
            out.add(new ToolInputFile(uploadedFile.getFileName(), uploadedFile.getContent()));
        }
        return out;
    }

    private Map<String, String> collectParams() {
        Map<String, String> p = new HashMap<>();
        p.put("level", level);
        p.put("pages", pages);
        p.put("angle", angle);
        p.put("password", password);
        p.put("text", text);
        p.put("stamp_png", stampPng);
        p.put("page", page);
        p.put("x", x);
        p.put("y", y);
        p.put("scale", scale);
        return p;
    }

    public String clearDraft() {
        draft = null;
        draftIndex = null;
        return null;
    }

    // --- accessors --------------------------------------------------------

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public ToolDef getTool() {
        return tool;
    }

    public String getError() {
        return error;
    }

    public Integer getDraftIndex() {
        return draftIndex;
    }

    public void setDraftIndex(Integer draftIndex) {
        this.draftIndex = draftIndex;
    }

    public Draft getDraft() {
        return draft;
    }

    public boolean isUsingDraft() {
        return draft != null;
    }

    /** Absolute-from-context URL for pdf.js when continuing from a draft, else empty. */
    public String getDraftFileUrl() {
        if (draft == null || draftIndex == null) {
            return "";
        }
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null) {
            return "/api/tools/draft/" + draftIndex;
        }
        return fc.getExternalContext().getRequestContextPath() + "/api/tools/draft/" + draftIndex;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getPages() {
        return pages;
    }

    public void setPages(String pages) {
        this.pages = pages;
    }

    public String getAngle() {
        return angle;
    }

    public void setAngle(String angle) {
        this.angle = angle;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getStampPng() {
        return stampPng;
    }

    public void setStampPng(String stampPng) {
        this.stampPng = stampPng;
    }

    public String getPage() {
        return page;
    }

    public void setPage(String page) {
        this.page = page;
    }

    public String getX() {
        return x;
    }

    public void setX(String x) {
        this.x = x;
    }

    public String getY() {
        return y;
    }

    public void setY(String y) {
        this.y = y;
    }

    public String getScale() {
        return scale;
    }

    public void setScale(String scale) {
        this.scale = scale;
    }

    public UploadedFile getUploadedFile() {
        return uploadedFile;
    }

    public void setUploadedFile(UploadedFile uploadedFile) {
        this.uploadedFile = uploadedFile;
    }

    public UploadedFiles getUploadedFiles() {
        return uploadedFiles;
    }

    public void setUploadedFiles(UploadedFiles uploadedFiles) {
        this.uploadedFiles = uploadedFiles;
    }

    /** Field value by name for the generic tool form. */
    public String fieldValue(String name) {
        return switch (name) {
            case "level" -> level;
            case "pages" -> pages;
            case "angle" -> angle;
            case "password" -> password;
            case "text" -> text;
            default -> "";
        };
    }

    public void setFieldValue(String name, String value) {
        switch (name) {
            case "level" -> level = value;
            case "pages" -> pages = value;
            case "angle" -> angle = value;
            case "password" -> password = value;
            case "text" -> text = value;
            default -> {
            }
        }
    }
}
