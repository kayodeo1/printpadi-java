package com.printpadi.tools;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * View model for tools/result.xhtml — everything the result page needs after a
 * successful tool run (Django tools/result.html context).
 */
public class ToolOutcome implements Serializable {

    private static final long serialVersionUID = 1L;

    private String toolSlug;
    private String toolTitle;
    private String toolIcon;
    private String outName;
    private Integer pageCount;
    private boolean printable;
    private long resultKb;
    private Integer savedPercent;
    private int downloadIndex;
    private String resultKind;
    private List<ChainItem> chainTools = new ArrayList<>();

    public static ToolOutcome from(
            ToolDef tool,
            String slug,
            String outName,
            Integer pageCount,
            boolean printable,
            long resultBytes,
            Integer savedPercent,
            int downloadIndex,
            String kind) {
        ToolOutcome o = new ToolOutcome();
        o.toolSlug = slug;
        o.toolTitle = tool.getTitle();
        o.toolIcon = tool.getIcon();
        o.outName = outName;
        o.pageCount = pageCount;
        o.printable = printable;
        o.resultKb = Math.round(resultBytes / 1024.0);
        o.savedPercent = savedPercent;
        o.downloadIndex = downloadIndex;
        o.resultKind = kind;
        for (Map.Entry<String, ToolDef> e : ToolsCatalog.chainTools(kind, slug)) {
            o.chainTools.add(new ChainItem(e.getKey(), e.getValue(), downloadIndex));
        }
        return o;
    }

    public String getToolSlug() {
        return toolSlug;
    }

    public String getToolTitle() {
        return toolTitle;
    }

    public String getToolIcon() {
        return toolIcon;
    }

    public String getOutName() {
        return outName;
    }

    public Integer getPageCount() {
        return pageCount;
    }

    public boolean isPrintable() {
        return printable;
    }

    public long getResultKb() {
        return resultKb;
    }

    public Integer getSavedPercent() {
        return savedPercent;
    }

    public int getDownloadIndex() {
        return downloadIndex;
    }

    public String getResultKind() {
        return resultKind;
    }

    public List<ChainItem> getChainTools() {
        return chainTools;
    }

    public static final class ChainItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String slug;
        private final ToolDef tool;
        private final int downloadIndex;

        public ChainItem(String slug, ToolDef tool, int downloadIndex) {
            this.slug = slug;
            this.tool = tool;
            this.downloadIndex = downloadIndex;
        }

        public String getSlug() {
            return slug;
        }

        public ToolDef getTool() {
            return tool;
        }

        /** Relative path under context, e.g. tools/tool.xhtml?slug=compress&amp;draft=0 */
        public String getHref() {
            if ("stamp".equals(slug)) {
                return "tools/stamp.xhtml?draft=" + downloadIndex;
            }
            return "tools/tool.xhtml?slug=" + slug + "&draft=" + downloadIndex;
        }
    }
}
