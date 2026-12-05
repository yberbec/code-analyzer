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

### Example output

Before calling Claude, the analyzer prints local stats about the repo. Here it is for an Angular project:

```
- Files analysed: 92
- Test files: 14
- Total lines: 31191
- Lines by extension: .js 29418, .ts 858, .json 410, .html 259, .css 124, .md 60, .gitignore 43, .editorconfig 18, .tsbuildinfo 1
- Largest files: .angular/cache/20.3.29/my-angular-app/vite/deps/chunk-T345TZFZ.js (5207 lines), .angular/cache/20.3.29/my-angular-app/vite/deps_ssr/chunk-AH6F5MXK.js (5081 lines), ...
- Prompt size: 954.507 chars; omitted files: 2
Reviewing with Claude Code (this can take a few minutes)...
```

What each line means:

| Line | Meaning |
|---|---|
| **Files analysed** | number of text files read (dependencies, build output, binaries and lock files are skipped) |
| **Test files** | files that look like tests (`test/` or `tests/` folders, `*Test.java`, `*.spec.ts`, `test_*.py`, ...) |
| **Total lines** | lines of code across all analysed files |
| **Lines by extension** | how those lines split by file type, biggest first: a quick view of the languages used |
| **Largest files** | the 10 longest files, often the first candidates to split |
| **Prompt size** | characters sent to Claude, and how many files were left out because they didn't fit in `--budget` |
| **Reviewing with Claude Code** | the review is running; it can take a few minutes |

When the review finishes, the full report is written to the `-o` file.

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
