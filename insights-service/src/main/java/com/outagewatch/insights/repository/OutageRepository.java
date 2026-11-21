package com.outagewatch.insights.repository;

import com.outagewatch.insights.entity.Outage;
import com.outagewatch.insights.entity.OutageStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutageRepository extends JpaRepository<Outage, UUID> {

    List<Outage> findByStatus(OutageStatus status);

    List<Outage> findByAreaAndStatus(String area, OutageStatus status);

    Optional<Outage> findByAreaAndTypeAndStatus(String area, String type, OutageStatus status);
}
