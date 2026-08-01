package com.clouddrive.repository;

import com.clouddrive.entity.File;
import com.clouddrive.entity.Folder;
import com.clouddrive.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * FileRepository — Data access for the File entity.
 *
 * All queries that touch "active" files (not deleted) include the
 * "IsDeletedFalse" suffix, which adds "AND is_deleted = FALSE" to
 * every generated SQL query. This enforces the soft-delete pattern
 * at the data layer — no service class needs to remember to filter.
 *
 * Trash queries use "IsDeletedTrue" to retrieve only soft-deleted files.
 */
@Repository
public interface FileRepository extends JpaRepository<File, Long> {

    /**
     * Get all active (non-deleted) files inside a specific folder.
     *
     * WHY NEEDED:
     *   When a user opens a folder, the UI lists all files inside it.
     *   Soft-deleted files must be excluded — they belong in the Trash view.
     *
     * GENERATED SQL:
     *   SELECT * FROM files
     *   WHERE user_id = ? AND folder_id = ? AND is_deleted = FALSE
     */
    List<File> findByUserAndFolderAndIsDeletedFalse(User user, Folder folder);

    /**
     * Get all active files at the root level (not inside any folder).
     *
     * WHY NEEDED:
     *   Files uploaded without selecting a folder land at the root level
     *   (folder_id = NULL). This query fetches those files for the
     *   home/root directory view.
     *
     * "FolderIsNull" → "folder_id IS NULL"
     * Same reason as FolderRepository: use IsNull, never pass null directly.
     *
     * GENERATED SQL:
     *   SELECT * FROM files
     *   WHERE user_id = ? AND folder_id IS NULL AND is_deleted = FALSE
     */
    List<File> findByUserAndFolderIsNullAndIsDeletedFalse(User user);

    /**
     * Get all soft-deleted files for a user (the Trash view).
     *
     * WHY NEEDED:
     *   The Trash view shows files the user has deleted.
     *   From here they can restore or permanently delete them.
     *
     * Note: no IsDeletedFalse suffix here — we specifically WANT
     * is_deleted = TRUE files.
     *
     * GENERATED SQL:
     *   SELECT * FROM files WHERE user_id = ? AND is_deleted = TRUE
     */
    List<File> findByUserAndIsDeletedTrue(User user);

    /**
     * Get all starred (favourited) active files for a user.
     *
     * WHY NEEDED:
     *   The Starred/Favourites view shows files the user has starred
     *   across ALL folders. Starred deleted files are excluded because
     *   it makes no sense to favourite a trashed file.
     *
     * GENERATED SQL:
     *   SELECT * FROM files
     *   WHERE user_id = ? AND is_starred = TRUE AND is_deleted = FALSE
     */
    List<File> findByUserAndIsStarredTrueAndIsDeletedFalse(User user);

    /**
     * Search for active files by name (case-insensitive partial match).
     *
     * WHY NEEDED:
     *   The search bar in the UI lets users find files by typing part
     *   of the name. "ContainingIgnoreCase" generates a LIKE '%keyword%'
     *   query, matching "report" in "Q4 Report 2024.pdf".
     *
     * Note: for large datasets, a full-text search engine (e.g. Elasticsearch)
     * would be more efficient. LIKE '%keyword%' cannot use a regular B-tree index.
     * For the MVP, this is acceptable. Full-text indexing can be added later.
     *
     * GENERATED SQL:
     *   SELECT * FROM files
     *   WHERE user_id = ?
     *     AND LOWER(original_name) LIKE LOWER('%keyword%')
     *     AND is_deleted = FALSE
     */
    List<File> findByUserAndOriginalNameContainingIgnoreCaseAndIsDeletedFalse(
            User user,
            String keyword
    );
}
