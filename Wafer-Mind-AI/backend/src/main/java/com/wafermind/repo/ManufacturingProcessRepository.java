package com.wafermind.repo;

import com.wafermind.domain.ManufacturingProcess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ManufacturingProcessRepository extends JpaRepository<ManufacturingProcess, UUID> {
    List<ManufacturingProcess> findAllByOrderByCodeAsc();

    Optional<ManufacturingProcess> findByCode(String code);
}
