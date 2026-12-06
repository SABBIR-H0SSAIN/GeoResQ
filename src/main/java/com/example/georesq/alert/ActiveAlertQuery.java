package com.example.georesq.alert;

import java.util.List;


public interface ActiveAlertQuery {
    List<AlertResponse> findActiveAlerts();
}
