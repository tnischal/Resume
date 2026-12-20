package dev.nischal.portfolio.project1.service.ops;

import dev.nischal.portfolio.project1.dto.response.Dashboard;
import dev.nischal.portfolio.project1.dto.response.PlaygroundMeta;
import dev.nischal.portfolio.project1.entity.AuditLog;
import dev.nischal.portfolio.project1.entity.Notification;

import java.util.List;

/** Read-only views for the Manager / Engineering and Fraud panels, plus static playground facts. */
public interface OpsQueryService {

    List<Notification> notifications();

    List<AuditLog> audit();

    Dashboard dashboard();

    PlaygroundMeta meta();
}
