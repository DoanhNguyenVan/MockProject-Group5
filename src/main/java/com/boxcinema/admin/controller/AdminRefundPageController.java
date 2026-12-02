package com.boxcinema.admin.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRefundPageController {

    @GetMapping("/refunds")
    public String refundsPage(@org.springframework.web.bind.annotation.RequestParam(required = false) String tab, Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "refunds");
        model.addAttribute("activeTab", tab != null ? tab : "payout-queue");
        return "admin/refunds";
    }

    @GetMapping("/refunds/{id}")
    public String refundDetailPage(@org.springframework.web.bind.annotation.PathVariable Long id, Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "refunds");
        model.addAttribute("refundId", id);
        return "admin/refund-detail";
    }

    @GetMapping("/appeals")
    public String appealsPage(Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "refunds");
        model.addAttribute("activeTab", "appeals");
        return "admin/refunds";
    }

    @GetMapping("/incidents")
    public String incidentsPage(Model model) {
        model.addAttribute("activePage", "admin");
        model.addAttribute("adminSection", "incidents");
        return "admin/incidents";
    }
}
