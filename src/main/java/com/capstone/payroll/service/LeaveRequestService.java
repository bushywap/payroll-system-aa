package com.capstone.payroll.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.capstone.payroll.model.LeaveRequest;
import com.capstone.payroll.repository.LeaveRequestRepository;

@Service
public class LeaveRequestService {

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    // =========================================================================
    // READ-ONLY METHODS (Payroll simply reads what HR has already approved)
    // =========================================================================

    public List<LeaveRequest> findAllLeaves() { 
        return leaveRequestRepository.findAll(); 
    }

    public Optional<LeaveRequest> findLeaveById(Long id) { 
        return leaveRequestRepository.findById(id); 
    }

    // Fetches all overlapping leaves for a specific employee and payroll period
    public List<LeaveRequest> findEmployeeLeavesByDateRange(String employeeId, LocalDate startDate, LocalDate endDate) { 
        return leaveRequestRepository.findByEmployeeIdAndStartDateBetween(employeeId, startDate, endDate);
    }
}