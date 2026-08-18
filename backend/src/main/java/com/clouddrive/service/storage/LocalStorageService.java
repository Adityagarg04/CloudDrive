package com.clouddrive.service.storage;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * LocalStorageService — Stores files on the local filesystem.
 *
 * This is the active storage implementation in the MVP.
 * It implements {@link StorageService} and is auto-selected when
 * {@code storage.provider=local} (or when the property is absent entirely).
 *
 * -------------------------------------------------------------------
 * Activation via @ConditionalOnProperty
 * -------------------------------------------------------------------
 * Spring only creates this bean when:
 *   storage.provider=local   (explicit)
 *   OR the property is missing (matchIfMissing = true → default)
 *
 * To switch to S3 in the future:
 *   1. Implement S3StorageService (same interface, 3 methods)
 *   2. Set storage.provider=s3 in application.properties
 *   3. LocalStorageService becomes inactive automatically
 *   Zero changes to FileService, FileController, or any entity.
 *
 * -------------------------------------------------------------------
 * Directory Structure on Disk
 * -------------------------------------------------------------------
 * {storage.root}/               ← created by @PostConstruct on startup
 * └── {userId}/                 ← created on first upload by that user
 *     └── {uuid}-{filename}     ← one file per upload
 *
 * Example (storage.root=./uploads):
 *   ./uploads/42/a3b4c5d6e7f89012abcdef1234567890-project_report.pdf
 *
 * -------------------------------------------------------------------
 * Collision Safety
 * -------------------------------------------------------------------
 * Every stored file gets a UUID prefix (32 hex chars = 128 bits of
 * randomness) prepended to the sanitised original filename.
 *
 * Two users uploading "resume.pdf" simultaneously:
 *   User 7  → 42/abcdef...01-resume.pdf
 *   User 99 → 99/abcdef...99-resume.pdf
 * Same user uploading "resume.pdf" twice:
 *   → 42/aaaaaa-resume.pdf  (first upload)
 *   → 42/bbbbbb-resume.pdf  (second upload, different UUID)
 * Both are distinct. Collision probability is negligible.
 *
 * -------------------------------------------------------------------
 * Security: Path Traversal Defense
 * -------------------------------------------------------------------
 * Attack: storagePath = "../../etc/passwd"
 *
 * Without protection:
 *   rootLocation.resolve("../../etc/passwd") → /etc/passwd  ← DANGEROUS
 *
 * With protection (validatePathIsInsideRoot):
 *   .normalize() → /etc/passwd
 *   /etc/passwd.startsWith(/app/uploads) → FALSE → REJECTED
 *
 * Every path resolved in this class goes through validatePathIsInsideRoot()
 * before any I/O operation. No file is ever read, written, or deleted
 * outside the configured storage root.
 */
@Slf4j
@Service
@ConditionalOnProperty(
        name         = "storage.provider",
        havingValue  = "local",
        matchIfMissing = true   // local is the default if property is absent
)
public class LocalStorageService implements StorageService {

    /**
     * Root directory for all stored files.
     * Injected from application.properties: storage.root
     * Default: ./uploads (relative to the working directory — the backend/ folder)
     *
     * In production: set an absolute path, e.g., /var/clouddrive/uploads
     */
    @Value("${storage.root:./uploads}")
    private String storageRoot;

    /**
     * Absolute, normalised Path of the storage root.
     * Set once in @PostConstruct and reused for all operations.
     */
    private Path rootLocation;

