package com.codeanalyzer;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Packs the review instructions, stats, file tree and file contents into one prompt, within a size budget. */
public class PromptBuilder {

    // shortcut: character budget (~250k tokens) instead of real token counting; raise it or chunk for huge monorepos.
    public static final int DEFAULT_BUDGET = 1_000_000;

    private static final String INSTRUCTIONS = loadInstructions();

    private final int budget;

    public PromptBuilder(int budget) {
        this.budget = budget;
    }

    /** Files that would overflow the budget are left out and named in the prompt, never dropped silently. */
    public ReviewPrompt build(List<SourceFile> files, String statsMarkdown) {
        StringBuilder body = new StringBuilder();
        List<String> omitted = new ArrayList<>();
        for (SourceFile f : files) {
            String chunk = "<file path=\"" + f.path() + "\">\n" + f.text() + "\n</file>\n";
            if (body.length() + chunk.length() > budget) {
                omitted.add(f.path());
            } else {
                body.append(chunk);
            }
        }
        String tree = files.stream().map(SourceFile::path).collect(Collectors.joining("\n"));
        String omittedNote = omitted.isEmpty() ? ""
                : "\n\nOMITTED (too large for this pass, not shown): " + String.join(", ", omitted);
        String text = INSTRUCTIONS + "\n\n## Statistics\n" + statsMarkdown
                + "\n\n## File tree\n" + tree + omittedNote
                + "\n\n## Files\n" + body;
        return new ReviewPrompt(text, List.copyOf(omitted));
    }

    private static String loadInstructions() {
        try (InputStream in = PromptBuilder.class.getResourceAsStream("/review-prompt.md")) {
            if (in == null) throw new IllegalStateException("review-prompt.md missing from the jar");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
