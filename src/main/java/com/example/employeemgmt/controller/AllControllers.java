package com.example.employeemgmt.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpSession;

import com.example.employeemgmt.model.*;
import com.example.employeemgmt.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Controller
public class AllControllers {

    @Autowired private EmployeeRepository employeeRepo;
    @Autowired private TimeLogRepository timeLogRepo;
    @Autowired private LeaveRequestRepository leaveRepo;
    @Autowired private HolidayRepository holidayRepo;

    // === LOGIN ===
    @PostMapping("/login")
    public String login(@RequestParam String username, HttpSession session, RedirectAttributes redirectAttrs) {
        if (username == null || username.isBlank()) {
            redirectAttrs.addFlashAttribute("error", "Username cannot be empty!");
            return "redirect:/";
        }
        session.setAttribute("user", username);
        redirectAttrs.addFlashAttribute("success", "Welcome " + username + "!");
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttrs) {
        session.invalidate();
        redirectAttrs.addFlashAttribute("success", "You have logged out successfully.");
        return "redirect:/";
    }

    // === MAIN DASHBOARD ===
    @GetMapping("/")
    public String dashboard(Model model, HttpSession session,
                            @ModelAttribute("success") String success,
                            @ModelAttribute("error") String error) {
        String user = (String) session.getAttribute("user");
        if (user == null) user = "guest";

        model.addAttribute("employees", employeeRepo.findAll());
        model.addAttribute("attendanceList", timeLogRepo.findAll());
        model.addAttribute("leaves", leaveRepo.findAll());
        model.addAttribute("holidays", holidayRepo.findAll());

        model.addAttribute("today", LocalDate.now());
        model.addAttribute("currentUser", user);

        if (success != null && !success.isBlank()) model.addAttribute("success", success);
        if (error != null && !error.isBlank()) model.addAttribute("error", error);

        return "dashboard";
    }

    // === ADD EMPLOYEE ===
    @PostMapping("/add")
    public String addEmployee(@ModelAttribute Employee emp, RedirectAttributes redirectAttrs) {
        try {
            employeeRepo.save(emp);
            redirectAttrs.addFlashAttribute("success", "Employee added successfully!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Failed to add employee: " + e.getMessage());
        }
        return "redirect:/";
    }

    // === DELETE EMPLOYEE ===
    @PostMapping("/delete-employee/{id}")
    public String deleteEmployee(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        try {
            employeeRepo.deleteById(id);
            redirectAttrs.addFlashAttribute("success", "Employee deleted successfully!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Failed to delete employee: " + e.getMessage());
        }
        return "redirect:/";
    }

    // === CLOCK IN ===
    @PostMapping("/clock-in")
    public String clockIn(@RequestParam String name, RedirectAttributes redirectAttrs) {
        LocalDate today = LocalDate.now();
        TimeLog log = timeLogRepo.findByNameAndDate(name, today).orElse(new TimeLog());

        log.setName(name);
        log.setDate(today);
        log.setClockInTime(LocalDateTime.now());

        try {
            timeLogRepo.save(log);
            redirectAttrs.addFlashAttribute("success", name + " clocked in successfully!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Failed to clock in: " + e.getMessage());
        }
        return "redirect:/";
    }

    // === CLOCK OUT ===
    @PostMapping("/clock-out")
    public String clockOut(@RequestParam String name, RedirectAttributes redirectAttrs) {
        LocalDate today = LocalDate.now();
        TimeLog log = timeLogRepo.findByNameAndDate(name, today).orElse(null);

        if (log != null && log.getClockInTime() != null && log.getClockOutTime() == null) {
            log.setClockOutTime(LocalDateTime.now());
            timeLogRepo.save(log);
            redirectAttrs.addFlashAttribute("success", name + " clocked out successfully!");
        } else {
            redirectAttrs.addFlashAttribute("error", "Clock-out failed. Did the employee clock in?");
        }
        return "redirect:/";
    }

    // === REQUEST LEAVE ===
    @PostMapping("/leave")
    public String requestLeave(@RequestParam("fromDate") String fromDate,
                               @RequestParam("toDate") String toDate,
                               HttpSession session,
                               RedirectAttributes redirectAttrs) {
        try {
            LeaveRequest leave = new LeaveRequest();
            leave.setStartDate(LocalDate.parse(fromDate));
            leave.setEndDate(LocalDate.parse(toDate));
            leave.setStatus("Pending");
            leave.setEmployeeName((String) session.getAttribute("user"));

            leaveRepo.save(leave);
            redirectAttrs.addFlashAttribute("success", "Leave request submitted successfully!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Failed to submit leave request: " + e.getMessage());
        }
        return "redirect:/";
    }

    // === ADMIN: UPDATE LEAVE STATUS ===
    @PostMapping("/admin/leaves/{id}/status")
    public String updateLeaveStatus(@PathVariable Long id, @RequestParam String status,
                                    HttpSession session, RedirectAttributes redirectAttrs) {
        String user = (String) session.getAttribute("user");
        if (!"admin".equalsIgnoreCase(user)) {
            redirectAttrs.addFlashAttribute("error", "Unauthorized action!");
            return "redirect:/";
        }

        LeaveRequest leave = leaveRepo.findById(id).orElse(null);
        if (leave != null) {
            leave.setStatus(status);
            leaveRepo.save(leave);
            redirectAttrs.addFlashAttribute("success", "Leave request " + status + " successfully!");
        } else {
            redirectAttrs.addFlashAttribute("error", "Leave request not found!");
        }
        return "redirect:/";
    }
}
