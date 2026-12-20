package com.nqtmaster.module.admin;

import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void record(String actorEmail, String action, String targetEntity, String targetId, String details) {
        User actor = actorEmail != null ? userRepository.findByEmailIgnoreCase(actorEmail).orElse(null) : null;
        AuditLog log = new AuditLog();
        log.setActorUser(actor);
        log.setActorEmail(actorEmail != null ? actorEmail : "system");
        log.setAction(action);
        log.setTargetEntity(targetEntity);
        log.setTargetId(targetId);
        log.setDetails(details != null && details.length() > 490 ? details.substring(0, 490) : details);
        auditLogRepository.save(log);
    }
}
