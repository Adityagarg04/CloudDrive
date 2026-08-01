package com.clouddrive.repository;

import com.clouddrive.entity.ActionType;
import com.clouddrive.entity.ActivityLog;
import com.clouddrive.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * ActivityLogRepository — Data access for the ActivityLog entity.
 *
 * This repository is INSERT-heavy and SELECT-only for existing rows.
 * No update or delete operations are ever performed on activity logs.
 *
 * All results are ordered by createdAt DESC (newest first) because
 * users always want to see the most recent activity at the top.
 */
@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    /**
     * Get all activity log entries for a user, newest first.
     *
     * WHY NEEDED:
     *   The "Recent Activity" or "Activity History" panel in the UI
     *   shows everything the user has done: uploads, downloads, logins,
     *   deletes, shares, etc. Ordered newest-first (DESC) so the most
     *   recent action appears at the top of the list.
     *
     * GENERATED SQL:
     *   SELECT * FROM activity_logs
     *   WHERE user_id = ?
     *   ORDER BY created_at DESC
     */
    List<ActivityLog> findByUserOrderByCreatedAtDesc(User user);

    /**
     * Get activity log entries for a user filtered by action type, newest first.
     *
     * WHY NEEDED:
     *   The UI may allow filtering the activity feed by action type:
     *   "Show only my uploads" or "Show only logins".
     *   This query powers that filter without loading all logs and
     *   filtering in Java (which would waste memory and DB bandwidth).
     *
     * Example usage:
     *   activityLogRepository.findByUserAndActionOrderByCreatedAtDesc(
     *       user, ActionType.LOGIN
     *   )
     *   → Returns all LOGIN events for this user, newest first.
     *
     * GENERATED SQL:
     *   SELECT * FROM activity_logs
     *   WHERE user_id = ? AND action = ?
     *   ORDER BY created_at DESC
     */
    List<ActivityLog> findByUserAndActionOrderByCreatedAtDesc(User user, ActionType action);
}
