package com.example.georesq.alert;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
class DatabaseActiveAlertQuery implements ActiveAlertQuery {
    private final DisasterAlertRepository alerts;

    DatabaseActiveAlertQuery(DisasterAlertRepository alerts) {
        this.alerts = alerts;
    }

    @Override
    public List<AlertResponse> findActiveAlerts() {
        return alerts.findByStatusOrderByPublishedAtDescIdDesc(AlertStatus.ACTIVE)
                .stream()
                .map(AlertResponse::from)
                .toList();
    }
}
