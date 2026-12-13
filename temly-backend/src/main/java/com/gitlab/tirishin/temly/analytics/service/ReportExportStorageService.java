package com.gitlab.tirishin.temly.analytics.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class ReportExportStorageService {

    private final Path storageDirectory;

    public ReportExportStorageService(
            @Value("${application.exports.storage-path:./data/report-exports}") Path storageDirectory
    ) {
        this.storageDirectory = storageDirectory.toAbsolutePath().normalize();
    }

    public Path store(UUID storageKey, OutputWriter writer) throws IOException {
        Files.createDirectories(storageDirectory);
        Path target = resolve(storageKey);
        Path temporaryFile = Files.createTempFile(storageDirectory, storageKey.toString(), ".tmp");

        try {
            try (OutputStream output = Files.newOutputStream(temporaryFile, StandardOpenOption.WRITE)) {
                writer.write(output);
            }
            try {
                Files.move(temporaryFile, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temporaryFile);
            throw e;
        }
    }

    public Path resolve(UUID storageKey) {
        return storageDirectory.resolve(storageKey + ".xlsx").normalize();
    }

    public boolean delete(UUID storageKey) throws IOException {
        return Files.deleteIfExists(resolve(storageKey));
    }

    @FunctionalInterface
    public interface OutputWriter {
        void write(OutputStream output) throws IOException;
    }
}
