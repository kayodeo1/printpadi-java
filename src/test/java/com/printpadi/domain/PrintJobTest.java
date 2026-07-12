package com.printpadi.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ports the color_summary assertion of test_mixed_colour_pricing. */
class PrintJobTest {

    @Test
    void mixedColorSummaryListsColourPages() {
        PrintJob job = new PrintJob();
        job.setColor(Color.MIXED);
        job.setColorPages(List.of(1, 3));
        assertTrue(job.getColorSummary().contains("colour pages: 1, 3"), job.getColorSummary());
        assertTrue(job.getColorSummary().contains("rest B&W"), job.getColorSummary());
    }

    @Test
    void nonMixedColorSummaryIsTheColourLabel() {
        PrintJob job = new PrintJob();
        job.setColor(Color.COLOR);
        assertEquals("Colour", job.getColorSummary());
    }

    @Test
    void colorPagesRoundTripThroughJsonConverter() {
        IntListConverter conv = new IntListConverter();
        assertEquals("[1, 3]", conv.convertToDatabaseColumn(List.of(1, 3)));
        assertEquals(List.of(1, 3), conv.convertToEntityAttribute("[1, 3]"));
        assertEquals(List.of(), conv.convertToEntityAttribute("[]"));
    }
}
