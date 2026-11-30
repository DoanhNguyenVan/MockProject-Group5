package com.boxcinema.manager.controller;

import com.boxcinema.common.config.SecurityConfig;
import com.boxcinema.common.constant.SessionConstants;
import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.UserRepository;
import com.boxcinema.manager.dto.ManagerPromotionRequestDto;
import com.boxcinema.manager.service.ManagerPromotionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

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

@WebMvcTest(ManagerPromotionController.class)
@Import(SecurityConfig.class)
class ManagerPromotionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ManagerPromotionService promotionService;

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
    void listVouchers_asManager_rendersView() throws Exception {
        when(cinemaRepository.findById(1L)).thenReturn(Optional.of(cinemaHanoi));
        when(promotionService.getPromotionsByCinema(eq(1L), any())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/manager/vouchers")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser))
                .andExpect(status().isOk())
                .andExpect(view().name("manager/vouchers/list"))
                .andExpect(model().attributeExists("cinema", "promotions"));
    }

    @Test
    void listVouchers_whenManagerHasNoCinema_rendersViewWithWarning() throws Exception {
        UserSummaryDto unassignedManager = new UserSummaryDto(99L, "Unassigned", "unassigned@boxcinema.vn", "0900000000", "MANAGER");
        // cinemaId is null

        mockMvc.perform(get("/manager/vouchers")
                        .with(user("unassigned@boxcinema.vn").roles("MANAGER"))
                        .sessionAttr(SessionConstants.CURRENT_USER, unassignedManager))
                .andExpect(status().isOk())
                .andExpect(view().name("manager/vouchers/list"))
                .andExpect(model().attributeExists("errorMessage", "promotions"));
    }

    @Test
    void listVouchers_asCustomer_isForbidden() throws Exception {
        mockMvc.perform(get("/manager/vouchers")
                        .with(user("customer@gmail.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void createVoucher_asManager_callsServiceAndRedirects() throws Exception {
        mockMvc.perform(post("/manager/vouchers/create")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .with(csrf())
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser)
                        .param("promotionName", "Hanoi Special")
                        .param("voucherCode", "HN2026")
                        .param("discountType", "PERCENT")
                        .param("discountValue", "20")
                        .param("startAt", "2026-12-01T00:00")
                        .param("endAt", "2026-12-31T23:59"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/vouchers"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(promotionService, times(1)).createManagerPromotion(eq(1L), any(ManagerPromotionRequestDto.class));
    }

    @Test
    void deleteVoucher_asManager_callsServiceAndRedirects() throws Exception {
        mockMvc.perform(post("/manager/vouchers/delete/10")
                        .with(user("manager.hanoi@boxcinema.vn").roles("MANAGER"))
                        .with(csrf())
                        .sessionAttr(SessionConstants.CURRENT_USER, managerUser))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/vouchers"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(promotionService, times(1)).deleteManagerPromotion(1L, 10L);
    }
}
