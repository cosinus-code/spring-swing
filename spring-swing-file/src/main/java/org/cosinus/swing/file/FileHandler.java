/*
 * Copyright 2025 Cosinus Software
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package org.cosinus.swing.file;

import lombok.extern.slf4j.Slf4j;
import org.cosinus.swing.exec.ProcessExecutor;
import org.cosinus.swing.file.api.FileCompatibleApplications;
import org.cosinus.swing.file.api.FilePermissions;
import org.cosinus.swing.file.api.FileSystem;
import org.cosinus.swing.file.api.FileSystemRoot;
import org.cosinus.swing.file.mimetype.MimeTypeResolver;
import org.cosinus.swing.resource.FilesystemResourceResolver;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.createSymbolicLink;
import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.move;
import static java.nio.file.Files.readString;
import static java.nio.file.Files.writeString;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.attribute.PosixFilePermissions.asFileAttribute;
import static java.nio.file.attribute.PosixFilePermissions.fromString;
import static java.util.Optional.ofNullable;

/**
 * Proxy for handling files.
 */
@Slf4j
public class FileHandler {

    public static final String PROTOCOL_MARK = "://";

    public static final String FULL_SIZES_CACHE_NAME = "spring.swing.file.full.sizes";

    private static final String FULL_SIZES_CACHE_KEY = "#filePath.toAbsolutePath().toString()";

    public static final String FULL_SIZE_FOLDER = "size";

    public static final String HAS_ALGORITHM = "SHA-256";

    private static final int FULL_SIZE_PATH_HASH_LENGTH = 16;

    private final MimeTypeResolver mimeTypeResolver;

    private final FileSystem fileSystem;

    private List<? extends FileSystemRoot> fileSystemRoots;

    private final ProcessExecutor processExecutor;

    private final Desktop desktop;

    private final FilesystemResourceResolver filesystemResourceResolver;

    /**
     * Create a file handler without an application home folder, so without full size files.
     */
    public FileHandler(final MimeTypeResolver mimeTypeResolver,
                       final FileSystem fileSystem,
                       final ProcessExecutor processExecutor) {
        this(mimeTypeResolver, fileSystem, processExecutor, null);
    }

    /**
     * Create a file handler.
     *
     * @param filesystemResourceResolver the resolver of the application home folder, for the full size files
     */
    public FileHandler(final MimeTypeResolver mimeTypeResolver,
                       final FileSystem fileSystem,
                       final ProcessExecutor processExecutor,
                       final FilesystemResourceResolver filesystemResourceResolver) {
        this.mimeTypeResolver = mimeTypeResolver;
        this.fileSystem = fileSystem;
        this.processExecutor = processExecutor;
        this.filesystemResourceResolver = filesystemResourceResolver;
        this.desktop = initDesktop();
    }

    private Desktop initDesktop() {
        try {
            return Desktop.getDesktop();
        } catch (UnsupportedOperationException e) {
            log.warn(e.getMessage());
            return null;
        }
    }

