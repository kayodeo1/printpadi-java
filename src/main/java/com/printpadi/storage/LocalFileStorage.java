package com.printpadi.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Dev storage: writes under {@code ${user.home}/printpadi-files}, mirroring the
 * Django local {@code media/} FileSystemStorage. Keys are storage-relative POSIX
 * paths and are resolved safely beneath the root.
 */
@jakarta.enterprise.inject.Vetoed
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage() {
        this(Paths.get(System.getProperty("user.home"), "printpadi-files"));
    }

    public LocalFileStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    private Path resolve(String key) {
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) {
            throw new StorageException("Illegal storage key: " + key);
        }
        return p;
    }

    @Override
    public String save(String prefix, String filename, byte[] content) {
        return saveAt(StorageKeys.uuidKey(prefix, filename), content);
    }

    @Override
    public String saveAt(String key, byte[] content) {
        try {
            Path target = resolve(key);
            Files.createDirectories(target.getParent());
            Files.write(target, content);
            return key;
        } catch (IOException e) {
            throw new StorageException("Could not write " + key, e);
        }
    }

    @Override
    public byte[] read(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (IOException e) {
            throw new StorageException("Could not read " + key, e);
        }
    }

    @Override
    public InputStream open(String key) {
        try {
            return Files.newInputStream(resolve(key));
        } catch (IOException e) {
            throw new StorageException("Could not open " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new StorageException("Could not delete " + key, e);
        }
    }

    @Override
    public boolean exists(String key) {
        return Files.exists(resolve(key));
    }
}
