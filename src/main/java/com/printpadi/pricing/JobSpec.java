package com.printpadi.pricing;

import com.printpadi.domain.Color;
import com.printpadi.domain.PaperSize;
import com.printpadi.domain.Sides;

import java.util.List;

/**
 * One line of a quote request — the Java equivalent of the dicts passed to
 * pricing.quote(): {@code {page_count, color, paper_size, sides, copies, color_pages}}.
 */
public record JobSpec(
        int pageCount,
        Color color,
        PaperSize paperSize,
        Sides sides,
        int copies,
        List<Integer> colorPages) {

    public JobSpec {
        colorPages = colorPages == null ? List.of() : List.copyOf(colorPages);
    }

    public static JobSpec of(int pageCount, Color color, PaperSize paperSize, Sides sides, int copies) {
        return new JobSpec(pageCount, color, paperSize, sides, copies, List.of());
    }
}
