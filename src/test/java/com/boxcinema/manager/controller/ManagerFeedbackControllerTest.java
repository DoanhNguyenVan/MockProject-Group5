package com.boxcinema.manager.controller;

import com.boxcinema.admin.dto.AdminFeedbackDto;
import com.boxcinema.admin.dto.AdminFeedbackStatsDto;
import com.boxcinema.admin.service.AdminFeedbackService;
import com.boxcinema.common.config.SecurityConfig;
import com.boxcinema.common.constant.SessionConstants;
import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ManagerFeedbackController.class)
@Import(SecurityConfig.class)
class ManagerFeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminFeedbackService feedbackService;

    @MockBean
    private CinemaRepository cinemaRepository;

    @MockBean
    private UserRepository userRepository;

    private UserSummaryDto managerUser;
    private Cinema cinemaHanoi;

    @BeforeEach
    void setUp() {
        managerUser = new UserSummaryDto(2L, "Hanoi Manager", "manager.hanoi@boxcinema.vn", "0911111111", "MANAGER");
        managerUser.setCinemaId(1L);

        cinemaHanoi = new Cinema("BOX Cinema Hà Nội", "123 Phố Huế", "Hà Nội", "0241111111", "hanoi@boxcinema.vn");
        cinemaHanoi.setCinemaId(1L);
    }

    @Test
    void listFeedbacks_asManager_rendersManagerView() throws Exception {
        AdminFeedbackStatsDto stats = new AdminFeedbackStatsDto(5, 2, 1, 2, 0);
        AdminFeedbackDto dto = new AdminFeedbackDto();
        dto.setInquiryId(10L);
        dto.setFullName("Nguyen Van B");
        dto.setEmail("customerB@test.com");
        dto.setCinemaId(1L);
        dto.setCinemaName("BOX Cinema Hà Nội");
        dto.setInquiryTopic("TICKETING");
        dto.setMessage("Audio quality issue in room 1");
        dto.setInquiryStatus("PENDING");
        dto.setCreatedAt(LocalDateTime.now());

        Page<AdminFeedbackDto> page = new PageImpl<>(Collections.singletonList(dto), PageRequest.of(0, 10), 1);

        when(cinemaRepository.findById(1L)).thenReturn(Optional.of(cinemaHanoi));
        when(feedbackService.getFeedbacks(eq(1L), any(), any(), any(), any())).thenReturn(page);
        when(feedbackService.getStatistics(eq(1L))).thenReturn(stats);

        mockMvc.perform(get("/manager/feedbacks")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser))
                .andExpect(status().isOk())
                .andExpect(view().name("manager/feedbacks/list"))
                .andExpect(model().attributeExists("cinema", "feedbacks", "stats"));
    }

    @Test
    void listFeedbacks_asAdmin_redirectsToAdminFeedbacks() throws Exception {
        mockMvc.perform(get("/manager/feedbacks")
                        .with(user("admin@boxcinema.vn").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/feedbacks"));
    }

    @Test
    void listFeedbacks_asCustomer_isForbidden() throws Exception {
        mockMvc.perform(get("/manager/feedbacks")
                        .with(user("customer@gmail.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getFeedbackApi_forOwnCinema_returnsJson() throws Exception {
        AdminFeedbackDto dto = new AdminFeedbackDto();
        dto.setInquiryId(10L);
        dto.setFullName("Nguyen Van B");
        dto.setCinemaId(1L);
        dto.setMessage("Test message");

        when(feedbackService.getFeedbackById(10L)).thenReturn(dto);

        mockMvc.perform(get("/manager/feedbacks/api/10")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inquiryId").value(10))
                .andExpect(jsonPath("$.fullName").value("Nguyen Van B"));
    }

    @Test
    void getFeedbackApi_forOtherCinema_isForbidden() throws Exception {
        AdminFeedbackDto dto = new AdminFeedbackDto();
        dto.setInquiryId(20L);
        dto.setFullName("Nguyen Van C");
        dto.setCinemaId(2L); // HCM cinema, manager is Hanoi (1L)

        when(feedbackService.getFeedbackById(20L)).thenReturn(dto);

        mockMvc.perform(get("/manager/feedbacks/api/20")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser))
                .andExpect(status().isForbidden());
    }

    @Test
    void replyFeedback_forOwnCinema_succeeds() throws Exception {
        AdminFeedbackDto dto = new AdminFeedbackDto();
        dto.setInquiryId(10L);
        dto.setCinemaId(1L);

        when(feedbackService.getFeedbackById(10L)).thenReturn(dto);

        mockMvc.perform(post("/manager/feedbacks/10/reply")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .with(csrf())
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser)
                        .param("adminResponse", "We will check the audio issue promptly.")
                        .param("newStatus", "RESOLVED")
                        .param("sendEmail", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/feedbacks"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(feedbackService, times(1)).replyFeedback(eq(10L), any(), eq("RESOLVED"), eq(2L), eq(true));
    }

    @Test
    void replyFeedback_forOtherCinema_redirectsWithError() throws Exception {
        AdminFeedbackDto dto = new AdminFeedbackDto();
        dto.setInquiryId(20L);
        dto.setCinemaId(2L); // HCM Cinema

        when(feedbackService.getFeedbackById(20L)).thenReturn(dto);

        mockMvc.perform(post("/manager/feedbacks/20/reply")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .with(csrf())
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser)
                        .param("adminResponse", "Wrong cinema response.")
                        .param("newStatus", "RESOLVED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/feedbacks"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(feedbackService, never()).replyFeedback(any(), any(), any(), any(), anyBoolean());
    }
}
