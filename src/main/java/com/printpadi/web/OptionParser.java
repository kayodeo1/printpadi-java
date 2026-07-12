package com.printpadi.web;

import com.printpadi.domain.Color;
import com.printpadi.domain.PaperSize;
import com.printpadi.domain.Sides;
import com.printpadi.pricing.JobSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Port of {@code printing.forms.parse_job_options} + {@code parse_color_pages}: reads
 * the per-file option fields ({@code color-0}, {@code size-0}, ...) into validated
 * {@link JobSpec}s. Invalid or missing values raise {@link OptionValidationException}
 * with the exact Django wording — the client can't smuggle in an unpriced option.
 */
public final class OptionParser {

    static final int MAX_COPIES = 100;

    private OptionParser() {
    }

    public static List<JobSpec> parse(Map<String, String> params, List<Draft> drafts) {
        List<JobSpec> jobs = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            Draft draft = drafts.get(i);
            String colorRaw = param(params, "color-" + i, Color.BW.getValue());
            String sizeRaw = param(params, "size-" + i, PaperSize.A4.getValue());
            String sidesRaw = param(params, "sides-" + i, Sides.SINGLE.getValue());

            Color color = colorOrNull(colorRaw);
            PaperSize size = sizeOrNull(sizeRaw);
            Sides sides = sidesOrNull(sidesRaw);
            if (color == null || size == null || sides == null) {
                throw new OptionValidationException("Invalid print options.");
            }

            int copies;
            try {
                copies = Integer.parseInt(param(params, "copies-" + i, "1").trim());
            } catch (NumberFormatException e) {
                throw new OptionValidationException("Copies must be a number.");
            }
            if (copies < 1 || copies > MAX_COPIES) {
                throw new OptionValidationException(
                        "Copies must be between 1 and " + MAX_COPIES + ".");
            }

            List<Integer> colorPages = List.of();
            if (color == Color.MIXED) {
                if (draft.getPages() < 2) {
                    throw new OptionValidationException("“" + draft.getName()
                            + "” has only one page — choose Colour or Black & white.");
                }
                colorPages = parseColorPages(
                        param(params, "color_pages-" + i, ""), draft.getPages(), draft.getName());
                if (colorPages.isEmpty()) {
                    throw new OptionValidationException("“" + draft.getName()
                            + "”: pick at least one colour page, or choose Black & white.");
                }
            }

            jobs.add(new JobSpec(draft.getPages(), color, size, sides, copies, colorPages));
        }
        return jobs;
    }

    /** Port of parse_color_pages: '2,5-7' -> [2,5,6,7], validated against the file's pages. */
    static List<Integer> parseColorPages(String raw, int pageCount, String filename) {
        TreeSet<Integer> pages = new TreeSet<>();
        String cleaned = (raw == null ? "" : raw).replace(" ", "");
        for (String part : cleaned.split(",", -1)) {
            if (part.isEmpty()) {
                continue;
            }
            try {
                if (part.contains("-")) {
                    String[] bounds = part.split("-", 2);
                    int start = Integer.parseInt(bounds[0]);
                    int end = Integer.parseInt(bounds[1]);
                    for (int p = start; p <= end; p++) {
                        pages.add(p);
                    }
                } else {
                    pages.add(Integer.parseInt(part));
                }
            } catch (NumberFormatException e) {
                throw new OptionValidationException("“" + filename
                        + "”: couldn't understand colour pages “" + part
                        + "” — use e.g. 2,5-7.");
            }
        }
        for (int p : pages) {
            if (p < 1 || p > pageCount) {
                throw new OptionValidationException("“" + filename
                        + "”: colour pages must be between 1 and " + pageCount + ".");
            }
        }
        return new ArrayList<>(pages);
    }

    private static String param(Map<String, String> params, String key, String fallback) {
        String v = params.get(key);
        return v == null ? fallback : v;
    }

    private static Color colorOrNull(String v) {
        for (Color c : Color.values()) {
            if (c.getValue().equals(v)) {
                return c;
            }
        }
        return null;
    }

    private static PaperSize sizeOrNull(String v) {
        for (PaperSize p : PaperSize.values()) {
            if (p.getValue().equals(v)) {
                return p;
            }
        }
        return null;
    }

    private static Sides sidesOrNull(String v) {
        for (Sides s : Sides.values()) {
            if (s.getValue().equals(v)) {
                return s;
            }
        }
        return null;
    }
}
