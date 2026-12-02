package com.boxcinema.admin.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminManagerPageController {

    @GetMapping("/managers")
    public String managersDirectoryPage(@RequestParam(required = false) String tab, Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "managers");
        model.addAttribute("activeTab", (tab != null && !tab.isBlank()) ? tab : "directory");
        return "admin/managers";
    }

    @GetMapping("/managers/{id}")
    public String managerProfilePage(@PathVariable Long id, Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "managers");
        model.addAttribute("managerId", id);
        return "admin/manager-profile";
    }

    @GetMapping("/manager-assignments")
    public String managerAssignmentsPage(Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "manager-assignments");
        model.addAttribute("activeTab", "assignments");
        return "admin/managers";
    }

    @GetMapping("/replacement-operations")
    public String replacementOperationsPage(Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "replacement-operations");
        model.addAttribute("activeTab", "replacements");
        return "admin/managers";
    }

    @GetMapping("/manager-monitoring")
    public String managerMonitoringPage(@RequestParam(required = false) Long managerId,
                                        @RequestParam(required = false) Long cinemaId,
                                        Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "manager-monitoring");
        model.addAttribute("activeTab", "monitoring");
        if (managerId != null) {
            model.addAttribute("preselectManagerId", managerId);
        }
        if (cinemaId != null) {
            model.addAttribute("preselectCinemaId", cinemaId);
        }
        return "admin/managers";
    }

    @GetMapping("/anomaly-alerts")
    public String anomalyAlertsPage(Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "anomaly-alerts");
        model.addAttribute("activeTab", "alerts");
        return "admin/managers";
    }
}
