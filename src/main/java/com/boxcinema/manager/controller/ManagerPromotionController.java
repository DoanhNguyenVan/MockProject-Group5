package com.boxcinema.manager.controller;

import com.boxcinema.common.constant.SessionConstants;
import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.UserRepository;
import com.boxcinema.manager.dto.ManagerPromotionRequestDto;
import com.boxcinema.manager.service.ManagerPromotionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/manager/vouchers")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class ManagerPromotionController {

    private final ManagerPromotionService promotionService;
    private final CinemaRepository cinemaRepository;
    private final UserRepository userRepository;

    public ManagerPromotionController(ManagerPromotionService promotionService,
                                      CinemaRepository cinemaRepository,
                                      UserRepository userRepository) {
        this.promotionService = promotionService;
        this.cinemaRepository = cinemaRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String listVouchers(
            @RequestParam(required = false) String status,
            Authentication authentication,
            HttpSession session,
            Model model) {

        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            model.addAttribute("errorMessage", "Your account is not assigned to any cinema. Please contact an Administrator.");
            model.addAttribute("cinema", null);
            model.addAttribute("promotions", Collections.emptyList());
            model.addAttribute("totalCount", 0);
            model.addAttribute("activeCount", 0);
            model.addAttribute("inactiveCount", 0);
            model.addAttribute("selectedStatus", status != null ? status : "ALL");
            model.addAttribute("activeSection", "vouchers");
            return "manager/vouchers/list";
        }

        Cinema cinema = cinemaRepository.findById(cinemaId).orElse(null);
        List<Promotion> allPromotions = promotionService.getPromotionsByCinema(cinemaId, null);
        List<Promotion> filteredPromotions = promotionService.getPromotionsByCinema(cinemaId, status);

        long activeCount = allPromotions.stream().filter(p -> "ACTIVE".equalsIgnoreCase(p.getStatus())).count();
        long inactiveCount = allPromotions.size() - activeCount;

        model.addAttribute("cinema", cinema);
        model.addAttribute("promotions", filteredPromotions);
        model.addAttribute("totalCount", allPromotions.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("inactiveCount", inactiveCount);
        model.addAttribute("selectedStatus", status != null ? status : "ALL");
        model.addAttribute("activeSection", "vouchers");

        return "manager/vouchers/list";
    }

    @PostMapping("/create")
    public String createVoucher(
            @ModelAttribute ManagerPromotionRequestDto request,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your account is not assigned to any cinema.");
            return "redirect:/manager/vouchers";
        }

        try {
            promotionService.createManagerPromotion(cinemaId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Voucher created successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/manager/vouchers";
    }

    @PostMapping("/edit/{id}")
    public String updateVoucher(
            @PathVariable Long id,
            @ModelAttribute ManagerPromotionRequestDto request,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your account is not assigned to any cinema.");
            return "redirect:/manager/vouchers";
        }

        try {
            promotionService.updateManagerPromotion(cinemaId, id, request);
            redirectAttributes.addFlashAttribute("successMessage", "Voucher updated successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/manager/vouchers";
    }

    @PostMapping("/delete/{id}")
    public String deleteVoucher(
            @PathVariable Long id,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your account is not assigned to any cinema.");
            return "redirect:/manager/vouchers";
        }

        try {
            promotionService.deleteManagerPromotion(cinemaId, id);
            redirectAttributes.addFlashAttribute("successMessage", "Voucher deleted successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/manager/vouchers";
    }

    private Long resolveManagerCinemaId(Authentication authentication, HttpSession session) {
        if (session != null) {
            UserSummaryDto currentUser = (UserSummaryDto) session.getAttribute(SessionConstants.CURRENT_USER);
            if (currentUser != null && currentUser.getCinemaId() != null) {
                return currentUser.getCinemaId();
            }
        }

        if (authentication != null && authentication.getName() != null) {
            User user = userRepository.findByEmail(authentication.getName()).orElse(null);
            if (user != null && user.getCinemaId() != null) {
                if (session != null) {
                    UserSummaryDto currentUser = (UserSummaryDto) session.getAttribute(SessionConstants.CURRENT_USER);
                    if (currentUser != null) {
                        currentUser.setCinemaId(user.getCinemaId());
                    }
                }
                return user.getCinemaId();
            }
        }

        // Fallback for Administrator managing regional promotions: default to the first available cinema
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return cinemaRepository.findAll().stream()
                    .map(Cinema::getCinemaId)
                    .findFirst()
                    .orElse(null);
        }

        return null;
    }
}
