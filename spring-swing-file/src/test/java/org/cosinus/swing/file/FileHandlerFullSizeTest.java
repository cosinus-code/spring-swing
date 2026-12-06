/*
 * Copyright 2025 Cosinus Software
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.cosinus.swing.file;

import org.cosinus.swing.context.ApplicationProperties;
import org.cosinus.swing.file.mimetype.MimeTypeResolver;
import org.cosinus.swing.resource.FilesystemResourceResolver;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for the full sizes of files saved by a {@link FileHandler} as text in full size files,
 * from the "size" folder of the application home folder (a temporary folder in these tests),
 * and for their cache by file path.
 */
public class FileHandlerFullSizeTest {

    private static final Path FILE_PATH = Path.of("/folder/file.txt");

    @Rule
    public TemporaryFolder home = new TemporaryFolder();

    private AnnotationConfigApplicationContext context;

    private FileHandler fileHandler;

    /**
     * The file handler is a bean of a context with caching enabled, as in the application.
     */
    @Before
    public void setUp() {
        ApplicationProperties applicationProperties = new ApplicationProperties();
        applicationProperties.setHome(home.getRoot().getAbsolutePath());

        context = new AnnotationConfigApplicationContext();
        context.register(CachingConfig.class);
        context.registerBean(ConcurrentMapCacheManager.class, () -> new ConcurrentMapCacheManager());
        context.registerBean(FileHandler.class, () -> new FileHandler(new MimeTypeResolver(), null, null,
            new FilesystemResourceResolver(applicationProperties)));
        context.refresh();
        fileHandler = context.getBean(FileHandler.class);
    }

    @After
    public void tearDown() {
        context.close();
    }

    @Test
    public void fullSizeFileIsInTheSizeFolderOfTheApplicationHome() {
        Path fullSizeFile = fileHandler.getFullSizeFile(FILE_PATH).orElseThrow();

        assertEquals(home.getRoot().toPath().resolve("size"), fullSizeFile.getParent());
        assertTrue(fullSizeFile.getFileName().toString().matches("file\\.txt-[0-9a-f]{16}"));
    }

    @Test
    public void fullSizeFilesOfFilesWithTheSameNameAreDifferent() {
        assertNotEquals(fileHandler.getFullSizeFile(Path.of("/folder/file.txt")),
            fileHandler.getFullSizeFile(Path.of("/other/file.txt")));
    }

    @Test
    public void fullSizeIsSavedAsTextInTheFullSizeFile() throws Exception {
        fileHandler.setFullSize(FILE_PATH, 1234);

        assertEquals("1234\n" + FILE_PATH.toAbsolutePath(), Files.readString(fullSizeFile(FILE_PATH)));
    }

    @Test
    public void fullSizeIsReadFromAFullSizeFileWithoutFilePath() throws Exception {
        writeFullSizeFile(FILE_PATH, "5678");

        assertEquals(5678, fileHandler.getFullSize(FILE_PATH).longValue());
    }

    @Test
    public void savedFullSizeIsRead() {
        fileHandler.setFullSize(FILE_PATH, 1234);

        assertEquals(1234, fileHandler.getFullSize(FILE_PATH).longValue());
    }

    @Test
    public void fullSizeIsReadFromTheFullSizeFile() throws Exception {
        writeFullSizeFile(FILE_PATH, "5678\n");

        assertEquals(5678, fileHandler.getFullSize(FILE_PATH).longValue());
    }

    @Test
    public void fullSizeIsUnknownWithoutAFullSizeFile() {
        assertNull(fileHandler.getFullSize(FILE_PATH));
    }

    @Test
    public void fullSizeIsUnknownForAnInvalidFullSizeFile() throws Exception {
        writeFullSizeFile(FILE_PATH, "not a size");

        assertNull(fileHandler.getFullSize(FILE_PATH));
    }

    @Test
    public void fullSizeIsReadOnceFromTheFullSizeFile() throws Exception {
        writeFullSizeFile(FILE_PATH, "100");
        fileHandler.getFullSize(FILE_PATH);

        writeFullSizeFile(FILE_PATH, "200");

        assertEquals(100, fileHandler.getFullSize(FILE_PATH).longValue());
    }

    @Test
    public void savedFullSizeReplacesTheCachedOne() {
        assertNull(fileHandler.getFullSize(FILE_PATH));

        fileHandler.setFullSize(FILE_PATH, 300);

        assertEquals(300, fileHandler.getFullSize(FILE_PATH).longValue());
    }

    @Test
    public void fullSizesAreCachedByFilePath() {
        Path otherFile = Path.of("/other/file.txt");

        fileHandler.setFullSize(FILE_PATH, 10);
        fileHandler.setFullSize(otherFile, 20);

        assertEquals(10, fileHandler.getFullSize(FILE_PATH).longValue());
        assertEquals(20, fileHandler.getFullSize(otherFile).longValue());
    }

    @Test
    public void deletedFullSizeIsRemovedFromTheCache() {
        fileHandler.setFullSize(FILE_PATH, 300);
        assertEquals(300, fileHandler.getFullSize(FILE_PATH).longValue());

        fileHandler.deleteFullSize(FILE_PATH);

        assertFalse(Files.exists(fullSizeFile(FILE_PATH)));
        assertNull(fileHandler.getFullSize(FILE_PATH));
    }

    @Test
    public void deletingAMissingFullSizeIsAccepted() {
        fileHandler.deleteFullSize(FILE_PATH);

        assertNull(fileHandler.getFullSize(FILE_PATH));
    }

