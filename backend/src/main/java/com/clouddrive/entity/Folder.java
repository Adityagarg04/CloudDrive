package com.clouddrive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Folder — Maps to the "folders" table.
 *
 * Models a directory in the CloudDrive file system. Folders can contain
 * files and other folders, forming a tree up to 10 levels deep.
 *
 * -------------------------------------------------------------------
 * Self-Referencing Relationship (Adjacency List Pattern)
 * -------------------------------------------------------------------
 * The "parent" field is a @ManyToOne that points back to Folder itself.
 * This is called an "adjacency list" — each row stores its direct parent.
 *
 * Example in the database:
 *   id=1, name="Photos",  parent_id=NULL, depth=0  → root folder
 *   id=2, name="2024",    parent_id=1,    depth=1  → inside Photos
 *   id=3, name="July",    parent_id=2,    depth=2  → inside 2024
 *
 * In Java: folder.getParent() returns the parent Folder object
 *          (Hibernate loads it lazily on first access).
 *
 * -------------------------------------------------------------------
 * Why No @OneToMany children List?
 * -------------------------------------------------------------------
 * We deliberately omit the bidirectional "children" collection.
 * Reasons:
 *   1. Performance: Loading a folder would load ALL children (and
 *      their children, etc.) into memory — potentially thousands of rows.
 *   2. Cascade safety: CascadeType.ALL on a tree is dangerous.
 *      Deleting a folder must be done carefully in FolderService
 *      (files must be soft-deleted first, then folders bottom-up).
 *   3. Clarity: FolderRepository.findByParent(folder) makes it
 *      obvious that a database query is happening. There is no
 *      hidden lazy-loading surprise.
 *
 * -------------------------------------------------------------------
 * Depth Field — The 10-Level Cap
 * -------------------------------------------------------------------
 * depth = 0 → root folder (no parent)
 * depth = 1 → first level of nesting
 * depth = 9 → deepest allowed folder (level 10)
 *
 * Enforcement in FolderService (Phase 5):
 *   if (parent.getDepth() >= 9) {
 *       throw new MaxFolderDepthException("Maximum nesting depth reached");
 *   }
 *   newFolder.setDepth(parent.getDepth() + 1);
 *
 * This check is O(1) — no tree traversal needed — because depth is
 * always stored, not calculated.
 *
 * -------------------------------------------------------------------
 * Lombok Notes
 * -------------------------------------------------------------------
 * @NoArgsConstructor — required by JPA (Hibernate needs to instantiate
 *                      entities via reflection with no arguments).
 * @Builder           — generates a fluent builder for test and service use.
 *                      Internally creates a package-private all-args constructor.
 * No @AllArgsConstructor needed — @Builder provides its own.
 * No @Data/@EqualsAndHashCode — avoids JPA pitfalls (see User.java Javadoc).
 */
@Entity
@Table(name = "folders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Folder extends BaseEntity {

    /**
     * The folder name — displayed in the UI (e.g., "Photos", "Documents").
     *
     * length = 255 → matches the maximum file-system folder name length
     *                on most operating systems (Linux: 255 bytes).
     * nullable = false → a folder without a name is invalid.
     */
    @Column(nullable = false, length = 255)
    private String name;

    /**
     * The user who owns this folder.
     *
     * @ManyToOne — many folders belong to one user.
     * fetch = LAZY — Hibernate does NOT load the User object automatically.
     *               It only loads it when you explicitly call folder.getUser().
     *               This avoids a JOIN on every folder query.
     * nullable = false — every folder must have an owner.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * The parent folder. NULL means this is a root-level folder.
     *
     * Self-referencing @ManyToOne — both the owning type AND the
     * referenced type are Folder. JPA handles this with a foreign key
     * column (parent_id) that points to the same table (folders).
     *
     * No nullable = false → this column IS nullable.
     *   - NULL parent_id  → folder is at root level
     *   - Non-null parent_id → folder is nested inside another folder
     *
     * fetch = LAZY → the parent Folder is not loaded unless requested.
     *               Walking up the tree to the root costs one query per level.
     *               For our max depth of 10, this is at most 10 queries —
     *               acceptable and far better than eager loading.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id") // nullable by default (no nullable = false)
    private Folder parent;

    /**
     * The nesting depth of this folder. 0-based.
     *
     * 0 = root level (parent is null)
     * 1 = one level deep
     * ...
     * 9 = maximum depth (represents the 10th level)
     *
     * Stored in the database so the 10-level cap check is O(1).
     *
     * @Builder.Default — when using Folder.builder()...build(),
     *                    depth starts at 0 for root folders.
     *                    FolderService sets depth = parent.depth + 1
     *                    for nested folders before saving.
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer depth = 0;
}
