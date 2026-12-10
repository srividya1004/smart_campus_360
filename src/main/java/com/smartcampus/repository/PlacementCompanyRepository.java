package com.smartcampus.repository;

import com.smartcampus.entity.PlacementCompany;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlacementCompanyRepository extends JpaRepository<PlacementCompany, Long> {
    boolean existsByCompanyNameIgnoreCase(String companyName);
    boolean existsByCompanyNameIgnoreCaseAndIdNot(String companyName, Long id);
}