    @Test
    public void movedFullSizeIsTheFullSizeOfTheNewPath() {
        Path newPath = Path.of("/folder/renamed.txt");
        fileHandler.setFullSize(FILE_PATH, 300);
        // both full sizes are cached
        assertEquals(300, fileHandler.getFullSize(FILE_PATH).longValue());
        assertNull(fileHandler.getFullSize(newPath));

        fileHandler.moveFullSize(FILE_PATH, newPath);

        assertFalse(Files.exists(fullSizeFile(FILE_PATH)));
        assertTrue(Files.exists(fullSizeFile(newPath)));
        assertNull(fileHandler.getFullSize(FILE_PATH));
        assertEquals(300, fileHandler.getFullSize(newPath).longValue());
    }

    @Test
    public void movedFullSizeReplacesTheFullSizeOfTheNewPath() {
        Path newPath = Path.of("/folder/renamed.txt");
        fileHandler.setFullSize(FILE_PATH, 300);
        fileHandler.setFullSize(newPath, 999);

        fileHandler.moveFullSize(FILE_PATH, newPath);

        assertEquals(300, fileHandler.getFullSize(newPath).longValue());
    }

    @Test
    public void movingWithoutFullSizeDeletesTheFullSizeOfTheNewPath() {
        Path newPath = Path.of("/folder/renamed.txt");
        fileHandler.setFullSize(newPath, 999);

        fileHandler.moveFullSize(FILE_PATH, newPath);

        assertFalse(Files.exists(fullSizeFile(newPath)));
        assertNull(fileHandler.getFullSize(newPath));
    }

    @Test
    public void movedFullSizeSavesTheNewPathInTheFullSizeFile() throws Exception {
        Path newPath = Path.of("/folder/renamed.txt");
        fileHandler.setFullSize(FILE_PATH, 300);

        fileHandler.moveFullSize(FILE_PATH, newPath);

        assertEquals("300\n" + newPath.toAbsolutePath(), Files.readString(fullSizeFile(newPath)));
    }

    @Test
    public void fullSizesOfTheFilesInsideAMovedFolderAreMoved() {
        Path folder = Path.of("/folder");
        Path newFolder = Path.of("/renamed");
        Path file = Path.of("/folder/file.txt");
        Path innerFile = Path.of("/folder/sub/inner.txt");
        fileHandler.setFullSize(file, 10);
        fileHandler.setFullSize(innerFile, 20);
        // the full sizes of the new paths are cached as unknown
        assertNull(fileHandler.getFullSize(Path.of("/renamed/file.txt")));
        assertNull(fileHandler.getFullSize(Path.of("/renamed/sub/inner.txt")));

        fileHandler.moveFullSize(folder, newFolder);

        assertFalse(Files.exists(fullSizeFile(file)));
        assertFalse(Files.exists(fullSizeFile(innerFile)));
        assertNull(fileHandler.getFullSize(file));
        assertNull(fileHandler.getFullSize(innerFile));
        assertEquals(10, fileHandler.getFullSize(Path.of("/renamed/file.txt")).longValue());
        assertEquals(20, fileHandler.getFullSize(Path.of("/renamed/sub/inner.txt")).longValue());
    }

    @Test
    public void fullSizesOfMovedInnerFilesHaveTheNewPaths() throws Exception {
        Path innerFile = Path.of("/folder/sub/inner.txt");
        Path newInnerFile = Path.of("/renamed/sub/inner.txt");
        fileHandler.setFullSize(innerFile, 20);

        fileHandler.moveFullSize(Path.of("/folder"), Path.of("/renamed"));

        assertEquals("20\n" + newInnerFile.toAbsolutePath(), Files.readString(fullSizeFile(newInnerFile)));
    }

    @Test
    public void fullSizesOfFilesOutsideAMovedFolderAreKept() {
        Path sibling = Path.of("/folder-other/file.txt");
        Path other = Path.of("/other/file.txt");
        fileHandler.setFullSize(sibling, 10);
        fileHandler.setFullSize(other, 20);

        fileHandler.moveFullSize(Path.of("/folder"), Path.of("/renamed"));

        assertTrue(Files.exists(fullSizeFile(sibling)));
        assertTrue(Files.exists(fullSizeFile(other)));
        assertEquals(10, fileHandler.getFullSize(sibling).longValue());
        assertEquals(20, fileHandler.getFullSize(other).longValue());
    }

    @Test
    public void fullSizesWithoutFilePathAreNotMovedWithTheFolder() throws Exception {
        writeFullSizeFile(FILE_PATH, "5678");

        fileHandler.moveFullSize(Path.of("/folder"), Path.of("/renamed"));

        assertEquals(5678, fileHandler.getFullSize(FILE_PATH).longValue());
    }

    @Test
    public void fullSizeIsNotSavedWithoutApplicationHome() {
        FileHandler withoutHome = new FileHandler(new MimeTypeResolver(), null, null);

        assertEquals(Optional.empty(), withoutHome.getFullSizeFile(FILE_PATH));
        assertNull(withoutHome.setFullSize(FILE_PATH, 100));
        assertNull(withoutHome.getFullSize(FILE_PATH));
        withoutHome.deleteFullSize(FILE_PATH);
        withoutHome.moveFullSize(FILE_PATH, Path.of("/folder/renamed.txt"));
        assertEquals(0, home.getRoot().list().length);
    }

    private Path fullSizeFile(Path filePath) {
        return fileHandler.getFullSizeFile(filePath).orElseThrow();
    }

    private void writeFullSizeFile(Path filePath, String content) throws Exception {
        Path fullSizeFile = fullSizeFile(filePath);
        Files.createDirectories(fullSizeFile.getParent());
        Files.writeString(fullSizeFile, content);
    }

    @Configuration
    @EnableCaching
    static class CachingConfig {
    }
}
