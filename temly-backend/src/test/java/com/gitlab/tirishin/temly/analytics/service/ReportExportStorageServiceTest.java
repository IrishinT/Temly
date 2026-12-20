package com.gitlab.tirishin.temly.analytics.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

class ReportExportStorageServiceTest {

    @Test
    void storesCompleteFileAndDeletesIt(@TempDir Path directory) throws Exception {
        var storage = new ReportExportStorageService(directory);
        UUID key = UUID.randomUUID();

        Path stored = storage.store(key, output -> output.write(new byte[]{1, 2, 3}));

        assertThat(stored).isEqualTo(storage.resolve(key));
        assertThat(Files.readAllBytes(stored)).containsExactly(1, 2, 3);
        assertThat(storage.delete(key)).isTrue();
        assertThat(storage.delete(key)).isFalse();
    }

    @Test
    void removesTemporaryFileWhenWritingFails(@TempDir Path directory) {
        var storage = new ReportExportStorageService(directory);
        UUID key = UUID.randomUUID();

        assertThatIOException().isThrownBy(() -> storage.store(key, output -> {
            output.write(1);
            throw new IOException("failed");
        }));

        assertThat(storage.resolve(key)).doesNotExist();
        try (var files = Files.list(directory)) {
            assertThat(files).isEmpty();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
