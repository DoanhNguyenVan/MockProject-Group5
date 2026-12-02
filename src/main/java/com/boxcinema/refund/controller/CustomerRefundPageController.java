package com.boxcinema.refund.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Authenticated Customer Refund & Appeal Navigation Controller (/my-refunds/**).
 * Protected by SecurityConfig (authenticatedNotStaff); all data APIs enforce strict customer ownership.
 */
@Controller
@RequestMapping("/my-refunds")
public class CustomerRefundPageController {

    @GetMapping({"", "/"})
    public String myRefunds(@RequestParam(required = false, defaultValue = "refunds") String tab, Model model) {
        model.addAttribute("activePage", "my-refunds");
        model.addAttribute("activeTab", tab);
        return "customer/refunds";
    }

    @GetMapping("/{requestCode}")
    public String refundDetail(@PathVariable String requestCode, Model model) {
        model.addAttribute("activePage", "my-refunds");
        model.addAttribute("requestCode", requestCode);
        return "customer/refund-detail";
    }

    @GetMapping("/{requestCode}/appeal")
    public String submitAppealPage(@PathVariable String requestCode, Model model) {
        model.addAttribute("activePage", "my-refunds");
        model.addAttribute("requestCode", requestCode);
        return "customer/refund-appeal";
    }

    @GetMapping("/appeals/{appealCode}")
    public String appealDetailPage(@PathVariable String appealCode, Model model) {
        model.addAttribute("activePage", "my-refunds");
        model.addAttribute("appealCode", appealCode);
        return "customer/appeal-detail";
    }
}
