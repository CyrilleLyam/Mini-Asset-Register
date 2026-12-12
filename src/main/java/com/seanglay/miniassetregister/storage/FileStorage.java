package com.seanglay.miniassetregister.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(FileStorageProperties.class)
public class FileStorage {

    private final Path directory;

    public FileStorage(FileStorageProperties properties) {
        this.directory = properties.getDirectory().toAbsolutePath().normalize();
    }

    public void save(String name, byte[] content) {
        try {
            Files.createDirectories(directory);
            Files.write(resolve(name), content);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not store the file", ex);
        }
    }

    public Resource load(String name) {
        return new FileSystemResource(resolve(name));
    }

    public void delete(String name) {
        try {
            Files.deleteIfExists(resolve(name));
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not delete the file", ex);
        }
    }

    private Path resolve(String name) {
        Path file = directory.resolve(name).normalize();
        if (!file.startsWith(directory)) {
            throw new IllegalArgumentException("Invalid file name");
        }
        return file;
    }
}
