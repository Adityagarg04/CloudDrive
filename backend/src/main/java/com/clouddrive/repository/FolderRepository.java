package com.clouddrive.repository;

import com.clouddrive.entity.Folder;
import com.clouddrive.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * FolderRepository — Data access for the Folder entity.
 *
 * Handles all folder-tree queries: listing root folders,
 * listing sub-folders of a parent, and checking name uniqueness
 * before insertion.
 */
@Repository
public interface FolderRepository extends JpaRepository<Folder, Long> {

    /**
     * Get all root-level folders belonging to a user.
     *
     * WHY NEEDED:
     *   When a user opens CloudDrive, the first view shows their
     *   top-level folders (no parent). This is the "home" directory listing.
     *
     * GENERATED SQL:
     *   SELECT * FROM folders WHERE user_id = ? AND parent_id IS NULL
     *
     * "ParentIsNull" maps directly to SQL "IS NULL" — correct for
     * nullable FK columns. Do NOT use "ParentEquals(null)" — that
     * generates "= NULL" which never matches any row in SQL.
     */
    List<Folder> findByUserAndParentIsNull(User user);

    /**
     * Get all direct child folders of a given parent folder.
     *
     * WHY NEEDED:
     *   When a user opens a folder, the UI needs to list its immediate
     *   sub-folders. This query fetches only DIRECT children (depth + 1),
     *   not the entire subtree.
     *
     * GENERATED SQL:
     *   SELECT * FROM folders WHERE user_id = ? AND parent_id = ?
     */
    List<Folder> findByUserAndParent(User user, Folder parent);

    /**
     * Check whether a folder with the given name already exists
     * inside a specific parent folder for this user.
     *
     * WHY NEEDED:
     *   Before creating or renaming a folder, FolderService checks:
     *   "Does a folder named 'Photos' already exist inside this parent?"
     *   If yes, we reject the operation with a clear message:
     *   "A folder named 'Photos' already exists here."
     *   This enforces the business rule that sibling folder names
     *   must be unique within the same parent, per user.
     *
     * GENERATED SQL:
     *   SELECT COUNT(*) > 0 FROM folders
     *   WHERE user_id = ? AND parent_id = ? AND name = ?
     */
    boolean existsByUserAndParentAndName(User user, Folder parent, String name);

    /**
     * Check whether a folder with the given name already exists
     * at the root level for this user.
     *
     * WHY NEEDED:
     *   Same as above, but for the root level where parent IS NULL.
     *   A separate method is required because "ParentIsNull" generates
     *   "IS NULL" while passing a null parent to the method above would
     *   produce "= NULL" (which never matches — a known SQL gotcha).
     *
     * GENERATED SQL:
     *   SELECT COUNT(*) > 0 FROM folders
     *   WHERE user_id = ? AND parent_id IS NULL AND name = ?
     */
    boolean existsByUserAndParentIsNullAndName(User user, String name);
}
