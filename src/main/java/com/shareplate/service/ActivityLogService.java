package com.shareplate.service;

import com.shareplate.entity.ActivityLog;
import com.shareplate.entity.User;
import com.shareplate.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void record(User actor, String action, String detail) {
        ActivityLog log = new ActivityLog();
        log.setActor(actor);
        log.setActorName(actor != null ? actor.getFullName() : "System");
        log.setActorRole(actor != null ? actor.getRole().name() : "SYSTEM");
        log.setAction(action);
        log.setDetail(detail);
        activityLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> getRecentLogs() {
        return activityLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
