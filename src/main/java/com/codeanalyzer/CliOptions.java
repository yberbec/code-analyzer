package com.codeanalyzer;

import java.nio.file.Path;

/** Parsed command-line arguments. */
public record CliOptions(String source, Path output, int budget, boolean dryRun, boolean help) {

    static final String USAGE = """
            Usage: code-analyzer <path-or-git-url> [options]

              -o, --output <file>   report file (default: report.md)
              --budget <chars>      max characters of code sent to Claude (default: %d)
              --dry-run             show stats and prompt size without calling Claude
              -h, --help            show this help""".formatted(PromptBuilder.DEFAULT_BUDGET);

    public static CliOptions parse(String[] args) {
        String source = null;
        Path output = Path.of("report.md");
        int budget = PromptBuilder.DEFAULT_BUDGET;
        boolean dryRun = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-o", "--output" -> output = Path.of(value(args, ++i, "--output"));
                case "--budget" -> budget = parseBudget(value(args, ++i, "--budget"));
                case "--dry-run" -> dryRun = true;
                case "-h", "--help" -> {
                    return new CliOptions(null, output, budget, false, true);
                }
                default -> {
                    if (args[i].startsWith("-")) throw new AnalyzerException("Unknown option: " + args[i] + "\n\n" + USAGE);
                    if (source != null) throw new AnalyzerException("Only one source allowed.\n\n" + USAGE);
                    source = args[i];
                }
            }
        }
        if (source == null) throw new AnalyzerException(USAGE);
        return new CliOptions(source, output, budget, dryRun, false);
    }

    private static String value(String[] args, int i, String option) {
        if (i >= args.length) throw new AnalyzerException("Missing value for " + option);
        return args[i];
    }

    private static int parseBudget(String raw) {
        try {
            int budget = Integer.parseInt(raw);
            if (budget <= 0) throw new NumberFormatException();
            return budget;
        } catch (NumberFormatException e) {
            throw new AnalyzerException("--budget must be a positive number, got: " + raw);
        }
    }
}
