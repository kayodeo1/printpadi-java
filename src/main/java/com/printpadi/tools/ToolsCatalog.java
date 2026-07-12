package com.printpadi.tools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Static catalogue of free PDF tools — faithful port of {@code tools.views.TOOLS}
 * and {@code CHAIN_SLUGS}.
 */
public final class ToolsCatalog {

    public static final Map<String, ToolDef> TOOLS;
    public static final Map<String, List<String>> CHAIN_SLUGS;

    static {
        Map<String, ToolDef> tools = new LinkedHashMap<>();
        tools.put("stamp", def(
                "stamp", "💮", "Stamp a document",
                "Design your own stamp and place it exactly where you want on a page.",
                false, ".pdf", true, false, true, List.of()));
        tools.put("compress", def(
                "compress", "🗜️", "Compress PDF",
                "Shrink a PDF — pick how much quality to trade for size.",
                false, ".pdf", false, false, false, List.of(ToolField.levelField())));
        tools.put("merge", def(
                "merge", "🧷", "Merge PDFs",
                "Combine several PDFs into one document.",
                true, ".pdf", false, false, false, List.of()));
        tools.put("split", def(
                "split", "✂️", "Extract pages",
                "Pull out only the pages you need — tap them in the preview.",
                false, ".pdf", false, true, false,
                List.of(new ToolField(
                        "pages", ToolField.Widget.TEXT, "Pages to keep (tap above or type, e.g. 1-3,5)",
                        "1-3,5"))));
        tools.put("images", def(
                "images", "🖼️", "Images to PDF",
                "Turn JPG/PNG photos into a single PDF.",
                true, ".jpg,.jpeg,.png", false, false, false, List.of()));
        tools.put("rotate", def(
                "rotate", "🔄", "Rotate PDF",
                "Fix a document that's sideways or upside-down.",
                false, ".pdf", false, false, false,
                List.of(new ToolField(
                        "angle", ToolField.Widget.SELECT, "Rotate by", null,
                        List.of(
                                new ToolField.Option("90", "90° clockwise"),
                                new ToolField.Option("180", "180°"),
                                new ToolField.Option("270", "90° anti-clockwise"))))));
        tools.put("pagenumbers", def(
                "pagenumbers", "🔢", "Add page numbers",
                "Stamp neat “1 / 12” numbering onto every page.",
                false, ".pdf", false, false, false, List.of()));
        tools.put("watermark", def(
                "watermark", "💧", "Watermark PDF",
                "Stamp faint diagonal text (e.g. DRAFT, your name) across every page.",
                false, ".pdf", false, false, false,
                List.of(new ToolField(
                        "text", ToolField.Widget.TEXT, "Watermark text",
                        "e.g. DRAFT — Ojo Kayode"))));
        tools.put("unlock", def(
                "unlock", "🔓", "Unlock PDF",
                "Remove a password from a PDF you own.",
                false, ".pdf", false, false, false,
                List.of(new ToolField(
                        "password", ToolField.Widget.PASSWORD, "Current PDF password"))));
        tools.put("protect", def(
                "protect", "🔏", "Protect PDF",
                "Add a password so only the right people can open it.",
                false, ".pdf", false, false, false,
                List.of(new ToolField(
                        "password", ToolField.Widget.PASSWORD,
                        "Choose a password (min 4 characters)"))));
        tools.put("compress-image", def(
                "compress-image", "📷", "Compress image",
                "Shrink a JPG/PNG photo (e.g. for portal uploads with size limits).",
                false, ".jpg,.jpeg,.png", false, false, false, List.of(ToolField.levelField())));
        TOOLS = Collections.unmodifiableMap(tools);

        Map<String, List<String>> chain = new LinkedHashMap<>();
        chain.put("pdf", List.of(
                "stamp", "compress", "split", "rotate", "pagenumbers", "watermark", "protect"));
        chain.put("locked-pdf", List.of("unlock"));
        chain.put("image", List.of("compress-image", "images"));
        CHAIN_SLUGS = Collections.unmodifiableMap(chain);
    }

    private ToolsCatalog() {
    }

    public static ToolDef get(String slug) {
        return TOOLS.get(slug);
    }

    public static List<Map.Entry<String, ToolDef>> featured() {
        List<Map.Entry<String, ToolDef>> out = new ArrayList<>();
        for (Map.Entry<String, ToolDef> e : TOOLS.entrySet()) {
            if (e.getValue().isFeatured()) {
                out.add(e);
            }
        }
        return out;
    }

    public static List<Map.Entry<String, ToolDef>> nonFeatured() {
        List<Map.Entry<String, ToolDef>> out = new ArrayList<>();
        for (Map.Entry<String, ToolDef> e : TOOLS.entrySet()) {
            if (!e.getValue().isFeatured()) {
                out.add(e);
            }
        }
        return out;
    }

    /**
     * Follow-up tools for a result kind, excluding the tool just used.
     * {@code kind} is one of {@code pdf}, {@code locked-pdf}, {@code image}.
     */
    public static List<Map.Entry<String, ToolDef>> chainTools(String kind, String excludeSlug) {
        List<String> slugs = CHAIN_SLUGS.getOrDefault(kind, List.of());
        List<Map.Entry<String, ToolDef>> out = new ArrayList<>();
        for (String s : slugs) {
            if (s.equals(excludeSlug)) {
                continue;
            }
            ToolDef def = TOOLS.get(s);
            if (def != null) {
                out.add(Map.entry(s, def));
            }
        }
        return out;
    }

    private static ToolDef def(
            String slug,
            String icon,
            String title,
            String blurb,
            boolean multiple,
            String accept,
            boolean featured,
            boolean pagePicker,
            boolean customStamp,
            List<ToolField> fields) {
        return new ToolDef(
                slug, icon, title, blurb, multiple, accept, featured, pagePicker, customStamp, fields);
    }
}
