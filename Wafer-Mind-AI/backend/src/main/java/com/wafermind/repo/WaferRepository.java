package com.wafermind.repo;

import com.wafermind.domain.Wafer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WaferRepository extends JpaRepository<Wafer, UUID> {
    List<Wafer> findByLotIdOrderBySlotNumberAsc(UUID lotId);

    Page<Wafer> findByLotId(UUID lotId, Pageable pageable);

    Optional<Wafer> findByWaferCode(String waferCode);

    long countByLotId(UUID lotId);

    long countBySyntheticTrue();
}
