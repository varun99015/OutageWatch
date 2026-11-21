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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutageThresholdLogicTest {

    @Mock
    private OutageRepository outageRepository;

    @Mock
    private ReportLogRepository reportLogRepository;

    @Mock
    private OutagePublisher outagePublisher;

    private OutageService outageService;

    private final int threshold = 5;
    private final int windowMinutes = 15;
    private final int autoResolveMinutes = 30;

    @BeforeEach
    void setUp() {
        outageService = new OutageService(
                outageRepository,
                reportLogRepository,
                outagePublisher,
                threshold,
                windowMinutes,
                autoResolveMinutes
        );
    }

    @Test
    void fourReports_ShouldNotConfirmOutage() {
        String area = "Koramangala";
        String type = "POWER";
        Instant now = Instant.now();

        when(reportLogRepository.existsByReporterIdAndAreaAndTypeAndReportedAtAfter(any(), eq(area), eq(type), any()))
                .thenReturn(false);
        when(reportLogRepository.countDistinctVerifiedReporters(eq(area), eq(type), any()))
                .thenReturn(4L);
        when(outageRepository.findByAreaAndTypeAndStatus(area, type, OutageStatus.ACTIVE))
                .thenReturn(Optional.empty());

        ReportSubmittedEvent event = new ReportSubmittedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                type,
                area,
                now,
                true
        );

        outageService.processReport(event);

        verify(reportLogRepository).save(any(ReportLog.class));
        verify(outageRepository, never()).save(any(Outage.class));
        verify(outagePublisher, never()).publishOutageConfirmed(any(OutageConfirmedEvent.class));
    }

    @Test
    void fiveReports_ShouldConfirmOutageAndPublishEvent() {
        String area = "Koramangala";
        String type = "POWER";
        Instant now = Instant.now();

        when(reportLogRepository.existsByReporterIdAndAreaAndTypeAndReportedAtAfter(any(), eq(area), eq(type), any()))
                .thenReturn(false);
        when(reportLogRepository.countDistinctVerifiedReporters(eq(area), eq(type), any()))
                .thenReturn(5L);
        when(outageRepository.findByAreaAndTypeAndStatus(area, type, OutageStatus.ACTIVE))
                .thenReturn(Optional.empty());

        Outage createdOutage = new Outage(area, type, OutageStatus.ACTIVE, now, now, 5);
        createdOutage.setId(UUID.randomUUID());
        when(outageRepository.save(any(Outage.class))).thenReturn(createdOutage);

        ReportSubmittedEvent event = new ReportSubmittedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                type,
                area,
                now,
                true
        );

        outageService.processReport(event);

        ArgumentCaptor<Outage> captor = ArgumentCaptor.forClass(Outage.class);
        verify(outageRepository).save(captor.capture());
        assertEquals(OutageStatus.ACTIVE, captor.getValue().getStatus());
        assertEquals(area, captor.getValue().getArea());
        assertEquals(5, captor.getValue().getReportCount());

        verify(outagePublisher).publishOutageConfirmed(any(OutageConfirmedEvent.class));
    }

    @Test
    void duplicateUserInSameWindow_ShouldBeIgnored() {
        String area = "Indiranagar";
        String type = "WATER";
        UUID reporterId = UUID.randomUUID();

        // Mark as existing duplicate
        when(reportLogRepository.existsByReporterIdAndAreaAndTypeAndReportedAtAfter(eq(reporterId), eq(area), eq(type), any()))
                .thenReturn(true);

        ReportSubmittedEvent event = new ReportSubmittedEvent(
                UUID.randomUUID(),
                reporterId,
                type,
                area,
                Instant.now(),
                true
        );

        outageService.processReport(event);

        verify(reportLogRepository, never()).save(any(ReportLog.class));
        verify(outageRepository, never()).save(any(Outage.class));
        verify(outagePublisher, never()).publishOutageConfirmed(any(OutageConfirmedEvent.class));
    }

    @Test
    void unverifiedReport_RecordedButDoesNotCountTowardsThreshold() {
        String area = "Whitefield";
        String type = "INTERNET";
        UUID reporterId = UUID.randomUUID();

        when(reportLogRepository.existsByReporterIdAndAreaAndTypeAndReportedAtAfter(eq(reporterId), eq(area), eq(type), any()))
                .thenReturn(false);

        ReportSubmittedEvent event = new ReportSubmittedEvent(
                UUID.randomUUID(),
                reporterId,
                type,
                area,
                Instant.now(),
                false // unverified
        );

        outageService.processReport(event);

        verify(reportLogRepository).save(any(ReportLog.class));
        verify(reportLogRepository, never()).countDistinctVerifiedReporters(any(), any(), any());
        verify(outageRepository, never()).save(any(Outage.class));
    }

    @Test
    void autoResolve_ResolvesOutagesOlderThanThirtyMinutes() {
        Instant thirtyOneMinutesAgo = Instant.now().minus(Duration.ofMinutes(31));
        Outage oldOutage = new Outage("Area1", "POWER", OutageStatus.ACTIVE, thirtyOneMinutesAgo, thirtyOneMinutesAgo, 5);
        oldOutage.setId(UUID.randomUUID());

        Instant fiveMinutesAgo = Instant.now().minus(Duration.ofMinutes(5));
        Outage recentOutage = new Outage("Area2", "POWER", OutageStatus.ACTIVE, fiveMinutesAgo, fiveMinutesAgo, 6);
        recentOutage.setId(UUID.randomUUID());

        when(outageRepository.findByStatus(OutageStatus.ACTIVE)).thenReturn(List.of(oldOutage, recentOutage));

        int resolved = outageService.autoResolveOutages();

        assertEquals(1, resolved);
        assertEquals(OutageStatus.RESOLVED, oldOutage.getStatus());
        assertNotNull(oldOutage.getResolvedAt());
        assertEquals(OutageStatus.ACTIVE, recentOutage.getStatus());
        verify(outageRepository, times(1)).save(oldOutage);
    }
}
