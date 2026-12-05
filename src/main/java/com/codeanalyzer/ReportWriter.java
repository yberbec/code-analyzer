package com.codeanalyzer;

import java.util.List;

/** Builds the final Markdown report: header, local stats, omitted-files warning, then Claude's review. */
public final class ReportWriter {

    private static final int MAX_LISTED_OMISSIONS = 50;

    private ReportWriter() {
    }

    public static String render(String source, String statsMarkdown, List<String> omitted, String review) {
        StringBuilder report = new StringBuilder()
                .append("# Code review: ").append(source).append("\n\n")
                .append("## Repository statistics\n").append(statsMarkdown).append("\n");
        if (!omitted.isEmpty()) {
            List<String> listed = omitted.subList(0, Math.min(MAX_LISTED_OMISSIONS, omitted.size()));
            report.append("\n> ").append(omitted.size()).append(" files were not sent (budget): ")
                    .append(String.join(", ", listed)).append("\n");
        }
        return report.append("\n").append(review).toString();
    }
}
