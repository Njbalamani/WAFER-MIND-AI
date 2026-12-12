package com.wafermind.repo;

import com.wafermind.domain.ProcessRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessRunRepository extends JpaRepository<ProcessRun, UUID> {
    List<ProcessRun> findAllByOrderByStartedAtDesc();

    List<ProcessRun> findByLotIdOrderByStartedAtDesc(UUID lotId);

    List<ProcessRun> findByLotIdAndStageOrderByStartedAtDesc(UUID lotId, com.wafermind.domain.DomainEnums.WaferStage stage);

    Optional<ProcessRun> findByRunCode(String runCode);

    long countBySyntheticTrue();
}
