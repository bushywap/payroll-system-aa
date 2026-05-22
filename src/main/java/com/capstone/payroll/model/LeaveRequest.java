package com.capstone.payroll.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "leave_requests") 
public class LeaveRequest {

    @Id
    private Long id;

    @Column(name = "employee_id")
    private String employeeId;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    private String status;

    @Column(name = "leave_type")
    private String leaveRequestType;

    @Column(name = "total_days")
    private Double totalDays; 

    // --- GETTERS ONLY (Read-Only for Payroll) ---
    public Long getId() { return id; }
    public String getEmployeeId() { return employeeId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getStatus() { return status; }
    public String getLeaveType() { return leaveRequestType; }
    public Double getTotalDays() { return totalDays; }
}