    /**
     * Initialise the storage root directory.
     *
     * Runs automatically after Spring injects @Value properties but
     * before the application accepts HTTP requests. Creates the root
     * directory (and any missing parent directories) if it doesn't exist.
     *
     * If directory creation fails, the application refuses to start —
     * better to fail fast here than to crash on the first upload.
     */
    @PostConstruct
    public void init() {
        rootLocation = Paths.get(storageRoot).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootLocation);
            log.info("LocalStorageService ready. Storage root: {}", rootLocation);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not create storage root directory: " + rootLocation
                    + ". Check that the application has write permission.", e);
        }
    }

    // -------------------------------------------------------------------
    // StorageService implementation
    // -------------------------------------------------------------------

    /**
     * {@inheritDoc}
     *
     * <p>Implementation steps:
     * <ol>
     *   <li>Sanitise the original filename (strip unsafe characters)</li>
     *   <li>Prepend a random UUID to guarantee uniqueness</li>
     *   <li>Resolve the absolute target path</li>
     *   <li>Security check: ensure target is inside rootLocation</li>
     *   <li>Create the per-user subdirectory if it doesn't exist</li>
     *   <li>Copy the file bytes using {@link Files#copy}</li>
     *   <li>Return the relative storagePath: "{userId}/{uuid}-{filename}"</li>
     * </ol>
     *
     * @throws RuntimeException if the target directory cannot be created
     *                          or the file bytes cannot be written
     */
    @Override
    public String store(MultipartFile file, Long userId, String originalFilename) {

        // Step 1: Sanitise — remove characters unsafe on any OS or URL
        String sanitized = sanitizeFilename(originalFilename);

        // Step 2: Prepend UUID (128 bits of randomness, dashes removed for cleanliness)
        // Result: "a3b4c5d6e7f89012abcdef1234567890-resume.pdf"
        String uniqueFilename = UUID.randomUUID().toString().replace("-", "")
                + "-" + sanitized;

        // Step 3: Build the relative storagePath (saved in the database)
        // Format: "{userId}/{uniqueFilename}"
        // Example: "42/a3b4c5d6e7f89012abcdef1234567890-resume.pdf"
        String storagePath = userId + "/" + uniqueFilename;

        // Step 4: Resolve absolute paths
        Path userDir    = rootLocation.resolve(userId.toString());
        Path targetPath = userDir.resolve(uniqueFilename);

        // Step 5: Security check before any I/O
        validatePathIsInsideRoot(targetPath);

        try {
            // Step 6: Create the per-user directory (no-op if it already exists)
            Files.createDirectories(userDir);

            // Step 7: Copy bytes from the HTTP request stream to disk
            // REPLACE_EXISTING: safe because the UUID prefix makes collisions
            // essentially impossible; this flag handles the negligible edge case.
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            log.debug("Stored file '{}' for user {} → {}", originalFilename, userId, storagePath);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to store file '" + originalFilename + "': " + e.getMessage(), e);
        }

        return storagePath;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Returns a {@link UrlResource} wrapping the resolved file path.
     * Spring MVC streams this Resource to the HTTP client — the file is
     * never fully loaded into JVM heap memory.
     *
     * @throws RuntimeException if the file doesn't exist, is unreadable,
     *                          or the path fails the security check
     */
    @Override
    public Resource load(String storagePath) {
        Path filePath = resolveAndValidate(storagePath);

        try {
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists()) {
                throw new RuntimeException(
                        "File not found in storage: " + storagePath);
            }
            if (!resource.isReadable()) {
                throw new RuntimeException(
                        "File exists but is not readable: " + storagePath);
            }

            return resource;

        } catch (MalformedURLException e) {
            // Should never happen with a valid normalised Path, but handle it
            throw new RuntimeException("Invalid storage path: " + storagePath, e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Uses {@link Files#deleteIfExists} — idempotent by design.
     * If the file is already absent (e.g., deleted by an earlier call or
     * manual cleanup), a warning is logged but no exception is thrown.
     * This prevents double-delete from causing a 500 error.
     *
     * @throws RuntimeException if deletion fails for a reason other than
     *                          the file already being absent
     */
    @Override
    public void delete(String storagePath) {
        Path filePath = resolveAndValidate(storagePath);

        try {
            boolean deleted = Files.deleteIfExists(filePath);
            if (deleted) {
                log.debug("Deleted file from storage: {}", storagePath);
            } else {
                // Not an error — the file may have been cleaned up already
                log.warn("Delete called but file was already absent: {}", storagePath);
            }
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to delete file '" + storagePath + "': " + e.getMessage(), e);
        }
    }

    // -------------------------------------------------------------------
    // Private helper methods
    // -------------------------------------------------------------------

    /**
     * Resolve a relative storagePath against rootLocation, normalise it,
     * validate it stays inside the root, and return the absolute Path.
     *
     * Called by load() and delete() before every I/O operation.
     */
    private Path resolveAndValidate(String storagePath) {
        Path resolved = rootLocation.resolve(storagePath).normalize();
        validatePathIsInsideRoot(resolved);
        return resolved;
    }

    /**
     * Path traversal defence.
     *
     * After normalisation, the resolved path MUST still begin with the
     * absolute rootLocation. If it doesn't, the storagePath contained
     * directory traversal sequences (e.g., "../../etc/passwd") that
     * resolve to a location outside the permitted root.
     *
     * Example:
     *   rootLocation  = /app/uploads
     *   storagePath   = "../../etc/passwd"
     *   resolved      = /etc/passwd          (after normalize)
     *   startsWith check: /etc/passwd.startsWith(/app/uploads) → FALSE
     *   → RuntimeException thrown, no I/O performed
     *
     * @throws RuntimeException immediately, before any disk access
     */
    private void validatePathIsInsideRoot(Path resolvedPath) {
        if (!resolvedPath.toAbsolutePath().startsWith(rootLocation)) {
            log.error("Path traversal attempt blocked. Resolved path '{}' is outside root '{}'",
                    resolvedPath, rootLocation);
            throw new RuntimeException(
                    "Security violation: storage path escapes the permitted root directory.");
        }
    }

    /**
     * Sanitise a user-supplied filename before it touches the filesystem.
     *
     * Allowed characters: a-z A-Z 0-9 . - _
     * Everything else is replaced with an underscore.
     * Consecutive underscores are collapsed into one (cosmetic).
     *
     * Why these characters?
     *   - Safe on Linux, macOS, and Windows filesystems
     *   - Safe in URLs without encoding
     *   - No path separators (/ or \), no null bytes, no shell metacharacters
     *
     * Edge case: if the result is blank (e.g., input was all special chars),
     * fall back to "file" to guarantee a non-empty, valid filename.
     *
     * @param filename the original filename from the HTTP upload request
     * @return a non-empty, filesystem-safe filename string
     */
    private String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "file";
        }
        String sanitized = filename
                .trim()
                .replaceAll("[^a-zA-Z0-9._-]", "_")  // replace unsafe chars
                .replaceAll("_+", "_")                 // collapse consecutive _
                .replaceAll("^_+|_+$", "");            // trim leading/trailing _

        return sanitized.isBlank() ? "file" : sanitized;
    }
}
