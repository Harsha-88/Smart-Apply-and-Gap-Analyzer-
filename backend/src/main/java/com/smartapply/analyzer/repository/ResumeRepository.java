package com.smartapply.analyzer.repository;

import com.smartapply.analyzer.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Data-access layer for the Resume entity.
 *
 * By extending JpaRepository<Resume, Long> we get free implementations of
 * common database operations: save(), findById(), findAll(), deleteById(), etc.
 * Spring Data JPA generates the actual implementation at runtime -- we don't
 * have to write any SQL or implementation code ourselves.
 */
@Repository
public interface ResumeRepository extends JpaRepository<Resume, Long> {
    // No custom methods needed yet. If we later want, e.g., "find resumes
    // uploaded after a date", we could just declare:
    //   List<Resume> findByUploadedAtAfter(LocalDateTime time);
    // and Spring Data JPA would generate the query automatically from the method name.
}
