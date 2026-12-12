package com.campusfix.control;

import com.campusfix.exception.NotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Saves photos as files under {@code <data-dir>/attachments} and reads them back. */
@Component
public class AttachmentStorage {

    private static final Logger LOG = LoggerFactory.getLogger(AttachmentStorage.class);

    private final Path folder;

    /**
     * @param dataDir the backend's data folder; photos go into its {@code attachments} sub-folder
     */
    public AttachmentStorage(@Value("${campusfix.data-dir:data}") String dataDir) {
        this.folder = Path.of(dataDir, "attachments").toAbsolutePath().normalize();
    }

    /**
     * Writes a photo to disk under a new random name.
     *
     * @param contentType image/jpeg or image/png; decides the file extension
     * @param bytes the photo
     * @return the name of the new file inside the attachments folder
     * @throws UncheckedIOException if the file cannot be written
     */
    public String save(String contentType, byte[] bytes) {
        String fileName = UUID.randomUUID() + extensionFor(contentType);
        try {
            Files.createDirectories(folder);
            Files.write(folder.resolve(fileName), bytes);
        } catch (IOException e) {
            LOG.error("Could not store attachment {}", fileName, e);
            throw new UncheckedIOException("Could not store the photo", e);
        }
        LOG.info("Stored attachment {} ({} bytes)", fileName, bytes.length);
        return fileName;
    }

    /**
     * Reads a stored photo.
     *
     * @param fileName a name returned earlier by {@link #save}
     * @return the photo's bytes
     * @throws NotFoundException if there is no such file, or the name points outside the folder
     * @throws UncheckedIOException if the file exists but cannot be read
     */
    public byte[] read(String fileName) {
        Path file = folder.resolve(fileName).normalize();
        if (!file.startsWith(folder) || !Files.isRegularFile(file)) {
            throw new NotFoundException("Attachment not found");
        }
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            LOG.error("Could not read attachment {}", fileName, e);
            throw new UncheckedIOException("Could not read the photo", e);
        }
    }

    private static String extensionFor(String contentType) {
        return "image/png".equalsIgnoreCase(contentType) ? ".png" : ".jpg";
    }
}