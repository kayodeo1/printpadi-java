package com.printpadi.pdf;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses page-range specs like {@code "1-3,5"} into 0-based page indices.
 * Behaviour matches Django {@code tools.pdf_ops.parse_page_ranges}.
 */
public final class PageRangeParser {

    private PageRangeParser() {
    }

    /**
     * @param spec       1-indexed range string, e.g. {@code "1-3,5"}
     * @param pageCount  total pages in the document
     * @return 0-based page indices in the order specified
     */
    public static List<Integer> parse(String spec, int pageCount) {
        if (spec == null) {
            throw new PdfException("Enter which pages you want, e.g. 1-3,5.");
        }
        List<Integer> pages = new ArrayList<>();
        String cleaned = spec.replace(" ", "");
        for (String part : cleaned.split(",")) {
            if (part.isEmpty()) {
                continue;
            }
            try {
                if (part.contains("-")) {
                    int dash = part.indexOf('-');
                    int start = Integer.parseInt(part.substring(0, dash));
                    int end = Integer.parseInt(part.substring(dash + 1));
                    for (int p = start - 1; p < end; p++) {
                        pages.add(p);
                    }
                } else {
                    pages.add(Integer.parseInt(part) - 1);
                }
            } catch (NumberFormatException e) {
                throw new PdfException("Couldn't understand page range “" + part + "”.");
            }
        }
        if (pages.isEmpty()) {
            throw new PdfException("Enter which pages you want, e.g. 1-3,5.");
        }
        for (int p : pages) {
            if (p < 0 || p >= pageCount) {
                throw new PdfException("This document only has " + pageCount + " pages.");
            }
        }
        return pages;
    }
}
