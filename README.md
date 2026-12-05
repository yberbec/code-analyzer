# Code Analyzer

Reviews any codebase, a local folder or a Git/GitHub URL, and writes a Markdown report covering code quality,
architecture, coding choices, design patterns, unit tests, security and performance, ending with a ranked list of
enhancements.

The review runs through the [Claude Code](https://claude.com/claude-code) CLI, so it uses your Claude plan:
no API key and no extra cost. Each run counts against your plan's usage limits.

## Requirements

- Java 21+
- Git (only for URLs)
- Claude Code CLI, signed in once:
  ```powershell
  npm install -g @anthropic-ai/claude-code
  claude    # sign in, then /exit
  ```

## Build

```powershell
.\mvnw package
```

This runs the tests and creates `target/code-analyzer.jar`. Maven doesn't need to be installed: `mvnw` downloads it.

## Use

```powershell
java -jar target/code-analyzer.jar https://github.com/user/repo -o report.md
java -jar target/code-analyzer.jar "C:\path\to\project" -o report.md
java -jar target/code-analyzer.jar "C:\path\to\project" --dry-run   # stats only, doesn't call Claude
```

| Option | Meaning |
|---|---|
| `-o, --output <file>` | report file (default `report.md`) |
| `--budget <chars>` | max characters of code sent (default 1,000,000; bigger repos get a list of files not reviewed) |
| `--dry-run` | show stats and prompt size without calling Claude |

## What gets sent

All readable text files, except dependency folders, build output, binaries, lock files and files over 200 KB.
Secret files (`.env`, keys, certificates, credential files) are listed by name only: their contents never leave
your machine.

## Project layout

```
src/main/java/com/codeanalyzer/
  Main.java                entry point: wires the steps together
  CliOptions.java          command-line parsing
  RepoSource.java          local folder or shallow git clone (temp folder deleted afterwards)
  FileCollector.java       which files are read, skipped, or treated as secrets
  RepoStats.java           local numbers: lines, languages, test files
  PromptBuilder.java       packs instructions + files within the budget
  ClaudeCodeReviewer.java  runs `claude -p` with tools disabled
  ReportWriter.java        final Markdown report
src/main/resources/review-prompt.md   the review instructions (edit to change the report)
```

To use Sonnet instead of Opus (lighter on your plan's limits), change `MODEL` in `ClaudeCodeReviewer.java`.
