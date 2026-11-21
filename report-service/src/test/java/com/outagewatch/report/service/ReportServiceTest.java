package com.outagewatch.report.service;

import com.outagewatch.report.client.SubscriberClient;
import com.outagewatch.report.dto.CreateReportRequest;
import com.outagewatch.report.dto.ReportResponse;
import com.outagewatch.report.dto.SubscriberResponse;
import com.outagewatch.report.entity.Report;
import com.outagewatch.report.entity.ReportType;
import com.outagewatch.report.event.ReportSubmittedEvent;
import com.outagewatch.report.publisher.ReportPublisher;
import com.outagewatch.report.repository.ReportRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private SubscriberClient subscriberClient;

    @Mock
    private ReportPublisher reportPublisher;

    @InjectMocks
    private ReportService reportService;

    @Test
    void createReport_WhenSubscriberServiceUp_SetsVerifiedTrueAndUsesSubscriberArea() {
        UUID reporterId = UUID.randomUUID();
        CreateReportRequest request = new CreateReportRequest(
                reporterId,
                ReportType.POWER,
                "RequestArea",
                Instant.now()
        );

        SubscriberResponse subscriber = new SubscriberResponse(reporterId, "user@example.com", "RegisteredArea");
        when(subscriberClient.getSubscriber(reporterId)).thenReturn(subscriber);

        Report savedReport = new Report(reporterId, ReportType.POWER, "RegisteredArea", request.timestamp(), true);
        savedReport.setId(UUID.randomUUID());
        when(reportRepository.save(any(Report.class))).thenReturn(savedReport);

        ReportResponse response = reportService.createReport(request);

        assertNotNull(response);
        assertTrue(response.verified());
        assertEquals("RegisteredArea", response.area());

        ArgumentCaptor<Report> reportCaptor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(reportCaptor.capture());
        assertTrue(reportCaptor.getValue().isVerified());
        assertEquals("RegisteredArea", reportCaptor.getValue().getArea());

        verify(reportPublisher).publishReportSubmitted(any(ReportSubmittedEvent.class));
    }

    @Test
    void createReport_WhenSubscriberServiceDown_FallbackSetsVerifiedFalseAndUsesRequestArea() {
        UUID reporterId = UUID.randomUUID();
        CreateReportRequest request = new CreateReportRequest(
                reporterId,
                ReportType.WATER,
                "RequestArea",
                Instant.now()
        );

        // Simulate fallback returning null or exception
        when(subscriberClient.getSubscriber(reporterId)).thenReturn(null);

        Report savedReport = new Report(reporterId, ReportType.WATER, "RequestArea", request.timestamp(), false);
        savedReport.setId(UUID.randomUUID());
        when(reportRepository.save(any(Report.class))).thenReturn(savedReport);

        ReportResponse response = reportService.createReport(request);

        assertNotNull(response);
        assertFalse(response.verified());
        assertEquals("RequestArea", response.area());

        ArgumentCaptor<Report> reportCaptor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(reportCaptor.capture());
        assertFalse(reportCaptor.getValue().isVerified());
        assertEquals("RequestArea", reportCaptor.getValue().getArea());

        verify(reportPublisher).publishReportSubmitted(any(ReportSubmittedEvent.class));
    }

    @Test
    void getAllReports_ReturnsList() {
        Report report = new Report(UUID.randomUUID(), ReportType.POWER, "Area1", Instant.now(), true);
        report.setId(UUID.randomUUID());

        when(reportRepository.findAll()).thenReturn(List.of(report));

        List<ReportResponse> reports = reportService.getAllReports(null);
        assertEquals(1, reports.size());
    }

    @Test
    void getReportById_Found() {
        UUID id = UUID.randomUUID();
        Report report = new Report(UUID.randomUUID(), ReportType.POWER, "Area1", Instant.now(), true);
        report.setId(id);

        when(reportRepository.findById(id)).thenReturn(Optional.of(report));

        ReportResponse res = reportService.getReportById(id);
        assertEquals(id, res.id());
    }
}
