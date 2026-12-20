package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data access to the AuditLog table. Writes go through the matching DAO so they are tracked and audited. */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByIdDesc();
}
