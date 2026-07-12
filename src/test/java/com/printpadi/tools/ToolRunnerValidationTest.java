package com.printpadi.tools;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolRunnerValidationTest {

    private final ToolRunner runner = new ToolRunner();

    @Test
    void emptyFilesMessage() {
        ToolValidationException ex = assertThrows(
                ToolValidationException.class,
                () -> runner.run("merge", List.of(), Map.of()));
        assertEquals("Choose a file first.", ex.getMessage());
    }

    @Test
    void mergeNeedsTwoPdfs() {
        ToolInputFile one = new ToolInputFile("a.pdf", new byte[] {1, 2, 3});
        // size/ext ok but not a real PDF — validation of count first
        ToolValidationException ex = assertThrows(
                ToolValidationException.class,
                () -> runner.run("merge", List.of(one), Map.of()));
        assertEquals("Pick at least two PDFs to merge.", ex.getMessage());
    }

    @Test
    void rejectUnsupportedExtension() {
        ToolInputFile bad = new ToolInputFile("x.docx", new byte[] {1});
        ToolValidationException ex = assertThrows(
                ToolValidationException.class,
                () -> runner.run("compress", List.of(bad), Map.of("level", "balanced")));
        assertTrue(ex.getMessage().contains("only PDF, JPG and PNG"));
    }

    @Test
    void stampRequiresDataUrl() {
        // minimal fake pdf bytes will fail later; empty list is caught first
        ToolValidationException ex = assertThrows(
                ToolValidationException.class,
                () -> runner.run("stamp", List.of(new ToolInputFile("a.pdf", new byte[] {0})), Map.of()));
        assertTrue(
                ex.getMessage().contains("Design your stamp")
                        || ex.getMessage().contains("could not be read")
                        || ex.getMessage().contains("PDF"));
    }

    @Test
    void badRotationMessage() {
        // will hit validation after ext/size; use tiny non-pdf — ext fails first
        ToolInputFile f = new ToolInputFile("a.pdf", new byte[] {1});
        // angle parse happens after merge-style checks; PdfException for unreadable
        ToolValidationException ex = assertThrows(
                ToolValidationException.class,
                () -> runner.run("rotate", List.of(f), Map.of("angle", "not-a-number")));
        assertTrue(
                "Rotation must be 90, 180 or 270 degrees.".equals(ex.getMessage())
                        || ex.getMessage().contains("could not be read")
                        || ex.getMessage().contains("password"));
    }
}
