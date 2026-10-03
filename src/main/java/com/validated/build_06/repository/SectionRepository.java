package com.validated.build_06.repository;

import com.validated.build_06.model.Section;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SectionRepository extends JpaRepository<Section, Long> {
    boolean existsByCrn(String crn);
}