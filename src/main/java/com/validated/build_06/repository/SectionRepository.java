package com.validated.build_06.repository;

import com.validated.build_06.model.Section;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {
    boolean existsByCrn(String crn);

    Optional<Section> findByCrn(String crn);

    // Acquire the database row lock before checking or changing enrollment capacity.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Section s where s.crn = :crn")
    Optional<Section> findByCrnForUpdate(@Param("crn") String crn);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Section s where s.id = :id")
    Optional<Section> findByIdForUpdate(@Param("id") Long id);
}
