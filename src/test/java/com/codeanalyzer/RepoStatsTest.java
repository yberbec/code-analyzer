package com.codeanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RepoStatsTest {

    @Test
    void countsLinesAndRecognisesTestFiles() {
        RepoStats stats = RepoStats.of(List.of(
                new SourceFile("src/App.java", "a\nb\n"),
                new SourceFile("src/test/AppTest.java", "a"),
                new SourceFile("tests/test_app.py", "a"),
                new SourceFile("web/app.spec.ts", "a")));

        assertEquals(4, stats.fileCount());
        assertEquals(3, stats.testFileCount());
        assertEquals(6, stats.totalLines());
        assertEquals(4, stats.linesByExtension().get(".java"));
        assertEquals("src/App.java", stats.largest().get(0).path());
    }
}
