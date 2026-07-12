package com.printpadi.tools;

import java.io.Serializable;
import java.util.List;

/** Port of one entry in tools.views.TOOLS. */
public class ToolDef implements Serializable {

    private final String slug;
    private final String icon;
    private final String title;
    private final String blurb;
    private final boolean multiple;
    private final String accept;
    private final boolean featured;
    private final boolean pagePicker;
    private final boolean customStamp;
    private final List<ToolField> fields;

    public ToolDef(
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
        this.slug = slug;
        this.icon = icon;
        this.title = title;
        this.blurb = blurb;
        this.multiple = multiple;
        this.accept = accept;
        this.featured = featured;
        this.pagePicker = pagePicker;
        this.customStamp = customStamp;
        this.fields = fields == null ? List.of() : List.copyOf(fields);
    }

    public String getSlug() {
        return slug;
    }

    public String getIcon() {
        return icon;
    }

    public String getTitle() {
        return title;
    }

    public String getBlurb() {
        return blurb;
    }

    public boolean isMultiple() {
        return multiple;
    }

    public String getAccept() {
        return accept;
    }

    public boolean isFeatured() {
        return featured;
    }

    public boolean isPagePicker() {
        return pagePicker;
    }

    public boolean isCustomStamp() {
        return customStamp;
    }

    public List<ToolField> getFields() {
        return fields;
    }

    /** Short blurb for tool grid cards (Django truncatechars:52). */
    public String getBlurbShort() {
        return truncate(blurb, 52);
    }

    /** Short blurb for chain cards (Django truncatechars:48). */
    public String getBlurbChain() {
        return truncate(blurb, 48);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        if (s.length() <= max) {
            return s;
        }
        if (max <= 1) {
            return "…";
        }
        return s.substring(0, max - 1) + "…";
    }

    /** Whether a file extension (no dot) is accepted by this tool. */
    public boolean acceptsExtension(String ext) {
        if (ext == null || ext.isBlank()) {
            return false;
        }
        String needle = "." + ext.toLowerCase().replaceFirst("^\\.", "");
        for (String part : accept.split(",")) {
            if (part.trim().equalsIgnoreCase(needle)) {
                return true;
            }
        }
        return false;
    }
}
