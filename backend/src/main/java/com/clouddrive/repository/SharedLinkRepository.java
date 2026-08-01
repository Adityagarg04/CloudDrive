package com.clouddrive.repository;

import com.clouddrive.entity.File;
import com.clouddrive.entity.SharedLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * SharedLinkRepository — Data access for the SharedLink entity.
 *
 * The most performance-critical query here is findByToken — it is
 * called on EVERY public file download attempt. The "token" column
 * has a UNIQUE index (defined in SharedLink entity), so this lookup
 * is an O(log n) B-tree index scan — very fast even at large scale.
 */
@Repository
public interface SharedLinkRepository extends JpaRepository<SharedLink, Long> {

    /**
     * Find a SharedLink by its public token.
     *
     * WHY NEEDED:
     *   This is the entry point for every public file download.
     *   When a recipient opens https://yourdomain.com/share/{token},
     *   the controller calls findByToken(token) to:
     *     1. Confirm the token exists (404 if not)
     *     2. Retrieve the associated File and expiresAt
     *     3. Check if the link is expired (410 Gone if expired)
     *     4. Generate a pre-signed S3 URL for the download
     *
     * GENERATED SQL:
     *   SELECT * FROM shared_links WHERE token = ? LIMIT 1
     *
     * The UNIQUE index on "token" makes this a single index lookup.
     *
     * Returns Optional<SharedLink>:
     *   - Optional.empty()  → invalid token → return 404 Not Found
     *   - Optional.of(link) → valid token   → proceed with expiry check
     */
    Optional<SharedLink> findByToken(String token);

    /**
     * Find all share links for a specific file.
     *
     * WHY NEEDED:
     *   When displaying a file's details in the UI, we may want to
     *   show all active share links for that file so the user can
     *   review or revoke them.
     *
     *   Also used by FileService when a file is permanently deleted:
     *   all its share links must also be deleted so dead tokens are
     *   not left in the database.
     *
     * GENERATED SQL:
     *   SELECT * FROM shared_links WHERE file_id = ?
     */
    List<SharedLink> findByFile(File file);
}
