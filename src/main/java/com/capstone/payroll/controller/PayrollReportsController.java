package com.capstone.payroll.controller;

import com.capstone.payroll.model.Employee;
import com.capstone.payroll.model.Payroll;
import com.capstone.payroll.model.TeachingPay;
import com.capstone.payroll.repository.EmployeeRepository;
import com.capstone.payroll.repository.PayrollRepository;
import com.capstone.payroll.repository.TeachingPayRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class PayrollReportsController {

    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PayrollRepository payrollRepository;
    @Autowired private TeachingPayRepository teachingPayRepository;

    @GetMapping({"/PayrollReports", "/payroll/reports"})
    public String showPayrollReports(
            @RequestParam(value = "cutoffStart", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffStart,
            @RequestParam(value = "cutoffEnd", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffEnd,
            Model model) {

        List<Employee> employees = employeeRepository.findAll();
        List<Payroll> payrolls = filterPayrollsByCutoff(payrollRepository.findAll(), cutoffStart, cutoffEnd);
        List<TeachingPay> teachingPays = filterTeachingPaysByCutoff(teachingPayRepository.findAll(), cutoffStart, cutoffEnd);

        model.addAttribute("employees", employees);
        model.addAttribute("payrolls", payrolls);
        model.addAttribute("teachingPays", teachingPays);
        model.addAttribute("reportTotals", buildReportTotals(payrolls));
        model.addAttribute("deptOtherIncomeTotals", buildDepartmentOtherIncomeTotals(payrolls));
        model.addAttribute("cutoffStart", cutoffStart);
        model.addAttribute("cutoffEnd", cutoffEnd);
        model.addAttribute("cutoffApplied", cutoffStart != null || cutoffEnd != null);
        return "payroll_reports";
    }

    private List<Payroll> filterPayrollsByCutoff(List<Payroll> payrolls, LocalDate cutoffStart, LocalDate cutoffEnd) {
        if (cutoffStart == null && cutoffEnd == null) return payrolls;
        return payrolls.stream()
                .filter(p -> isWithinCutoff(p.getPayPeriodStart(), p.getPayPeriodEnd(), cutoffStart, cutoffEnd))
                .collect(Collectors.toList());
    }

    private List<TeachingPay> filterTeachingPaysByCutoff(List<TeachingPay> teachingPays, LocalDate cutoffStart, LocalDate cutoffEnd) {
        if (cutoffStart == null && cutoffEnd == null) return teachingPays;
        return teachingPays.stream()
                .filter(t -> isWithinCutoff(t.getPeriodStart(), t.getPeriodEnd(), cutoffStart, cutoffEnd))
                .collect(Collectors.toList());
    }

    private boolean isWithinCutoff(LocalDate periodStart, LocalDate periodEnd, LocalDate cutoffStart, LocalDate cutoffEnd) {
        if (periodStart == null && periodEnd == null) return false;
        LocalDate start = periodStart != null ? periodStart : periodEnd;
        LocalDate end = periodEnd != null ? periodEnd : periodStart;
        if (cutoffStart != null && end.isBefore(cutoffStart)) return false;
        if (cutoffEnd != null && start.isAfter(cutoffEnd)) return false;
        return true;
    }

    private Map<String, BigDecimal> buildReportTotals(List<Payroll> payrolls) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        totals.put("basicSalary", BigDecimal.ZERO);
        totals.put("teachingPay", BigDecimal.ZERO);
        totals.put("overtimePay", BigDecimal.ZERO);
        totals.put("taxableIncome", BigDecimal.ZERO);
        totals.put("nonTaxableIncome", BigDecimal.ZERO);
        totals.put("grossIncome", BigDecimal.ZERO);
        totals.put("netPay", BigDecimal.ZERO);
        totals.put("sssDeduction", BigDecimal.ZERO);
        totals.put("philhealthDeduction", BigDecimal.ZERO);
        totals.put("pagibigDeduction", BigDecimal.ZERO);
        totals.put("sssEmployerShare", BigDecimal.ZERO);
        totals.put("philhealthEmployerShare", BigDecimal.ZERO);
        totals.put("pagibigEmployerShare", BigDecimal.ZERO);
        totals.put("hdmfLoan", BigDecimal.ZERO);
        totals.put("earningAdjustments", BigDecimal.ZERO);
        totals.put("deductionAdjustments", BigDecimal.ZERO);
        totals.put("taxableOtherIncome", BigDecimal.ZERO);
        totals.put("nonTaxableOtherIncome", BigDecimal.ZERO);

        for (Payroll p : payrolls) {
            BigDecimal teachingPay = p.getTeachingPayRecord() != null ? safe(p.getTeachingPayRecord().getTotalTeachingPay()) : BigDecimal.ZERO;
            BigDecimal taxableOther = safe(p.getHonorarium()).add(safe(p.getLongevity())).add(safe(p.getIncentive())).add(safe(p.getRelocationPay())).add(safe(p.getOtherIncome()));
            BigDecimal nonTaxableOther = safe(p.getDeMinimis()).add(safe(p.getNonTaxableDeMinimis())).add(safe(p.getCashGift())).add(safe(p.getAllowance())).add(safe(p.getEcola()));

            add(totals, "basicSalary", p.getBasicSalary());
            add(totals, "teachingPay", teachingPay);
            add(totals, "overtimePay", p.getOvertimePay());
            add(totals, "taxableIncome", p.getTaxableIncome());
            add(totals, "nonTaxableIncome", nonTaxableOther);
            add(totals, "grossIncome", p.getGrossIncome());
            add(totals, "netPay", p.getNetPay());
            add(totals, "sssDeduction", p.getSssDeduction());
            add(totals, "philhealthDeduction", p.getPhilhealthDeduction());
            add(totals, "pagibigDeduction", p.getPagibigDeduction());
            add(totals, "sssEmployerShare", p.getSssEmployerShare());
            add(totals, "philhealthEmployerShare", p.getPhilhealthEmployerShare());
            add(totals, "pagibigEmployerShare", p.getPagibigEmployerShare());
            add(totals, "hdmfLoan", p.getHdmfLoan());
            add(totals, "earningAdjustments", p.getManualAddition());
            add(totals, "earningAdjustments", p.getAdjustment());
            add(totals, "deductionAdjustments", p.getManualDeduction());
            add(totals, "taxableOtherIncome", taxableOther);
            add(totals, "nonTaxableOtherIncome", nonTaxableOther);
        }
        return totals;
    }

    private Map<String, BigDecimal> buildDepartmentOtherIncomeTotals(List<Payroll> payrolls) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (Payroll p : payrolls) {
            String department = "Unassigned Department";
            if (p.getEmployee() != null && p.getEmployee().getDepartment() != null) {
                department = p.getEmployee().getDepartment().getDepartmentName();
            }
            BigDecimal total = safe(p.getHonorarium()).add(safe(p.getLongevity())).add(safe(p.getDeMinimis()))
                    .add(safe(p.getCashGift())).add(safe(p.getIncentive())).add(safe(p.getAllowance()))
                    .add(safe(p.getRelocationPay())).add(safe(p.getEcola())).add(safe(p.getOtherIncome()));
            totals.put(department, totals.getOrDefault(department, BigDecimal.ZERO).add(total));
        }
        return totals;
    }

    private void add(Map<String, BigDecimal> totals, String key, BigDecimal value) {
        totals.put(key, totals.getOrDefault(key, BigDecimal.ZERO).add(safe(value)));
    }

    private BigDecimal safe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
