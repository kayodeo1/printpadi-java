package com.printpadi.tools;

import java.io.Serializable;

/**
 * One session draft entry — port of the dict stored in {@code printing.drafts}
 * ({@code path}, {@code name}, {@code pages}).
 */
public class SessionDraft implements Serializable {

    private final String path;
    private final String name;
    private final int pages;

    public SessionDraft(String path, String name, int pages) {
        this.path = path;
        this.name = name;
        this.pages = pages;
    }

    public String getPath() {
        return path;
    }

    public String getName() {
        return name;
    }

    public int getPages() {
        return pages;
    }

    public String extension() {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            // fall back to path
            if (path != null) {
                int p = path.lastIndexOf('.');
                if (p >= 0 && p < path.length() - 1) {
                    return path.substring(p + 1).toLowerCase();
                }
            }
            return "";
        }
        return name.substring(dot + 1).toLowerCase();
    }
}
