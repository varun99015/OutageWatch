package com.outagewatch.insights.repository;

import com.outagewatch.insights.entity.ReportLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface ReportLogRepository extends JpaRepository<ReportLog, UUID> {

    boolean existsByReporterIdAndAreaAndTypeAndReportedAtAfter(
            UUID reporterId,
            String area,
            String type,
            Instant windowStart
    );

    @Query("SELECT COUNT(DISTINCT r.reporterId) FROM ReportLog r " +
           "WHERE r.area = :area AND r.type = :type AND r.reportedAt >= :windowStart AND r.verified = true")
    long countDistinctVerifiedReporters(
            @Param("area") String area,
            @Param("type") String type,
            @Param("windowStart") Instant windowStart
    );
}
