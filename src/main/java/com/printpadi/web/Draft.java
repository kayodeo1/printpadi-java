package com.printpadi.web;

import java.io.Serializable;

/**
 * An uploaded-but-not-yet-ordered file, held in storage and referenced from the
 * session — port of the draft dict in {@code printing/drafts.py}
 * ({@code {path, name, pages}}), with the extension kept for the eventual job key.
 */
public class Draft implements Serializable {

    private final String key;   // storage key, e.g. drafts/<uuid>.pdf
    private final String name;  // original filename shown to the customer
    private final int pages;
    private final String ext;   // stored extension, e.g. .pdf

    public Draft(String key, String name, int pages, String ext) {
        this.key = key;
        this.name = name;
        this.pages = pages;
        this.ext = ext;
    }

    public String getKey() {
        return key;
    }

    public String getName() {
        return name;
    }

    public int getPages() {
        return pages;
    }

    public String getExt() {
        return ext;
    }
}
