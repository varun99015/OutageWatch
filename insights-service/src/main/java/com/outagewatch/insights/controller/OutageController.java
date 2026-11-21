package com.outagewatch.insights.controller;

import com.outagewatch.insights.dto.OutageResponse;
import com.outagewatch.insights.service.OutageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/outages")
public class OutageController {

    private final OutageService outageService;

    public OutageController(OutageService outageService) {
        this.outageService = outageService;
    }

    @GetMapping("/active")
    public ResponseEntity<List<OutageResponse>> getActiveOutages(
            @RequestParam(value = "area", required = false) String area) {
        return ResponseEntity.ok(outageService.getActiveOutages(area));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OutageResponse> getOutageById(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(outageService.getOutageById(id));
    }
}
