package com.codeanalyzer;

import java.nio.file.Files;
import java.util.List;

/** Command-line entry point: fetch the repo, collect its files, ask Claude for a review, write the report. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            run(CliOptions.parse(args));
        } catch (AnalyzerException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e);
            System.exit(1);
        }
    }

    static void run(CliOptions options) throws Exception {
        if (options.help()) {
            System.out.println(CliOptions.USAGE);
            return;
        }
        try (RepoSource repo = RepoSource.open(options.source())) {
            List<SourceFile> files = new FileCollector().collect(repo.root());
            if (files.isEmpty()) {
                throw new AnalyzerException("No readable source files found.");
            }
            String stats = RepoStats.of(files).toMarkdown();
            ReviewPrompt prompt = new PromptBuilder(options.budget()).build(files, stats);

            System.out.println(stats);
            System.out.printf("- Prompt size: %,d chars; omitted files: %d%n", prompt.text().length(), prompt.omitted().size());
            if (options.dryRun()) {
                return;
            }

            String review = new ClaudeCodeReviewer().review(prompt.text());
            Files.writeString(options.output(), ReportWriter.render(options.source(), stats, prompt.omitted(), review));
            System.out.println("Report written to " + options.output());
        }
    }
}
