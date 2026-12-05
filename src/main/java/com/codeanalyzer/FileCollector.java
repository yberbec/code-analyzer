package com.codeanalyzer;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Walks a repo and returns its readable text files, skipping dependencies, build output, binaries and secrets. */
public class FileCollector {

    static final String SECRET_PLACEHOLDER = "[secret file - contents not sent]";
    static final long MAX_FILE_BYTES = 200_000;

    private static final Set<String> SKIP_DIRS = Set.of(".git", "node_modules", "venv", ".venv", "env",
            "__pycache__", "dist", "build", "target", "out", "bin", "obj", ".idea", ".vscode", ".next", ".nuxt",
            "coverage", ".gradle", "vendor", ".mypy_cache", ".pytest_cache", ".tox", "site-packages");
    private static final List<String> SKIP_EXTENSIONS = List.of(".png", ".jpg", ".jpeg", ".gif", ".ico", ".svg",
            ".webp", ".pdf", ".zip", ".gz", ".tar", ".jar", ".class", ".exe", ".dll", ".so", ".dylib", ".bin",
            ".lock", ".woff", ".woff2", ".ttf", ".eot", ".mp3", ".mp4", ".mov", ".db", ".sqlite", ".pyc", ".map",
            ".min.js");
    private static final Set<String> SKIP_FILES = Set.of("package-lock.json", "yarn.lock", "pnpm-lock.yaml",
            "poetry.lock", "Cargo.lock", "go.sum");
    // Never upload secrets; the file is still listed so the review can flag it.
    private static final Pattern SECRET = Pattern.compile(
            "^\\.env(\\..*)?$|\\.(pem|key|p12|pfx|keystore|jks)$|^id_(rsa|ed25519|ecdsa)|credentials|secrets?\\.",
            Pattern.CASE_INSENSITIVE);
    // Manifests and configs go first: they tell the model the stack before it reads code.
    private static final Set<String> PRIORITY = Set.of("readme.md", "package.json", "pom.xml", "build.gradle",
            "build.gradle.kts", "pyproject.toml", "requirements.txt", "setup.py", "go.mod", "cargo.toml",
            "composer.json", "gemfile", "dockerfile", "docker-compose.yml", "tsconfig.json", "angular.json", ".csproj");

    /** Files sorted: priority files first, then shallow before deep, then by path. */
    public List<SourceFile> collect(Path root) throws IOException {
        List<SourceFile> files = new ArrayList<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                return !dir.equals(root) && isSkippedDir(dir.getFileName().toString())
                        ? FileVisitResult.SKIP_SUBTREE
                        : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String rel = root.relativize(file).toString().replace('\\', '/');
                read(file, rel, attrs.size()).ifPresent(files::add);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                return FileVisitResult.CONTINUE; // unreadable entry: skip, don't abort the whole walk
            }
        });
        files.sort(Comparator.comparing((SourceFile f) -> !isPriority(f.fileName()))
                .thenComparingInt(SourceFile::depth)
                .thenComparing(SourceFile::path));
        return files;
    }

    private Optional<SourceFile> read(Path file, String rel, long size) {
        String name = file.getFileName().toString();
        if (SECRET.matcher(name).find()) {
            return Optional.of(new SourceFile(rel, SECRET_PLACEHOLDER));
        }
        String lower = name.toLowerCase();
        if (SKIP_FILES.contains(name) || SKIP_EXTENSIONS.stream().anyMatch(lower::endsWith) || size > MAX_FILE_BYTES) {
            return Optional.empty();
        }
        try {
            return Optional.of(new SourceFile(rel, Files.readString(file))); // throws on non-UTF-8 (binary)
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static boolean isSkippedDir(String name) {
        return SKIP_DIRS.contains(name) || name.endsWith(".egg-info");
    }

    static boolean isPriority(String fileName) {
        String lower = fileName.toLowerCase();
        int dot = lower.lastIndexOf('.');
        return PRIORITY.contains(lower) || (dot > 0 && PRIORITY.contains(lower.substring(dot)));
    }
}
