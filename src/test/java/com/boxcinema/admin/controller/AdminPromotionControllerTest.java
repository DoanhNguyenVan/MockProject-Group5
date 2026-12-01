package com.boxcinema.admin.controller;

import com.boxcinema.admin.service.AdminPromotionService;
import com.boxcinema.common.config.SecurityConfig;
import com.boxcinema.common.dto.UserSummaryDto;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminPromotionController.class)
@Import(SecurityConfig.class)
class AdminPromotionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminPromotionService promotionService;

    @Test
    void adminCanViewSyncedVouchersPageWithGlobalAndBranchScopes() throws Exception {
        Cinema cinema = new Cinema();
        cinema.setCinemaId(1L);
        cinema.setCinemaName("BOX Cinema Royal City");
        cinema.setCity("Hà Nội");

        Promotion global = new Promotion();
        global.setPromotionId(10L);
        global.setVoucherCode("BOXGLOBAL");
        global.setPromotionName("Nationwide Promo");
        global.setDiscountType("PERCENT");
        global.setDiscountValue(new BigDecimal("15"));
        global.setMaxDiscount(new BigDecimal("50000"));
        global.setMinOrderAmount(BigDecimal.ZERO);
        global.setStartAt(LocalDateTime.of(2026, 12, 1, 0, 0));
        global.setEndAt(LocalDateTime.of(2026, 12, 31, 23, 59));
        global.setStatus("ACTIVE");

        Promotion branch = new Promotion();
        branch.setPromotionId(11L);
        branch.setVoucherCode("ROYAL20");
        branch.setPromotionName("Royal City Exclusive");
        branch.setCinema(cinema);
        branch.setDiscountType("FIXED");
        branch.setDiscountValue(new BigDecimal("20000"));
        branch.setMinOrderAmount(new BigDecimal("100000"));
        branch.setStartAt(LocalDateTime.of(2026, 12, 1, 0, 0));
        branch.setEndAt(LocalDateTime.of(2026, 12, 31, 23, 59));
        branch.setStatus("INACTIVE");

        when(promotionService.getAllPromotions()).thenReturn(List.of(global, branch));
        when(promotionService.getPromotions(any(), any(), any(), any())).thenReturn(List.of(global, branch));
        when(promotionService.getAllCinemas()).thenReturn(List.of(cinema));

        mockMvc.perform(get("/admin/promotions")
                        .with(user("admin@boxcinema.vn").roles("ADMIN"))
                        .sessionAttr("currentUser", new UserSummaryDto(1L, "Admin", "admin@boxcinema.vn", "0900000000", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/vouchers/list"))
                .andExpect(model().attribute("totalCount", 2))
                .andExpect(model().attribute("activeCount", 1L))
                .andExpect(model().attribute("inactiveCount", 1L))
                .andExpect(model().attribute("globalCount", 1L))
                .andExpect(model().attribute("branchCount", 1L))
                .andExpect(content().string(containsString("BOXGLOBAL")))
                .andExpect(content().string(containsString("ROYAL20")))
                .andExpect(content().string(containsString("All Cinemas (Global)")))
                .andExpect(content().string(containsString("BOX Cinema Royal City")));
    }

    @Test
    void managerCannotAccessAdminPromotionsEndpoint() throws Exception {
        mockMvc.perform(get("/admin/promotions").with(user("mgr@boxcinema.vn").roles("MANAGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateVoucherViaPost() throws Exception {
        Promotion created = new Promotion();
        created.setPromotionId(99L);
        created.setVoucherCode("NEWCODE");
        when(promotionService.createPromotion(any())).thenReturn(created);

        mockMvc.perform(post("/admin/promotions/create")
                        .with(user("admin@boxcinema.vn").roles("ADMIN"))
                        .with(csrf())
                        .param("voucherCode", "NEWCODE")
                        .param("promotionName", "New Campaign")
                        .param("discountType", "PERCENT")
                        .param("discountValue", "15")
                        .param("startAt", "2026-12-01T10:00")
                        .param("endAt", "2026-12-10T23:59"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/promotions"))
                .andExpect(flash().attributeExists("successMessage"));
    }
}
