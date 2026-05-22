package com.capstone.payroll.controller;

import com.capstone.payroll.model.Employee;
import com.capstone.payroll.model.Loan;
import com.capstone.payroll.repository.EmployeeRepository;
import com.capstone.payroll.repository.LoanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Controller
public class LoanController {

    @Autowired private LoanRepository loanRepository;
    @Autowired private EmployeeRepository employeeRepository;

    @GetMapping("/loans")
    public String viewLoans(Model model) {
        model.addAttribute("loans", loanRepository.findAll());
        model.addAttribute("employees", employeeRepository.findAll());
        return "loans";
    }

    @PostMapping("/loans/save")
    public String saveLoan(@RequestParam Long employeeId,
                           @RequestParam String loanType,
                           @RequestParam BigDecimal totalAmount,
                           @RequestParam String startDate, 
                           @RequestParam BigDecimal deductionPerCutoff, 
                           @RequestParam String paymentFrequency) { 
        
        Employee emp = employeeRepository.findById(employeeId).orElse(null);
        if (emp != null) {
            Loan loan = new Loan();
            loan.setEmployee(emp);
            loan.setLoanType(loanType);
            loan.setTotalAmount(totalAmount);
            loan.setRemainingBalance(totalAmount);
            loan.setDateGranted(LocalDate.now());
            loan.setStatus("ACTIVE");
            
            // 1. Parse Start Date
            LocalDate sDate = LocalDate.parse(startDate);
            loan.setStartDate(sDate);

            // 2. Set the new explicitly provided fields from the form
            loan.setDeductionPerCutoff(deductionPerCutoff);
            loan.setPaymentFrequency(paymentFrequency);

            // 3. Auto-calculate an estimated End Date for database completion
            if (deductionPerCutoff != null && deductionPerCutoff.compareTo(BigDecimal.ZERO) > 0) {
                int totalCutoffs = (int) Math.ceil(totalAmount.doubleValue() / deductionPerCutoff.doubleValue());
                int estimatedMonths = totalCutoffs;
                
                if ("Every Cutoff".equals(paymentFrequency)) {
                    estimatedMonths = (int) Math.ceil(totalCutoffs / 2.0);
                }
                
                loan.setEndDate(sDate.plusMonths(estimatedMonths));
            } else {
                loan.setEndDate(sDate.plusMonths(1)); // Fallback
            }
            
            loanRepository.save(loan);
        }
        return "redirect:/loans";
    }
}