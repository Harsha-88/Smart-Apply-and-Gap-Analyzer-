package com.smartapply.analyzer.repository;

import com.smartapply.analyzer.entity.JobAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data-access layer for the JobAnalysis entity (match results + cover letters).
 */
@Repository
public interface JobAnalysisRepository extends JpaRepository<JobAnalysis, Long> {

    /**
     * Fetch every analysis ever run for a given resume, e.g. to show a
     * history of "jobs this resume was checked against".
     * Spring Data JPA auto-generates this query just from the method name.
     */
    List<JobAnalysis> findByResumeId(Long resumeId);
}
