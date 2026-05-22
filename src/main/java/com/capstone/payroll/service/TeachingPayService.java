package com.capstone.payroll.service;

import com.capstone.payroll.model.Employee;
import com.capstone.payroll.model.Suspension;
import com.capstone.payroll.model.TeachingLoad;
import com.capstone.payroll.model.Attendance;
import com.capstone.payroll.model.SubstituteRecord;
import com.capstone.payroll.model.TeachingPay;
import com.capstone.payroll.repository.EmployeeRepository;
import com.capstone.payroll.repository.SuspensionRepository;
import com.capstone.payroll.repository.TeachingLoadRepository;
import com.capstone.payroll.repository.TeachingPayRepository;
import com.capstone.payroll.repository.AttendanceRepository;
import com.capstone.payroll.repository.SubstituteRecordRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TeachingPayService {

    @Autowired private TeachingPayRepository teachingPayRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private SuspensionRepository suspensionRepository;
    @Autowired private TeachingLoadRepository teachingLoadRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    
    @Autowired private SubstituteRecordRepository substituteRecordRepository;

    public void importTeachingPayFromExcel(MultipartFile file) throws Exception {
        Workbook workbook = new XSSFWorkbook(file.getInputStream());
        Sheet sheet = workbook.getSheetAt(0); 
        DataFormatter formatter = new DataFormatter(); 

        System.out.println("--- STARTING EXCEL UPLOAD ---");

        for (Row row : sheet) {
            if (row.getRowNum() == 0) continue; 

            String email = formatter.formatCellValue(row.getCell(0)).trim();
            String startStr = formatter.formatCellValue(row.getCell(1)).trim();
            String endStr = formatter.formatCellValue(row.getCell(2)).trim();

            if (email.isEmpty()) continue; 

            Employee employee = employeeRepository.findByEmail(email);
            
            if (employee != null) {
                LocalDate periodStart = LocalDate.parse(startStr);
                LocalDate periodEnd = LocalDate.parse(endStr);
                
                List<Suspension> suspensions = suspensionRepository.findAll().stream()
                        .filter(s -> s.getDate() != null && !s.getDate().isBefore(periodStart) && !s.getDate().isAfter(periodEnd))
                        .collect(Collectors.toList());
                        
                List<TeachingLoad> loads = teachingLoadRepository.findByEmployeeEmployeeId(employee.getEmployeeId());
                List<Attendance> attendances = attendanceRepository.findByEmployeeIdAndDateBetween(String.valueOf(employee.getId()), periodStart, periodEnd);

                List<SubstituteRecord> substitutionDuties = substituteRecordRepository
                        .findBySubstituteFacultyIdAndDateSubstitutedBetween(employee.getId(), periodStart, periodEnd);
                        
                List<SubstituteRecord> missedClasses = substituteRecordRepository
                        .findByOriginalFacultyIdAndDateSubstitutedBetween(employee.getId(), periodStart, periodEnd);
                
                double totalSubstituteHoursAccrued = substitutionDuties.stream().mapToDouble(SubstituteRecord::getHoursRendered).sum();
                double substitutedDeductionHours = missedClasses.stream().mapToDouble(SubstituteRecord::getHoursRendered).sum();

                Map<Integer, Double> weeklyLecHours = new HashMap<>();
                Map<Integer, Double> weeklyLabHours = new HashMap<>();
                
                double totalSuspensionDeduction = 0.0;
                double pureAbsentHours = 0.0; // ✅ Tracking pure absences during calendar loop
                
                double hourlyRate = employee.getHourlyRate() != null ? employee.getHourlyRate().doubleValue() : 0.0;
                
                boolean isFullTime = employee.getDesignation() != null && 
                                     employee.getDesignation().getDesignation().equalsIgnoreCase("Full-Time");

                Set<String> appliedSuspensions = new HashSet<>();
                DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");
                
                for (LocalDate date = periodStart; !date.isAfter(periodEnd); date = date.plusDays(1)) {
                    String dayName = date.getDayOfWeek().name().substring(0, 3).toUpperCase();
                    
                    int weekNum = date.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear());
                    weeklyLecHours.putIfAbsent(weekNum, 0.0);
                    weeklyLabHours.putIfAbsent(weekNum, 0.0);
                    
                    final LocalDate currentDate = date;
                    Suspension currentSuspension = suspensions.stream()
                            .filter(s -> s.getDate().equals(currentDate))
                            .findFirst()
                            .orElse(null);

                    boolean isPresent = attendances.stream()
                            .anyMatch(a -> a.getDate().equals(currentDate) && a.getTimeIn() != null);

                    for (TeachingLoad load : loads) {
                        if (load.getDayOfWeek() != null && load.getDayOfWeek().toUpperCase().contains(dayName)) {
                            
                            int sections = (load.getNoOfSections() > 0) ? load.getNoOfSections() : 1;
                            
                            String[] meetingDays = load.getDayOfWeek().split(",");
                            int daysPerWeek = (meetingDays.length > 0) ? meetingDays.length : 1;

                            double classLecHours = (load.getLectureUnits() / (double) daysPerWeek) * 1.0 * sections;
                            double classLabHours = (load.getLabUnits() / (double) daysPerWeek) * 3.0 * sections;

                            if (currentSuspension != null) {
                                LocalTime suspTime = currentSuspension.getStartTime();
                                LocalTime classStart = load.getStartTime();
                                LocalTime classEnd = load.getEndTime();
                                
                                double suspendedHoursToDeduct = 0.0;

                                if (suspTime == null) {
                                    suspendedHoursToDeduct = classLecHours + classLabHours; 
                                    appliedSuspensions.add(date.toString() + " (Full Day)");
                                } else if (classEnd != null && classEnd.isAfter(suspTime)) {
                                    LocalTime effectiveStart = (classStart != null && classStart.isAfter(suspTime)) ? classStart : suspTime;
                                    long suspendedMinutes = ChronoUnit.MINUTES.between(effectiveStart, classEnd);
                                    suspendedHoursToDeduct = suspendedMinutes / 60.0;
                                    appliedSuspensions.add(date.toString() + " @" + suspTime.format(timeFormatter));
                                }

                                double applicableRate = (classLabHours > 0) ? (hourlyRate * 0.75) : hourlyRate;
                                totalSuspensionDeduction += (suspendedHoursToDeduct * applicableRate);

                                weeklyLecHours.put(weekNum, weeklyLecHours.get(weekNum) + classLecHours);
                                weeklyLabHours.put(weekNum, weeklyLabHours.get(weekNum) + classLabHours);

                            } else if (!isPresent) {
                                // ✅ ACCUMULATING MISSING HOURS
                                if (isFullTime) {
                                    pureAbsentHours += (classLecHours + classLabHours);
                                }
                            } else {
                                weeklyLecHours.put(weekNum, weeklyLecHours.get(weekNum) + classLecHours);
                                weeklyLabHours.put(weekNum, weeklyLabHours.get(weekNum) + classLabHours);
                            }
                        }
                    }
                }

                double finalPayableLecHours = 0.0;
                double finalPayableLabHours = 0.0;

                for (Integer week : weeklyLecHours.keySet()) {
                    double weekLec = weeklyLecHours.get(week);
                    double weekLab = weeklyLabHours.get(week);

                    if (isFullTime) {
                        if (weekLec < 15.0) {
                            double deficitUnits = 15.0 - weekLec; 
                            double labHoursToDeduct = deficitUnits * 2.0; 
                            double remainingLab = weekLab - labHoursToDeduct;
                            
                            finalPayableLabHours += Math.max(0.0, remainingLab);
                            finalPayableLecHours += 0.0; 
                        } else {
                            finalPayableLecHours += (weekLec - 15.0); 
                            finalPayableLabHours += weekLab;         
                        }
                    } else {
                        finalPayableLecHours += weekLec;
                        finalPayableLabHours += weekLab;
                    }
                }

                String suspensionDatesStr = String.join(", ", appliedSuspensions);

                teachingPayRepository.callGenerateManualTeachingPayroll(
                    employee.getId(), 
                    periodStart, 
                    periodEnd, 
                    finalPayableLecHours, 
                    finalPayableLabHours, 
                    BigDecimal.valueOf(hourlyRate), 
                    BigDecimal.ZERO, 
                    BigDecimal.valueOf(totalSuspensionDeduction), 
                    BigDecimal.ZERO, 
                    suspensionDatesStr 
                );

                // ✅ MERGE THE MAX OF BOTH TO PREVENT DTR/SCHEDULING CLASHES
                double finalTotalAbsentHours = Math.max(pureAbsentHours, substitutedDeductionHours);

                TeachingPay generatedPay = teachingPayRepository
                        .findByEmployeeAndPeriodStartAndPeriodEnd(employee, periodStart, periodEnd);
                        
                if (generatedPay != null) {
                    generatedPay.setSubstituteHours(totalSubstituteHoursAccrued);
                    generatedPay.setAbsentDeductionHours(finalTotalAbsentHours);
                    
                    generatedPay.calculatePay(); 
                    
                    teachingPayRepository.save(generatedPay);
                }
            }
        }
        workbook.close();
        System.out.println("--- FINISHED EXCEL UPLOAD ---");
    }
}