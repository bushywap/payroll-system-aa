package com.capstone.payroll.repository;

import com.capstone.payroll.model.SubstituteRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SubstituteRecordRepository extends JpaRepository<SubstituteRecord, Long> {

    // ✅ Used by PayrollService (Fetches all substitutions in a date range)
    List<SubstituteRecord> findByDateSubstitutedBetween(LocalDate startDate, LocalDate endDate);

    // ✅ Used by TeachingPayService (Fetches when this employee covered for someone else)
    List<SubstituteRecord> findBySubstituteFacultyIdAndDateSubstitutedBetween(Long substituteId, LocalDate start, LocalDate end);
    
    // ✅ Used by TeachingPayService (Fetches when this employee was absent and covered by someone else)
    List<SubstituteRecord> findByOriginalFacultyIdAndDateSubstitutedBetween(Long originalId, LocalDate start, LocalDate end);
    
}