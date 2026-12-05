package com.codeanalyzer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Sends the prompt to the Claude Code CLI ({@code claude -p}), so the review runs on your Claude plan, no API key. */
public class ClaudeCodeReviewer {

    private static final String MODEL = "opus"; // use "sonnet" if your plan limits Opus

    public String review(String prompt) throws IOException, InterruptedException {
        Path exe = findClaude().orElseThrow(() -> new AnalyzerException(
                "Claude Code CLI not found. Install it with: npm install -g @anthropic-ai/claude-code"
                        + " then run `claude` once to sign in."));
        System.out.println("Reviewing with Claude Code (this can take a few minutes)...");

        // --tools "": the whole codebase is already in the prompt, so Claude must not run commands or edit files.
        Process process = new ProcessBuilder(exe.toString(), "-p", "--model", MODEL, "--tools", "",
                "--no-session-persistence", "--output-format", "text")
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();

        // Write stdin on its own thread so a full stdout pipe can't deadlock us.
        Thread writer = Thread.startVirtualThread(() -> {
            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write(prompt.getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // the process exited early; its exit code reports the failure
            }
        });
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exit = process.waitFor();
        writer.join();

        if (exit != 0 || output.isBlank()) {
            throw new AnalyzerException("Claude Code failed (exit " + exit + "):\n" + output);
        }
        return output;
    }

    /** Looks for claude on PATH; npm installs it as claude.cmd on Windows. */
    static Optional<Path> findClaude() {
        boolean windows = File.separatorChar == '\\';
        String path = Objects.requireNonNullElse(System.getenv("PATH"), ""); // getenv(name) ignores case: Windows uses "Path"
        if (windows && System.getenv("APPDATA") != null) {
            path += File.pathSeparator + Path.of(System.getenv("APPDATA"), "npm"); // npm's default global folder
        }
        return find(path, windows);
    }

    static Optional<Path> find(String path, boolean windows) {
        // On Windows npm also creates an extension-less shell script named "claude" that Java can't start.
        List<String> names = windows ? List.of("claude.exe", "claude.cmd") : List.of("claude");
        for (String dir : path.split(File.pathSeparator)) {
            for (String name : names) {
                try {
                    Path candidate = Path.of(dir, name);
                    if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) return Optional.of(candidate);
                } catch (InvalidPathException ignored) {
                    // malformed PATH entry
                }
            }
        }
        return Optional.empty();
    }
}
