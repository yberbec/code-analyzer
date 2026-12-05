package com.codeanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PromptBuilderTest {

    private final List<SourceFile> files = List.of(
            new SourceFile("pom.xml", "<project/>"),
            new SourceFile("src/Big.java", "x".repeat(500)));

    @Test
    void includesInstructionsStatsTreeAndFiles() {
        ReviewPrompt prompt = new PromptBuilder(10_000).build(files, "- Files analysed: 2");
        assertTrue(prompt.text().contains("Prioritized enhancements"));
        assertTrue(prompt.text().contains("- Files analysed: 2"));
        assertTrue(prompt.text().contains("<file path=\"src/Big.java\">"));
        assertTrue(prompt.omitted().isEmpty());
    }

    @Test
    void reportsFilesThatDoNotFitInsteadOfDroppingThemSilently() {
        ReviewPrompt prompt = new PromptBuilder(100).build(files, "");
        assertEquals(List.of("src/Big.java"), prompt.omitted());
        assertTrue(prompt.text().contains("OMITTED (too large for this pass, not shown): src/Big.java"));
        assertFalse(prompt.text().contains("x".repeat(500)));
    }
}
