package com.wafermind.repo;

import com.wafermind.domain.WaferLot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WaferLotRepository extends JpaRepository<WaferLot, UUID> {
    Optional<WaferLot> findByLotCode(String lotCode);

    boolean existsByLotCode(String lotCode);

    List<WaferLot> findAllByOrderByCreatedAtDesc();

    long countBySyntheticTrue();
}
