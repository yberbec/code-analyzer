package com.codeanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClaudeCodeReviewerTest {

    @TempDir
    Path npm;

    @Test
    void onWindowsSkipsTheShellScriptAndPicksTheCmdLauncher() throws Exception {
        // the three launchers npm creates on Windows
        Files.writeString(npm.resolve("claude"), "#!/bin/sh");
        Files.writeString(npm.resolve("claude.cmd"), "@echo off");
        Files.writeString(npm.resolve("claude.ps1"), "");

        String path = "Z:\\missing" + File.pathSeparator + npm;
        assertEquals(Optional.of(npm.resolve("claude.cmd")), ClaudeCodeReviewer.find(path, true));
    }

    @Test
    void returnsEmptyWhenNotInstalled() {
        assertEquals(Optional.empty(), ClaudeCodeReviewer.find(npm.toString(), true));
    }
}
