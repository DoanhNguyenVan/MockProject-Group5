package com.boxcinema.manager.controller;

import com.boxcinema.admin.dto.AdminFeedbackDto;
import com.boxcinema.admin.dto.AdminFeedbackStatsDto;
import com.boxcinema.admin.service.AdminFeedbackService;
import com.boxcinema.common.constant.SessionConstants;
import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.User;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager/feedbacks")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
public class ManagerFeedbackController {

    private final AdminFeedbackService feedbackService;
    private final CinemaRepository cinemaRepository;
    private final UserRepository userRepository;

    public ManagerFeedbackController(AdminFeedbackService feedbackService,
                                     CinemaRepository cinemaRepository,
                                     UserRepository userRepository) {
        this.feedbackService = feedbackService;
        this.cinemaRepository = cinemaRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String listFeedbacks(
            @RequestParam(name = "status", required = false, defaultValue = "") String status,
            @RequestParam(name = "topic", required = false, defaultValue = "") String topic,
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            Authentication authentication,
            HttpSession session,
            Model model
    ) {
        // If an Administrator navigates here, redirect them to the full Admin feedback management page
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/admin/feedbacks";
        }

        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            model.addAttribute("errorMessage", "Your account is not assigned to any cinema. Please contact an Administrator.");
            model.addAttribute("cinema", null);
            model.addAttribute("feedbacks", Page.empty());
            model.addAttribute("stats", new AdminFeedbackStatsDto(0, 0, 0, 0, 0));
            model.addAttribute("selectedStatus", status != null ? status : "");
            model.addAttribute("selectedTopic", topic != null ? topic : "");
            model.addAttribute("searchQuery", search != null ? search : "");
            model.addAttribute("activeSection", "feedbacks");
            return "manager/feedbacks/list";
        }

        Cinema cinema = cinemaRepository.findById(cinemaId).orElse(null);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        Page<AdminFeedbackDto> feedbackPage = feedbackService.getFeedbacks(cinemaId, status, topic, search, pageable);
        AdminFeedbackStatsDto stats = feedbackService.getStatistics(cinemaId);

        model.addAttribute("cinema", cinema);
        model.addAttribute("feedbacks", feedbackPage);
        model.addAttribute("stats", stats);
        model.addAttribute("selectedStatus", status != null ? status : "");
        model.addAttribute("selectedTopic", topic != null ? topic : "");
        model.addAttribute("searchQuery", search != null ? search : "");
        model.addAttribute("activeSection", "feedbacks");

        return "manager/feedbacks/list";
    }

    @GetMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<AdminFeedbackDto> getFeedbackApi(
            @PathVariable Long id,
            Authentication authentication,
            HttpSession session
    ) {
        Long cinemaId = resolveManagerCinemaId(authentication, session);
        try {
            AdminFeedbackDto dto = feedbackService.getFeedbackById(id);
            if (cinemaId != null && (dto.getCinemaId() == null || !dto.getCinemaId().equals(cinemaId))) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/reply")
    public String replyFeedback(
            @PathVariable Long id,
            @RequestParam("adminResponse") String adminResponse,
            @RequestParam(name = "newStatus", defaultValue = "RESOLVED") String newStatus,
            @RequestParam(name = "sendEmail", defaultValue = "false") boolean sendEmail,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your account is not assigned to any cinema.");
            return "redirect:/manager/feedbacks";
        }

        try {
            AdminFeedbackDto existing = feedbackService.getFeedbackById(id);
            if (existing.getCinemaId() == null || !existing.getCinemaId().equals(cinemaId)) {
                redirectAttributes.addFlashAttribute("errorMessage", "You are not authorized to respond to feedback from other cinemas.");
                return "redirect:/manager/feedbacks";
            }

            Long managerUserId = resolveUserId(authentication, session);
            feedbackService.replyFeedback(id, adminResponse, newStatus, managerUserId, sendEmail);
            String msg = "Response successfully recorded and ticket marked as " + newStatus + (sendEmail ? " (Notification email sent to customer)." : ".");
            redirectAttributes.addFlashAttribute("successMessage", msg);
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update feedback: " + ex.getMessage());
        }

        return "redirect:/manager/feedbacks";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam("newStatus") String newStatus,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        Long cinemaId = resolveManagerCinemaId(authentication, session);
        if (cinemaId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your account is not assigned to any cinema.");
            return "redirect:/manager/feedbacks";
        }

        try {
            AdminFeedbackDto existing = feedbackService.getFeedbackById(id);
            if (existing.getCinemaId() == null || !existing.getCinemaId().equals(cinemaId)) {
                redirectAttributes.addFlashAttribute("errorMessage", "You are not authorized to modify feedback from other cinemas.");
                return "redirect:/manager/feedbacks";
            }

            Long managerUserId = resolveUserId(authentication, session);
            feedbackService.updateStatus(id, newStatus, managerUserId);
            redirectAttributes.addFlashAttribute("successMessage", "Ticket status changed to " + newStatus + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to change status: " + ex.getMessage());
        }

        return "redirect:/manager/feedbacks";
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

        return null;
    }

    private Long resolveUserId(Authentication authentication, HttpSession session) {
        if (session != null) {
            UserSummaryDto currentUser = (UserSummaryDto) session.getAttribute(SessionConstants.CURRENT_USER);
            if (currentUser != null && currentUser.getUserId() != null) {
                return currentUser.getUserId();
            }
        }
        if (authentication != null && authentication.getName() != null) {
            User user = userRepository.findByEmail(authentication.getName()).orElse(null);
            if (user != null) {
                return user.getUserId();
            }
        }
        return null;
    }
}
