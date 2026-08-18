package com.clouddrive.service.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * StorageService — Abstraction over the physical file storage backend.
 *
 * This interface is the single boundary between business logic and the
 * storage implementation. All controllers and services interact ONLY with
 * this interface — they never reference LocalStorageService or
 * S3StorageService directly.
 *
 * -------------------------------------------------------------------
 * Why an Interface?
 * -------------------------------------------------------------------
 * Using an interface means the storage backend is a plug-in detail:
 *
 *   FileService
 *       │  depends on
 *       ▼
 *   StorageService  ◄──── LocalStorageService  (MVP, active now)
 *                   ◄──── S3StorageService     (future, one class away)
 *
 * To switch from local storage to AWS S3:
 *   1. Implement S3StorageService (implement these 3 methods)
 *   2. Change storage.provider=s3 in application.properties
 *   3. Done — zero changes to FileService, FileController, or entities
 *
 * -------------------------------------------------------------------
 * The Three Operations
 * -------------------------------------------------------------------
 * Every file lifecycle is covered by exactly three operations:
 *
 *   store()  → called at upload time
 *   load()   → called at download time
 *   delete() → called when a file is permanently removed
 *
 * -------------------------------------------------------------------
 * Storage Path Contract
 * -------------------------------------------------------------------
 * store() returns a storagePath string. This exact string is:
 *   - Saved in the File entity's storagePath field
 *   - Saved in the files.storage_path database column
 *   - Passed back to load() and delete() on future requests
 *
 * The storagePath format is defined by the implementation:
 *   LocalStorageService → "{userId}/{uuid}-{sanitisedFilename}"
 *   S3StorageService    → "{userId}/{uuid}-{sanitisedFilename}"  (same!)
 *
 * Keeping the format identical between implementations means the
 * stored path in the database remains valid if the provider is swapped.
 */
public interface StorageService {

    /**
     * Persist a newly uploaded file to the storage backend.
     *
     * This method is called once per upload. It:
     *   1. Generates a unique, collision-safe storage path
     *   2. Writes the file content to the backend (disk / S3 / etc.)
     *   3. Returns the storagePath to be saved in the database
     *
     * @param file             the multipart file from the HTTP upload request
     * @param userId           ID of the user uploading the file;
     *                         used to namespace files per user
     *                         (e.g., "42/uuid-resume.pdf")
     * @param originalFilename the user-facing filename from the upload request;
     *                         sanitised by the implementation before use
     * @return the storagePath string to persist in the File entity;
     *         never null, never empty
     * @throws RuntimeException if the file cannot be written to the backend
     */
    String store(MultipartFile file, Long userId, String originalFilename);

    /**
     * Retrieve a stored file as a Spring {@link Resource} for HTTP streaming.
     *
     * The returned Resource is passed directly to a ResponseEntity so Spring
     * MVC can stream the bytes to the client without loading the whole file
     * into memory. The caller sets the Content-Type and Content-Disposition
     * headers based on the File entity's mimeType and originalName fields.
     *
     * @param storagePath the path returned by {@link #store} and persisted
     *                    in the File entity
     * @return a readable, non-null Resource pointing to the file content
     * @throws RuntimeException if the file does not exist or cannot be read
     */
    Resource load(String storagePath);

    /**
     * Permanently delete the physical file from the storage backend.
     *
     * This is called when a file is permanently removed (not soft-deleted).
     * Soft deletion only sets File.isDeleted = true in the database and does
     * NOT call this method — the physical file is retained until the
     * permanent deletion is confirmed.
     *
     * Implementations must handle the case where the file no longer exists
     * on the backend gracefully (no exception for already-deleted files).
     *
     * @param storagePath the path returned by {@link #store} and persisted
     *                    in the File entity
     * @throws RuntimeException if deletion fails for a reason other than
     *                          the file already being absent
     */
    void delete(String storagePath);
}
