package com.campusfix.control;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import com.campusfix.exception.NotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.MockedStatic;

public class AttachmentStorageTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private AttachmentStorage storage;

    @Before
    public void setUp() {
        storage = new AttachmentStorage(temp.getRoot().getAbsolutePath());
    }

    @Test
    public void save_jpeg_thenRead_returnsTheSameBytes() {
        byte[] bytes = {1, 2, 3, 4};

        String name = storage.save("image/jpeg", bytes);

        assertTrue(name.endsWith(".jpg"));
        assertArrayEquals(bytes, storage.read(name));
    }

    @Test
    public void save_png_usesThePngExtension() {
        String name = storage.save("image/png", new byte[] {1});

        assertTrue(name.endsWith(".png"));
    }

    @Test
    public void save_twice_givesDifferentNames() {
        String first = storage.save("image/jpeg", new byte[] {1});
        String second = storage.save("image/jpeg", new byte[] {1});

        assertNotEquals(first, second);
    }

    @Test
    public void read_missingFile_throwsNotFound() {
        assertThrows(NotFoundException.class, () -> storage.read("nothing.jpg"));
    }

    @Test
    public void read_nameOutsideTheFolder_throwsNotFound() throws IOException {
        Files.write(temp.getRoot().toPath().resolve("secret.txt"), new byte[] {9});

        assertThrows(NotFoundException.class, () -> storage.read("../secret.txt"));
    }

    @Test
    public void save_folderCannotBeCreated_throwsUncheckedIOException() throws IOException {
        Path notAFolder = temp.newFile("blocker").toPath();
        AttachmentStorage broken = new AttachmentStorage(notAFolder.toString());

        assertThrows(UncheckedIOException.class,
                () -> broken.save("image/jpeg", new byte[] {1}));
    }

    @Test
    public void read_fileCannotBeRead_throwsUncheckedIOException() {
        try (MockedStatic<Files> files = mockStatic(Files.class)) {
            files.when(() -> Files.isRegularFile(any(Path.class))).thenReturn(true);
            files.when(() -> Files.readAllBytes(any(Path.class)))
                    .thenThrow(new IOException("disk error"));

            assertThrows(UncheckedIOException.class, () -> storage.read("photo.jpg"));
        }
    }
}