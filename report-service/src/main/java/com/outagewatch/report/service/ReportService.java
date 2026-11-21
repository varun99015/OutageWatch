package com.outagewatch.report.service;

import com.outagewatch.report.client.SubscriberClient;
import com.outagewatch.report.dto.CreateReportRequest;
import com.outagewatch.report.dto.ReportResponse;
import com.outagewatch.report.dto.SubscriberResponse;
import com.outagewatch.report.entity.Report;
import com.outagewatch.report.event.ReportSubmittedEvent;
import com.outagewatch.report.publisher.ReportPublisher;
import com.outagewatch.report.repository.ReportRepository;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final ReportRepository reportRepository;
    private final SubscriberClient subscriberClient;
    private final ReportPublisher reportPublisher;

    public ReportService(ReportRepository reportRepository, SubscriberClient subscriberClient, ReportPublisher reportPublisher) {
        this.reportRepository = reportRepository;
        this.subscriberClient = subscriberClient;
        this.reportPublisher = reportPublisher;
    }

    public ReportResponse createReport(CreateReportRequest request) {
        boolean verified = false;
        String resolvedArea = request.area();

        try {
            SubscriberResponse subscriber = subscriberClient.getSubscriber(request.reporterId());
            if (subscriber != null) {
                verified = true;
                if (subscriber.area() != null && !subscriber.area().isBlank()) {
                    resolvedArea = subscriber.area();
                }
            } else {
                log.warn("Subscriber could not be verified (null response). Using request area with verified=false.");
            }
        } catch (Exception e) {
            log.warn("Error calling subscriber-service: {}. Falling back to request area with verified=false.", e.getMessage());
            verified = false;
        }

        Instant reportedAt = request.timestamp() != null ? request.timestamp() : Instant.now();

        Report report = new Report(
                request.reporterId(),
                request.type(),
                resolvedArea,
                reportedAt,
                verified
        );

        Report saved = reportRepository.save(report);

        // Publish event to RabbitMQ
        ReportSubmittedEvent event = new ReportSubmittedEvent(
                saved.getId(),
                saved.getReporterId(),
                saved.getType().name(),
                saved.getArea(),
                saved.getReportedAt(),
                saved.isVerified()
        );
        reportPublisher.publishReportSubmitted(event);

        return new ReportResponse(saved);
    }

    public List<ReportResponse> getAllReports(String area) {
        List<Report> reports = (area != null && !area.isBlank())
                ? reportRepository.findByArea(area)
                : reportRepository.findAll();
        return reports.stream().map(ReportResponse::new).toList();
    }

    public ReportResponse getReportById(UUID id) {
        return reportRepository.findById(id)
                .map(ReportResponse::new)
                .orElseThrow(() -> new EntityNotFoundException("Report not found: " + id));
    }
}
