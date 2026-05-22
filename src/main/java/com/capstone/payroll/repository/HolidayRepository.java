package com.capstone.payroll.repository;

import com.capstone.payroll.model.Holidays;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface HolidayRepository extends JpaRepository<Holidays, Long> {
    // ✅ NEW FIX: Only fetch holidays within the payroll cutoff
    List<Holidays> findByDateBetween(LocalDate startDate, LocalDate endDate);
}