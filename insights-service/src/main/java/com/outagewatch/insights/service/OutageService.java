package com.outagewatch.insights.service;

import com.outagewatch.insights.dto.OutageResponse;
import com.outagewatch.insights.entity.Outage;
import com.outagewatch.insights.entity.OutageStatus;
import com.outagewatch.insights.entity.ReportLog;
import com.outagewatch.insights.event.OutageConfirmedEvent;
import com.outagewatch.insights.event.ReportSubmittedEvent;
import com.outagewatch.insights.publisher.OutagePublisher;
import com.outagewatch.insights.repository.OutageRepository;
import com.outagewatch.insights.repository.ReportLogRepository;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class OutageService {

    private static final Logger log = LoggerFactory.getLogger(OutageService.class);

    private final OutageRepository outageRepository;
    private final ReportLogRepository reportLogRepository;
    private final OutagePublisher outagePublisher;

    private final int threshold;
    private final int windowMinutes;
    private final int autoResolveMinutes;

    public OutageService(
            OutageRepository outageRepository,
            ReportLogRepository reportLogRepository,
            OutagePublisher outagePublisher,
            @Value("${outage.threshold:5}") int threshold,
            @Value("${outage.window-minutes:15}") int windowMinutes,
            @Value("${outage.auto-resolve-minutes:30}") int autoResolveMinutes) {
        this.outageRepository = outageRepository;
        this.reportLogRepository = reportLogRepository;
        this.outagePublisher = outagePublisher;
        this.threshold = threshold;
        this.windowMinutes = windowMinutes;
        this.autoResolveMinutes = autoResolveMinutes;
    }

    public synchronized void processReport(ReportSubmittedEvent event) {
        Instant reportedAt = event.reportedAt() != null ? event.reportedAt() : Instant.now();
        Instant windowStart = reportedAt.minus(Duration.ofMinutes(windowMinutes));

        // Deduplication: ignore report from same user in the rolling window
        boolean isDuplicate = reportLogRepository.existsByReporterIdAndAreaAndTypeAndReportedAtAfter(
                event.reporterId(),
                event.area(),
                event.type(),
                windowStart
        );

        if (isDuplicate) {
            log.warn("Duplicate report ignored: reporterId={}, area={}, type={}",
                    event.reporterId(), event.area(), event.type());
            return;
        }

        // Save report log
        ReportLog logEntry = new ReportLog(
                event.reportId(),
                event.reporterId(),
                event.area(),
                event.type(),
                reportedAt,
                event.verified()
        );
        reportLogRepository.save(logEntry);

        // Only verified reports count toward threshold confirmation
        if (!event.verified()) {
            log.info("Unverified report recorded for area {} but excluded from outage threshold count.", event.area());
            return;
        }

        long distinctReporters = reportLogRepository.countDistinctVerifiedReporters(
                event.area(),
                event.type(),
                windowStart
        );

        log.info("Distinct verified reporters for area {} (type: {}) in past {} min: {}",
                event.area(), event.type(), windowMinutes, distinctReporters);

        Optional<Outage> existingActive = outageRepository.findByAreaAndTypeAndStatus(
                event.area(),
                event.type(),
                OutageStatus.ACTIVE
        );

        if (distinctReporters >= threshold) {
            if (existingActive.isEmpty()) {
                // Confirm new outage
                Outage outage = new Outage(
                        event.area(),
                        event.type(),
                        OutageStatus.ACTIVE,
                        reportedAt,
                        reportedAt,
                        (int) distinctReporters
                );
                Outage saved = outageRepository.save(outage);

                // Publish OutageConfirmed event
                OutageConfirmedEvent confirmedEvent = new OutageConfirmedEvent(
                        saved.getId(),
                        saved.getArea(),
                        saved.getType(),
                        saved.getStartedAt(),
                        saved.getReportCount()
                );
                outagePublisher.publishOutageConfirmed(confirmedEvent);

                // Mock notification
                log.info("[MOCK NOTIFICATION] Outage CONFIRMED for area: {}, type: {}, reports: {}, outageId: {}",
                        saved.getArea(), saved.getType(), saved.getReportCount(), saved.getId());
            } else {
                // Update existing active outage
                Outage outage = existingActive.get();
                outage.setLastReportAt(reportedAt);
                outage.setReportCount((int) distinctReporters);
                outageRepository.save(outage);
            }
        } else if (existingActive.isPresent()) {
            // Outage already active; refresh lastReportAt
            Outage outage = existingActive.get();
            outage.setLastReportAt(reportedAt);
            outageRepository.save(outage);
        }
    }

    public List<OutageResponse> getActiveOutages(String area) {
        List<Outage> outages = (area != null && !area.isBlank())
                ? outageRepository.findByAreaAndStatus(area, OutageStatus.ACTIVE)
                : outageRepository.findByStatus(OutageStatus.ACTIVE);
        return outages.stream().map(OutageResponse::new).toList();
    }

    public OutageResponse getOutageById(UUID id) {
        return outageRepository.findById(id)
                .map(OutageResponse::new)
                .orElseThrow(() -> new EntityNotFoundException("Outage not found: " + id));
    }

    public synchronized int autoResolveOutages() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(autoResolveMinutes));
        List<Outage> activeOutages = outageRepository.findByStatus(OutageStatus.ACTIVE);
        int resolvedCount = 0;

        for (Outage outage : activeOutages) {
            if (outage.getLastReportAt().isBefore(cutoff)) {
                outage.setStatus(OutageStatus.RESOLVED);
                outage.setResolvedAt(Instant.now());
                outageRepository.save(outage);
                resolvedCount++;
                log.info("[MOCK NOTIFICATION] Outage RESOLVED for area: {}, type: {} due to {} min inactivity.",
                        outage.getArea(), outage.getType(), autoResolveMinutes);
            }
        }
        return resolvedCount;
    }
}
