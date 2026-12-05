package com.example.georesq.alert;

import java.util.List;

/**
 * Query abstraction for retrieving currently active public disaster alerts.
 */
public interface ActiveAlertQuery {
    List<AlertResponse> findActiveAlerts();
}
