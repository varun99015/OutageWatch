package com.outagewatch.insights.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_logs")
public class ReportLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID reportId;

    @Column(nullable = false)
    private UUID reporterId;

    @Column(nullable = false)
    private String area;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private Instant reportedAt;

    @Column(nullable = false)
    private boolean verified;

    public ReportLog() {}

    public ReportLog(UUID reportId, UUID reporterId, String area, String type, Instant reportedAt, boolean verified) {
        this.reportId = reportId;
        this.reporterId = reporterId;
        this.area = area;
        this.type = type;
        this.reportedAt = reportedAt;
        this.verified = verified;
    }

    public UUID getId() {
        return id;
    }

    public UUID getReportId() {
        return reportId;
    }

    public UUID getReporterId() {
        return reporterId;
    }

    public String getArea() {
        return area;
    }

    public String getType() {
        return type;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public boolean isVerified() {
        return verified;
    }
}
