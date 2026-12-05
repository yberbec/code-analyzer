package com.codeanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileCollectorTest {

    @TempDir
    Path root;

    private List<SourceFile> files;

    @BeforeEach
    void setUp() throws IOException {
        write("src/App.java", "class App {}\n");
        write("src/test/AppTest.java", "class AppTest {}\n");
        write("pom.xml", "<project/>");
        write("node_modules/x.js", "junk");
        write("package-lock.json", "{}");
        write(".env", "API_KEY=supersecret");
        Files.write(root.resolve("logo.png"), new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        Files.write(root.resolve("data.txt"), new byte[]{(byte) 0xff, (byte) 0xfe, 0}); // not valid UTF-8
        files = new FileCollector().collect(root);
    }

    @Test
    void putsManifestsFirst() {
        assertEquals("pom.xml", files.get(0).path());
    }

    @Test
    void skipsDependenciesLockFilesAndBinaries() {
        List<String> paths = paths();
        assertFalse(paths.contains("node_modules/x.js"));
        assertFalse(paths.contains("package-lock.json"));
        assertFalse(paths.contains("logo.png"));
        assertFalse(paths.contains("data.txt"));
    }

    @Test
    void neverReadsSecretFilesButStillListsThem() {
        assertTrue(paths().contains(".env"));
        assertTrue(files.stream().noneMatch(f -> f.text().contains("supersecret")));
    }

    @Test
    void usesForwardSlashesOnEveryOs() {
        assertTrue(paths().contains("src/test/AppTest.java"));
    }

    private List<String> paths() {
        return files.stream().map(SourceFile::path).toList();
    }

    private void write(String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
