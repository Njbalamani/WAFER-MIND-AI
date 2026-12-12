package com.wafermind.repo;

import com.wafermind.domain.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EquipmentRepository extends JpaRepository<Equipment, UUID> {
    List<Equipment> findAllByOrderByEquipmentCodeAsc();

    Optional<Equipment> findByEquipmentCode(String code);

    long countBySyntheticTrue();
}
