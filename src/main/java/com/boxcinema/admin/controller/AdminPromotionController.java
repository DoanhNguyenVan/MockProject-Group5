package com.boxcinema.admin.controller;

import com.boxcinema.admin.dto.AdminPromotionRequestDto;
import com.boxcinema.admin.service.AdminPromotionService;
import com.boxcinema.common.entity.Promotion;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/admin/promotions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPromotionController {

    private final AdminPromotionService promotionService;

    public AdminPromotionController(AdminPromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @GetMapping
    public String listPromotions(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "ALL") String cinemaScope,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(required = false, defaultValue = "ALL") String source,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        List<Promotion> allPromotions = promotionService.getAllPromotions();
        List<Promotion> filteredPromotions = promotionService.getPromotions(search, cinemaScope, status, source);

        long activeCount = allPromotions.stream().filter(p -> "ACTIVE".equalsIgnoreCase(p.getStatus())).count();
        long inactiveCount = allPromotions.size() - activeCount;
        long globalCount = allPromotions.stream().filter(p -> p.getCinema() == null).count();
        long branchCount = allPromotions.size() - globalCount;

        int totalElements = filteredPromotions != null ? filteredPromotions.size() : 0;
        int pageSize = Math.max(1, size);
        int totalPages = totalElements == 0 ? 1 : (int) Math.ceil((double) totalElements / pageSize);
        int currentPage = Math.max(0, Math.min(page, Math.max(0, totalPages - 1)));

        int fromIndex = Math.min(currentPage * pageSize, totalElements);
        int toIndex = Math.min(fromIndex + pageSize, totalElements);
        List<Promotion> pagedPromotions = (filteredPromotions != null && totalElements > 0)
                ? filteredPromotions.subList(fromIndex, toIndex)
                : Collections.emptyList();

        model.addAttribute("promotions", pagedPromotions);
        model.addAttribute("cinemas", promotionService.getAllCinemas());
        model.addAttribute("totalCount", allPromotions.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("inactiveCount", inactiveCount);
        model.addAttribute("globalCount", globalCount);
        model.addAttribute("branchCount", branchCount);

        model.addAttribute("filteredCount", totalElements);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("hasNext", currentPage < totalPages - 1);
        model.addAttribute("hasPrevious", currentPage > 0);

        model.addAttribute("search", search != null ? search : "");
        model.addAttribute("selectedCinemaScope", cinemaScope != null ? cinemaScope : "ALL");
        model.addAttribute("selectedStatus", status != null ? status : "ALL");
        model.addAttribute("selectedSource", source != null ? source : "ALL");
        model.addAttribute("activeSection", "promotions");

        return "admin/vouchers/list";
    }

    @PostMapping("/create")
    public String createPromotion(
            @ModelAttribute AdminPromotionRequestDto request,
            RedirectAttributes redirectAttributes) {
        try {
            Promotion created = promotionService.createPromotion(request);
            String scopeText = created.getCinema() != null
                    ? "for " + created.getCinema().getCinemaName()
                    : "(System-wide / All Cinemas)";
            redirectAttributes.addFlashAttribute("successMessage",
                    "Voucher " + created.getVoucherCode() + " created successfully " + scopeText + "!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/promotions";
    }

    @PostMapping("/edit/{id}")
    public String updatePromotion(
            @PathVariable Long id,
            @ModelAttribute AdminPromotionRequestDto request,
            RedirectAttributes redirectAttributes) {
        try {
            Promotion updated = promotionService.updatePromotion(id, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Voucher " + updated.getVoucherCode() + " updated successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/promotions";
    }

    @PostMapping("/toggle-status/{id}")
    public String togglePromotionStatus(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            Promotion updated = promotionService.togglePromotionStatus(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Voucher " + updated.getVoucherCode() + " is now " + updated.getStatus() + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/promotions";
    }

    @PostMapping("/delete/{id}")
    public String deletePromotion(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            promotionService.deletePromotion(id);
            redirectAttributes.addFlashAttribute("successMessage", "Voucher deleted successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/promotions";
    }
}
