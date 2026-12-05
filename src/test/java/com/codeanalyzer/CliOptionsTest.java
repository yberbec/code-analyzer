package com.codeanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CliOptionsTest {

    @Test
    void parsesAllOptions() {
        CliOptions o = CliOptions.parse(new String[]{"https://github.com/a/b", "-o", "out.md", "--budget", "500", "--dry-run"});
        assertEquals("https://github.com/a/b", o.source());
        assertEquals(Path.of("out.md"), o.output());
        assertEquals(500, o.budget());
        assertTrue(o.dryRun());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(AnalyzerException.class, () -> CliOptions.parse(new String[]{}));
        assertThrows(AnalyzerException.class, () -> CliOptions.parse(new String[]{"repo", "--budget", "-5"}));
        assertThrows(AnalyzerException.class, () -> CliOptions.parse(new String[]{"repo", "--output"}));
        assertThrows(AnalyzerException.class, () -> CliOptions.parse(new String[]{"repo", "--nope"}));
    }

    @Test
    void detectsGitUrls() {
        assertTrue(RepoSource.isGitUrl("https://github.com/a/b"));
        assertTrue(RepoSource.isGitUrl("git@github.com:a/b.git"));
        assertTrue(!RepoSource.isGitUrl("C:\\code\\app"));
    }
}
