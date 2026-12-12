package com.wafermind.repo;

import com.wafermind.domain.DefectImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DefectImageRepository extends JpaRepository<DefectImage, UUID> {
    List<DefectImage> findByInspectionId(UUID inspectionId);

    Optional<DefectImage> findByStorageKey(String storageKey);
}
