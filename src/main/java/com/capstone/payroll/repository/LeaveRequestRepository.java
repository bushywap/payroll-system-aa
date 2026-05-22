package com.capstone.payroll.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.capstone.payroll.model.LeaveRequest; 

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> { 
    
    List<LeaveRequest> findByEmployeeId(String employeeId); 
    List<LeaveRequest> findByEmployeeIdAndStatus(String employeeId, String status); 
    List<LeaveRequest> findByStatus(String status); 
    List<LeaveRequest> findByLeaveRequestType(String leaveRequestType); 
    List<LeaveRequest> findByStartDateBetween(LocalDate startDate, LocalDate endDate); 
    @Query("SELECT l FROM LeaveRequest l WHERE l.employeeId = :empId AND l.startDate <= :end AND l.endDate >= :start")
    List<LeaveRequest> findByEmployeeIdAndStartDateBetween(
        @Param("empId") String empId, 
        @Param("start") LocalDate start, 
        @Param("end") LocalDate end
    );
    
    @Modifying
    @Transactional
    @Query(value = "CALL SP_ApproveLeaveTransaction(:leaveId, :empId, :leaveType, :days)", nativeQuery = true)
    void approveLeaveProc(
        @Param("leaveId") Long leaveId, @Param("empId") Long empId,
        @Param("leaveType") String leaveType, @Param("days") int days
    );
}