package com.wafermind.repo;

import com.wafermind.domain.ProcessParameter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcessParameterRepository extends JpaRepository<ProcessParameter, UUID> {
    List<ProcessParameter> findByProcessRunIdOrderByRecordedAtAsc(UUID processRunId);

    List<ProcessParameter> findByProcessRun_Lot_Id(UUID lotId);

    long countByWithinSpecFalse();

    long countByProcessRun_Lot_IdAndWithinSpecFalse(UUID lotId);
}
