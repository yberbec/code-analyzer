package com.codeanalyzer;

/** One file of the analysed repo: its path relative to the repo root (always with '/') and its text. */
public record SourceFile(String path, String text) {

    public String fileName() {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public int lineCount() {
        return (int) text.chars().filter(c -> c == '\n').count() + 1;
    }

    public int depth() {
        return (int) path.chars().filter(c -> c == '/').count();
    }
}
