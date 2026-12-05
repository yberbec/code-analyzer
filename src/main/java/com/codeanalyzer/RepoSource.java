package com.codeanalyzer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** The repo to analyse: a local folder, or a Git URL shallow-cloned into a temp folder that close() deletes. */
public final class RepoSource implements AutoCloseable {

    private final Path root;
    private final boolean temporary;

    private RepoSource(Path root, boolean temporary) {
        this.root = root;
        this.temporary = temporary;
    }

    public static RepoSource open(String source) throws IOException, InterruptedException {
        return isGitUrl(source) ? cloneRepo(source) : local(source);
    }

    static boolean isGitUrl(String source) {
        return source.matches("^(https?://|git@).*");
    }

    private static RepoSource local(String source) {
        try {
            Path path = Path.of(source).toAbsolutePath().normalize();
            if (Files.isDirectory(path)) return new RepoSource(path, false);
        } catch (InvalidPathException ignored) {
            // falls through to the error below
        }
        throw new AnalyzerException("Not a folder or Git URL: " + source);
    }

    private static RepoSource cloneRepo(String url) throws IOException, InterruptedException {
        Path tmp = Files.createTempDirectory("code-analyzer-");
        int exit;
        try {
            exit = new ProcessBuilder("git", "clone", "--depth", "1", "--", url, tmp.toString())
                    .inheritIO().start().waitFor();
        } catch (IOException e) {
            deleteRecursively(tmp);
            throw new AnalyzerException("Could not run git. Is Git installed and on your PATH?");
        }
        if (exit != 0) {
            deleteRecursively(tmp);
            throw new AnalyzerException("git clone failed for " + url);
        }
        return new RepoSource(tmp, true);
    }

    public Path root() {
        return root;
    }

    @Override
    public void close() {
        if (temporary) deleteRecursively(root);
    }

    /** Best effort: it's a temp folder, so a leftover file is not worth failing the run for. */
    static void deleteRecursively(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                p.toFile().setWritable(true); // git's read-only pack files on Windows
                p.toFile().delete();
            });
        } catch (IOException ignored) {
            // nothing more to do
        }
    }
}