    public Stream<Path> walk(Path path) {
        try {
            return Files.walk(path);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public Stream<Path> list(Path path) {
        try {
            return Files.list(path);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private List<Path> listRegularFiles(final Path folder) {
        try (Stream<Path> files = Files.list(folder)) {
            return files
                .filter(Files::isRegularFile)
                .toList();
        } catch (IOException ex) {
            log.warn("Failed to list the files from folder: {}", folder, ex);
            return List.of();
        }
    }

    public boolean isSameFile(Path path1, Path path2) {
        try {
            if (path1 == null && path2 == null) {
                return true;
            }
            if (path1 == null || path2 == null) {
                return false;
            }
            return path1.toFile().exists() &&
                path2.toFile().exists() &&
                Files.isSameFile(path1, path2);
        } catch (IOException ex) {
            log.error("Failed to compare files: {} and {}", path1, path2, ex);
            return false;
        }
    }

    public synchronized List<? extends FileSystemRoot> getFileSystemRoots() {
        if (fileSystemRoots == null) {
            fileSystemRoots = fileSystem.getFileSystemRoots();
        }
        return fileSystemRoots;
    }

    public boolean isTextCompatible(Path path) {
        return mimeTypeResolver.isTextCompatible(path) ||
            mimeTypeResolver.hasUnknownMimeType(path);
    }

    public boolean isImage(Path path) {
        return mimeTypeResolver.isImageCompatible(path);
    }

    public void reset() {
        fileSystemRoots = null;
    }

    public void mount(final FileSystemRoot fileSystemRoot) {
        fileSystem.mount(fileSystemRoot);
        reset();
    }

    public boolean delete(final File file, boolean moveToTrash) {
        return moveToTrash && desktop != null ?
            moveToTrash(file) :
            file.delete();
    }

    private boolean moveToTrash(final File file) {
        try {
            return desktop.moveToTrash(file);
        } catch (UnsupportedOperationException ex) {
            //fallback to particular os implementation
            return fileSystem.moveToTrash(file);
        }
    }

    public void open(final File file) {
        ofNullable(file)
            .map(fileSystem::findCompatibleApplicationsToExecuteFile)
            .map(FileCompatibleApplications::getDefaultApplication)
            .ifPresent(application -> processExecutor
                .execute(application.isRunInTerminal(), false, application.getCommandToExecuteFile(file)));
//        processExecutor.executeFile(file);
    }

    public void copyPermissions(File fileSource, File fileTarget) {
        fileSystem.copyPermissions(fileSource, fileTarget);
    }

    public Optional<String> getTypeDescription(final File file) {
        return fileSystem.getFileTypeDescription(file.toPath(), file.isDirectory());
    }

    public Optional<String> getTypeDescription(final Path path, boolean isDirectory) {
        return fileSystem.getFileTypeDescription(path, isDirectory);
    }

    public boolean isLink(final File file) {
        return ofNullable(file)
            .map(File::toPath)
            .map(Files::isSymbolicLink)
            .orElse(false);
    }

    public Path getLinkedPath(final File file) {
        return ofNullable(file)
            .map(File::toPath)
            .map(path -> {
                try {
                    return path.toRealPath();
                } catch (IOException e) {
                    log.warn("Failed to read symbolic link: {}", path, e);
                    return null;
                }
            })
            .orElse(null);
    }

    public File toFile(Path path, final String name, final boolean isParent) {
        return ofNullable(path)
            .map(Path::toFile)
            .filter(File::exists)
            .orElseGet(() -> createVirtualFile(path, name, isParent));
    }

    public File createVirtualFile(final Path path, final String name, final boolean isParent) {
        String fileName = ofNullable(path)
            .map(Objects::toString)
            .or(() -> ofNullable(name))
            .orElse("tmp");
        return new File(fileName) {
            @Override
            public boolean isDirectory() {
                return isParent;
            }
        };
    }

    public FilePermissions getFilePermissions(final File file) {
        return fileSystem.getFilePermissions(file);
    }

    public void setFilePermissions(final File file, final FilePermissions permissions) {
        fileSystem.setPermissions(file, permissions);
    }

    public void setUserShare(final File file, final FilePermissions permissions) {
        fileSystem.setUserShare(file, permissions);
    }

    public void setOwnerForFile(final File file, final String ownerName, final String groupName) {
        fileSystem.setOwnerForFile(file, ownerName, groupName);
    }

    public void createLink(final Path linkPath, final Path targetPath) {
        try {
            if (Files.exists(linkPath)) {
                throw new IOException("There is already a file at the link path: " + linkPath);
            }
            createSymbolicLink(linkPath, targetPath);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Get the file to save the full size of a file in:
     * "[application.home]/size/[file-name]-[path-hash]", where the path hash makes the full size file name unique.
     *
     * @param filePath the path of the file
     * @return the full size file, or {@link Optional#empty()} if there is no application home folder or no path
     */
    public Optional<Path> getFullSizeFile(final Path filePath) {
        return ofNullable(filesystemResourceResolver)
            .flatMap(resolver -> ofNullable(filePath)
                .map(this::getFullSizeFileName)
                .flatMap(fileName -> resolver.getFilePath(Paths.get(FULL_SIZE_FOLDER, fileName))));
    }

    private String getFullSizeFileName(final Path filePath) {
        String fileName = ofNullable(filePath.getFileName())
            .map(Path::toString)
            .orElse("");
        return fileName + "-" + hash(filePath);
    }

    private String hash(final Path filePath) {
        try {
            byte[] hash = MessageDigest
                .getInstance(HAS_ALGORITHM)
                .digest(filePath.toAbsolutePath().toString().getBytes(UTF_8));
            return HexFormat.of()
                .formatHex(hash)
                .substring(0, FULL_SIZE_PATH_HASH_LENGTH);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * Save the full size of a file (e.g. the size the file will have when its copy is complete)
     * as text in its full size file (see {@link #getFullSizeFile(Path)}).
     * <p>
     * The first line of the full size file is the full size, and the second line is the absolute path of the file,
     * used to find the full size files of the files inside a folder (see {@link #moveFullSize(Path, Path)}).
     * <p>
     * If a cache configuration is defined in the application, the saved full size is also cached
     * by the file path, so that it is returned by {@link #getFullSize(Path)}.
     *
     * @param filePath the path of the file
     * @param fullSize the full size to save
     * @return the saved full size
     */
    @CachePut(value = FULL_SIZES_CACHE_NAME, key = FULL_SIZES_CACHE_KEY)
    public Long setFullSize(final Path filePath, final long fullSize) {
        return getFullSizeFile(filePath)
            .map(fullSizeFile -> {
                try {
                    writeFullSizeFile(fullSizeFile, filePath, fullSize);
                    return fullSize;
                } catch (IOException ex) {
                    log.warn("Failed to save the full size to file: {}", fullSizeFile, ex);
                    return null;
                }
            })
            .orElse(null);
    }

    /**
     * Read the full size of a file saved by {@link #setFullSize(Path, long)} in its full size file.
     * <p>
     * If a cache configuration is defined in the application, the full size is cached by the file path,
     * to avoid reading the full size file each time.
     *
     * @param filePath the path of the file
     * @return the saved full size
     * or has no valid size
     */
    @Cacheable(value = FULL_SIZES_CACHE_NAME, key = FULL_SIZES_CACHE_KEY)
    public Long getFullSize(final Path filePath) {
        return getFullSizeFile(filePath)
            .filter(Files::isRegularFile)
            .map(fullSizeFile -> {
                try {
                    return Long.parseLong(readString(fullSizeFile, UTF_8)
                        .lines()
                        .findFirst()
                        .orElse("")
                        .trim());
                } catch (IOException | NumberFormatException ex) {
                    log.warn("Failed to read the full size from file: {}", fullSizeFile, ex);
                    return null;
                }
            })
            .orElse(null);
    }

    /**
     * Delete the full size file of a file (see {@link #getFullSizeFile(Path)}),
     * and remove its full size from the cache, if a cache configuration is defined in the application.
     *
     * @param filePath the path of the file
     */
    @CacheEvict(value = FULL_SIZES_CACHE_NAME, key = FULL_SIZES_CACHE_KEY)
    public void deleteFullSize(final Path filePath) {
        try {
            getFullSizeFile(filePath)
                .ifPresent(this::deleteFile);
        } catch (UncheckedIOException ex) {
            log.warn("Failed to delete the full size file for: {}", filePath, ex);
        }
    }

    /**
     * Move the full size file of a file to the full size file of its new path (e.g. when the file is renamed),
     * together with the full size files of all the files inside it, if the file is a folder,
     * and clear the full sizes cache, if a cache configuration is defined in the application.
     * <p>
     * If the file has no full size file, the full size file of its new path is deleted, if any,
     * since it doesn't correspond to the file at the new path.
     * <p>
     * The files inside a folder are found by the file paths saved in the full size files,
     * so the full size files saved without a file path are not moved with the folder.
     *
     * @param filePath    the path of the file
     * @param newFilePath the new path of the file
     */
    @CacheEvict(value = FULL_SIZES_CACHE_NAME, allEntries = true)
    public void moveFullSize(final Path filePath, final Path newFilePath) {
        if (filePath == null || newFilePath == null) {
            return;
        }
        getFullSizeFile(filePath)
            .ifPresent(fullSizeFile -> getFullSizeFile(newFilePath)
                .ifPresent(newFullSizeFile -> {
                    try {
                        if (Files.isRegularFile(fullSizeFile)) {
                            moveFullSizeFile(fullSizeFile, newFilePath, newFullSizeFile);
                        } else {
                            deleteIfExists(newFullSizeFile);
                        }
                    } catch (IOException ex) {
                        log.warn("Failed to move the full size file {} to {}", fullSizeFile, newFullSizeFile, ex);
                    }
                }));
        moveInnerFullSizes(filePath, newFilePath);
    }

    /**
     * Move the full size files of the files inside a folder to the full size files of their new paths,
     * relative to the new path of the folder.
     *
     * @param folderPath    the path of the folder
     * @param newFolderPath the new path of the folder
     */
    private void moveInnerFullSizes(final Path folderPath, final Path newFolderPath) {
        // compared as text paths, to not depend on the file system of the folder path
        Path folder = Paths.get(folderPath.toAbsolutePath().toString());
        Path newFolder = Paths.get(newFolderPath.toAbsolutePath().toString());
        getFullSizeFolder()
            .filter(Files::isDirectory)
            .map(this::listRegularFiles)
            .orElseGet(List::of)
            .forEach(fullSizeFile -> readFullSizeFilePath(fullSizeFile)
                .filter(path -> !path.equals(folder) && path.startsWith(folder))
                .map(path -> newFolder.resolve(folder.relativize(path).toString()))
                .ifPresent(newPath -> getFullSizeFile(newPath)
                    .ifPresent(newFullSizeFile -> {
                        try {
                            moveFullSizeFile(fullSizeFile, newPath, newFullSizeFile);
                        } catch (IOException ex) {
                            log.warn("Failed to move the full size file {} to {}", fullSizeFile, newFullSizeFile, ex);
                        }
                    })));
    }

    private Optional<Path> getFullSizeFolder() {
        return ofNullable(filesystemResourceResolver)
            .flatMap(resolver -> resolver.getFilePath(Paths.get(FULL_SIZE_FOLDER)));
    }

    public boolean deleteFile(Path filePath) {
        try {
            return deleteIfExists(filePath);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to delete file: " + filePath, e);
        }
    }

    /**
     * Read the file path saved on the second line of a full size file.
     *
     * @param fullSizeFile the full size file
     * @return the file path, or {@link Optional#empty()} if the full size file has no file path
     */
    private Optional<Path> readFullSizeFilePath(final Path fullSizeFile) {
        try {
            return readString(fullSizeFile, UTF_8)
                .lines()
                .skip(1)
                .findFirst()
                .map(String::trim)
                .filter(path -> !path.isEmpty())
                .map(Paths::get);
        } catch (IOException | RuntimeException ex) {
            log.warn("Failed to read the file path from the full size file: {}", fullSizeFile, ex);
            return Optional.empty();
        }
    }

    /**
     * Move a full size file to the full size file of a new file path, saving the new file path in it.
     */
    private void moveFullSizeFile(final Path fullSizeFile,
                                  final Path newFilePath,
                                  final Path newFullSizeFile) throws IOException {
        move(fullSizeFile, newFullSizeFile, REPLACE_EXISTING);
        String fullSize = readString(newFullSizeFile, UTF_8).lines()
            .findFirst()
            .orElse("")
            .trim();
        writeString(newFullSizeFile, fullSize + "\n" + newFilePath.toAbsolutePath(), UTF_8);
    }

    private void writeFullSizeFile(final Path fullSizeFile,
                                   final Path filePath,
                                   final long fullSize) throws IOException {
        createDirectories(fullSizeFile.getParent());
        writeString(fullSizeFile, fullSize + "\n" + filePath.toAbsolutePath(), UTF_8);
    }

    public boolean exists(Path path) {
        return Files.exists(path);
    }

    public Path createDirectories(Path dir, FileAttribute<?>... attrs) {
        try {
            return Files.createDirectories(dir, attrs);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create directories: " + dir, e);
        }
    }

    public Path createDirectory(Path dir, String permissions) {
        return createDirectory(dir, asFileAttribute(fromString(permissions)));
    }

    public Path createDirectory(Path dir, FileAttribute<?>... attrs) {
        try {
            return Files.createDirectory(dir, attrs);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create directory: " + dir, e);
        }
    }
}
