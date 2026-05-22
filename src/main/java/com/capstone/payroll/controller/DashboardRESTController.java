package com.capstone.payroll.controller;

import com.capstone.payroll.model.Employee;
import com.capstone.payroll.model.Payroll;
import com.capstone.payroll.model.TeachingPay;
import com.capstone.payroll.repository.EmployeeRepository;
import com.capstone.payroll.repository.PayrollRepository;
import com.capstone.payroll.repository.TeachingPayRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardRESTController {

    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PayrollRepository payrollRepository;
    @Autowired private TeachingPayRepository teachingPayRepository;

    // ✅ NEW FIX: A strict "Bouncer" that checks the exact schema designation
    private boolean isFaculty(Employee e) {
        if (e == null) return false;
        
        // Trust the explicit database flags first
        if (e.getDesignation() != null) {
            if (e.getDesignation().getTeaching() == 1) return true;
            if (e.getDesignation().getEmployee() == 1) return false;
        }
        
        // Fallback string matching just in case
        String status = e.getEmployeeStatus() != null ? e.getEmployeeStatus().toLowerCase() : "";
        String desig = (e.getDesignation() != null && e.getDesignation().getDesignation() != null) 
                        ? e.getDesignation().getDesignation().toLowerCase() : "";
                        
        return status.contains("part") || status.contains("flexi") || status.contains("teaching") || desig.contains("faculty");
    }

    @GetMapping("/stats")
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        List<Employee> allEmployees = employeeRepository.findAll();
        long totalDatabaseEmployees = allEmployees.size(); 
        long totalTeachingTarget = 0;
        long totalRegularTarget = 0;

        // Tally targets using the strict Bouncer
        for (Employee e : allEmployees) {
            if (isFaculty(e)) {
                totalTeachingTarget++; 
            } else {
                totalRegularTarget++;  
            }
        }

        LocalDate latestStart = null;
        LocalDate latestEnd = null;

        List<Payroll> allPayrolls = payrollRepository.findAll();
        if (!allPayrolls.isEmpty()) {
            allPayrolls.sort((p1, p2) -> {
                LocalDate d1 = p1.getPayPeriodEnd();
                LocalDate d2 = p2.getPayPeriodEnd();
                if (d1 == null && d2 == null) return 0;
                if (d1 == null) return 1; 
                if (d2 == null) return -1;
                return d2.compareTo(d1);
            });
            if (allPayrolls.get(0).getPayPeriodEnd() != null) {
                latestStart = allPayrolls.get(0).getPayPeriodStart();
                latestEnd = allPayrolls.get(0).getPayPeriodEnd();
            }
        }

        List<TeachingPay> allTeaching = teachingPayRepository.findAll();
        if (!allTeaching.isEmpty()) {
            allTeaching.sort((t1, t2) -> {
                LocalDate d1 = t1.getPeriodEnd();
                LocalDate d2 = t2.getPeriodEnd();
                if (d1 == null && d2 == null) return 0;
                if (d1 == null) return 1; 
                if (d2 == null) return -1;
                return d2.compareTo(d1);
            });
            if (allTeaching.get(0).getPeriodEnd() != null) {
                LocalDate tEnd = allTeaching.get(0).getPeriodEnd();
                if (latestEnd == null || tEnd.isAfter(latestEnd)) {
                    latestStart = allTeaching.get(0).getPeriodStart();
                    latestEnd = tEnd;
                }
            }
        }

        if (latestStart == null || latestEnd == null) {
            LocalDate today = LocalDate.now();
            if (today.getDayOfMonth() <= 15) {
                latestStart = today.withDayOfMonth(1);
                latestEnd = today.withDayOfMonth(15);
            } else {
                latestStart = today.withDayOfMonth(16);
                latestEnd = today.withDayOfMonth(today.lengthOfMonth());
            }
        }

        String cutoffPeriod = latestStart.format(DateTimeFormatter.ofPattern("MMM dd")) + " - " +
                              latestEnd.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));

        final LocalDate finalStart = latestStart;
        final LocalDate finalEnd = latestEnd;

        long processedRegular = 0;
        BigDecimal totalRegularPay = BigDecimal.ZERO;
        
        for (Payroll p : allPayrolls) {
            if (p.getPayPeriodStart() != null && p.getPayPeriodEnd() != null) {
                if (p.getPayPeriodStart().isEqual(finalStart) && p.getPayPeriodEnd().isEqual(finalEnd)) {
                    
                    // ✅ FIXED: Only count this if the employee is NOT Faculty!
                    if (!isFaculty(p.getEmployee())) {
                        processedRegular++;
                        if (p.getNetPay() != null) totalRegularPay = totalRegularPay.add(p.getNetPay());
                    }
                }
            }
        }

        long processedTeaching = 0;
        BigDecimal totalTeachingPayAmount = BigDecimal.ZERO;
        
        for (TeachingPay tp : allTeaching) {
            if (tp.getPeriodStart() != null && tp.getPeriodEnd() != null) {
                if (tp.getPeriodStart().isEqual(finalStart) && tp.getPeriodEnd().isEqual(finalEnd)) {
                    
                    // ✅ FIXED: Only count this if the employee IS Faculty!
                    if (isFaculty(tp.getEmployee())) {
                        processedTeaching++;
                        if (tp.getTotalTeachingPay() != null) totalTeachingPayAmount = totalTeachingPayAmount.add(tp.getTotalTeachingPay());
                    }
                }
            }
        }

        stats.put("cutoffPeriod", cutoffPeriod);
        stats.put("totalEmployees", totalDatabaseEmployees); 
        stats.put("totalRegular", totalRegularTarget);       
        stats.put("processedRegular", processedRegular);
        stats.put("totalRegularPay", totalRegularPay);       
        
        stats.put("totalTeaching", totalTeachingTarget);     
        stats.put("processedTeaching", processedTeaching);
        stats.put("totalTeachingPay", totalTeachingPayAmount); 

        return stats;
    }
}