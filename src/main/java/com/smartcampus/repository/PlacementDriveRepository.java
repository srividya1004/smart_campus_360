package com.smartcampus.repository;

import com.smartcampus.entity.PlacementDrive;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementDriveRepository extends JpaRepository<PlacementDrive, Long> {

    @EntityGraph(attributePaths = {"company"})
    List<PlacementDrive> findAllByOrderByApplicationDeadlineAscIdAsc();

    @EntityGraph(attributePaths = {"company"})
    Optional<PlacementDrive> findWithCompanyById(Long id);

    boolean existsByCompanyId(Long companyId);
}
