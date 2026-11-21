package com.outagewatch.insights.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outages")
public class Outage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String area;

    @Column(nullable = false)
    private String type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutageStatus status;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant resolvedAt;

    @Column(nullable = false)
    private Instant lastReportAt;

    @Column(nullable = false)
    private int reportCount;

    public Outage() {}

    public Outage(String area, String type, OutageStatus status, Instant startedAt, Instant lastReportAt, int reportCount) {
        this.area = area;
        this.type = type;
        this.status = status;
        this.startedAt = startedAt;
        this.lastReportAt = lastReportAt;
        this.reportCount = reportCount;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public OutageStatus getStatus() {
        return status;
    }

    public void setStatus(OutageStatus status) {
        this.status = status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public Instant getLastReportAt() {
        return lastReportAt;
    }

    public void setLastReportAt(Instant lastReportAt) {
        this.lastReportAt = lastReportAt;
    }

    public int getReportCount() {
        return reportCount;
    }

    public void setReportCount(int reportCount) {
        this.reportCount = reportCount;
    }
}
