package com.codeanalyzer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Quick numbers about the repo, computed locally (no AI): sizes, languages, test files. */
public record RepoStats(int fileCount, int testFileCount, int totalLines,
                        Map<String, Integer> linesByExtension, List<SourceFile> largest) {

    private static final Pattern TEST_FILE = Pattern.compile(
            "(^|/)(tests?|__tests__|spec)/|(_test|\\.test|\\.spec|Test|Tests)\\.\\w+$|(^|/)test_\\w+\\.py$");

    public static RepoStats of(List<SourceFile> files) {
        Map<String, Integer> byExtension = new HashMap<>();
        for (SourceFile f : files) {
            byExtension.merge(extension(f.fileName()), f.lineCount(), Integer::sum);
        }
        int tests = (int) files.stream().filter(f -> TEST_FILE.matcher(f.path()).find()).count();
        int total = byExtension.values().stream().mapToInt(Integer::intValue).sum();
        List<SourceFile> largest = files.stream()
                .sorted(Comparator.comparingInt(SourceFile::lineCount).reversed()).limit(10).toList();
        return new RepoStats(files.size(), tests, total, byExtension, largest);
    }

    private static String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot >= 0 ? fileName.substring(dot).toLowerCase() : fileName;
    }

    public String toMarkdown() {
        String languages = linesByExtension.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(12)
                .map(e -> e.getKey() + " " + e.getValue()).collect(Collectors.joining(", "));
        String biggest = largest.stream()
                .map(f -> f.path() + " (" + f.lineCount() + " lines)").collect(Collectors.joining(", "));
        return """
                - Files analysed: %d
                - Test files: %d
                - Total lines: %d
                - Lines by extension: %s
                - Largest files: %s""".formatted(fileCount, testFileCount, totalLines, languages, biggest);
    }
}
