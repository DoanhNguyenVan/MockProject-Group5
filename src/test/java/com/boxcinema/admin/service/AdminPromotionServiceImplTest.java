package com.boxcinema.admin.service;

import com.boxcinema.admin.dto.AdminPromotionRequestDto;
import com.boxcinema.admin.service.impl.AdminPromotionServiceImpl;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.PromotionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminPromotionServiceImplTest {

    @Mock
    private PromotionRepository promotionRepository;

    @Mock
    private CinemaRepository cinemaRepository;

    private AdminPromotionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminPromotionServiceImpl(promotionRepository, cinemaRepository);
    }

    @Test
    void createGlobalPromotionWithOptionalLimitsAndFixedTypeClearsMaxDiscount() {
        AdminPromotionRequestDto req = baseRequest("FIXED", new BigDecimal("30000"));
        req.setCinemaId(null);
        req.setMaxDiscount(new BigDecimal("50000"));
        req.setUsageLimit(null);
        req.setPerUserLimit(null);
        req.setApplicableScope("TICKET");

        when(promotionRepository.existsByVoucherCodeIgnoreCase("SUMMER30")).thenReturn(false);
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(inv -> inv.getArgument(0));

        Promotion saved = service.createPromotion(req);

        assertNull(saved.getCinema());
        assertEquals("SUMMER30", saved.getVoucherCode());
        assertEquals("FIXED", saved.getDiscountType());
        assertNull(saved.getMaxDiscount(), "FIXED voucher should clear maxDiscount");
        assertNull(saved.getUsageLimit());
        assertNull(saved.getPerUserLimit());
        assertEquals("TICKET", saved.getApplicableScope());
        assertTrue(saved.isPublic());
        assertEquals("CAMPAIGN", saved.getPromotionSource());
    }

    @Test
    void createBranchSpecificPromotionAssignsCinema() {
        Cinema cinema = new Cinema();
        cinema.setCinemaId(2L);
        cinema.setCinemaName("BOX Cinema Royal City");

        AdminPromotionRequestDto req = baseRequest("PERCENT", new BigDecimal("20"));
        req.setCinemaId(2L);
        req.setMaxDiscount(new BigDecimal("50000"));

        when(promotionRepository.existsByVoucherCodeIgnoreCase("SUMMER30")).thenReturn(false);
        when(cinemaRepository.findById(2L)).thenReturn(Optional.of(cinema));
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(inv -> inv.getArgument(0));

        Promotion saved = service.createPromotion(req);

        assertNotNull(saved.getCinema());
        assertEquals(2L, saved.getCinema().getCinemaId());
        assertEquals(new BigDecimal("50000"), saved.getMaxDiscount());
    }

    @Test
    void rejectsPerUserLimitGreaterThanUsageLimit() {
        AdminPromotionRequestDto req = baseRequest("PERCENT", new BigDecimal("15"));
        req.setUsageLimit(1);
        req.setPerUserLimit(6);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.createPromotion(req));
        assertTrue(ex.getMessage().contains("Per-user limit"));
    }

    @Test
    void rejectsPastStartOrPastEndOnCreateEvenWhenInactive() {
        AdminPromotionRequestDto pastStartActive = baseRequest("FIXED", new BigDecimal("6000"));
        pastStartActive.setMinOrderAmount(new BigDecimal("19000"));
        pastStartActive.setStartAt(LocalDateTime.now().minusDays(2));
        pastStartActive.setEndAt(LocalDateTime.now().plusDays(5));
        pastStartActive.setStatus("ACTIVE");

        IllegalArgumentException exStart = assertThrows(IllegalArgumentException.class, () -> service.createPromotion(pastStartActive));
        assertTrue(exStart.getMessage().contains("Start time cannot be in the past"));

        AdminPromotionRequestDto pastBothInactive = baseRequest("FIXED", new BigDecimal("6000"));
        pastBothInactive.setMinOrderAmount(new BigDecimal("19000"));
        pastBothInactive.setStartAt(LocalDateTime.now().minusDays(5));
        pastBothInactive.setEndAt(LocalDateTime.now().minusDays(1));
        pastBothInactive.setStatus("INACTIVE");

        assertThrows(IllegalArgumentException.class, () -> service.createPromotion(pastBothInactive));
    }

    @Test
    void allowsPausingAlreadyStartedVoucherOnUpdateButBlocksActivatingExpired() {
        Promotion existing = new Promotion();
        existing.setPromotionId(77L);
        existing.setVoucherCode("OLD77");
        existing.setStartAt(LocalDateTime.now().minusDays(5));
        existing.setEndAt(LocalDateTime.now().minusDays(1));
        existing.setStatus("ACTIVE");

        AdminPromotionRequestDto req = baseRequest("FIXED", new BigDecimal("6000"));
        req.setVoucherCode("OLD77");
        req.setMinOrderAmount(new BigDecimal("19000"));
        req.setStartAt(existing.getStartAt());
        req.setEndAt(existing.getEndAt());
        req.setStatus("ACTIVE");

        when(promotionRepository.findById(77L)).thenReturn(Optional.of(existing));
        assertThrows(IllegalArgumentException.class, () -> service.updatePromotion(77L, req));

        req.setStatus("INACTIVE");
        when(promotionRepository.existsByVoucherCodeIgnoreCaseAndPromotionIdNot("OLD77", 77L)).thenReturn(false);
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(inv -> inv.getArgument(0));
        Promotion updated = service.updatePromotion(77L, req);
        assertEquals("INACTIVE", updated.getStatus());
    }

    @Test
    void rejectsZeroMaxDiscountFractionalVndAndFixedExceedingMinOrder() {
        AdminPromotionRequestDto zeroCap = baseRequest("PERCENT", new BigDecimal("20"));
        zeroCap.setMaxDiscount(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.createPromotion(zeroCap));

        AdminPromotionRequestDto fractionalFixed = baseRequest("FIXED", new BigDecimal("6000.5"));
        assertThrows(IllegalArgumentException.class, () -> service.createPromotion(fractionalFixed));

        AdminPromotionRequestDto fixedExceedsMin = baseRequest("FIXED", new BigDecimal("50000"));
        fixedExceedsMin.setMinOrderAmount(new BigDecimal("19000"));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.createPromotion(fixedExceedsMin));
        assertTrue(ex.getMessage().contains("minimum order amount"));
    }

    @Test
    void updatePromotionAllowsAdminToEditManagerBranchVoucherAndPromoteToGlobal() {
        Cinema branch = new Cinema();
        branch.setCinemaId(3L);
        branch.setCinemaName("BOX Cinema Da Nang");

        Promotion existing = new Promotion();
        existing.setPromotionId(42L);
        existing.setVoucherCode("DN10");
        existing.setCinema(branch);

        AdminPromotionRequestDto req = baseRequest("PERCENT", new BigDecimal("10"));
        req.setVoucherCode("GLOBAL10");
        req.setCinemaId(null);

        when(promotionRepository.findById(42L)).thenReturn(Optional.of(existing));
        when(promotionRepository.existsByVoucherCodeIgnoreCaseAndPromotionIdNot("GLOBAL10", 42L)).thenReturn(false);
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(inv -> inv.getArgument(0));

        Promotion updated = service.updatePromotion(42L, req);

        assertNull(updated.getCinema());
        assertEquals("GLOBAL10", updated.getVoucherCode());
    }

    @Test
    void deletePromotionBlockedWhenReferencedByBookingOrRedemption() {
        Promotion existing = new Promotion();
        existing.setPromotionId(5L);
        existing.setVoucherCode("USED20");

        when(promotionRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(promotionRepository.countAllBookingReferences(5L)).thenReturn(2L);
        when(promotionRepository.countRedemptionReferences(5L)).thenReturn(2L);
        when(promotionRepository.countVoucherRecoveryReferences(5L)).thenReturn(0L);

        assertThrows(IllegalStateException.class, () -> service.deletePromotion(5L));
        verify(promotionRepository, never()).delete(any());
    }

    @Test
    void filtersPromotionsByGlobalBranchCinemaAndSearch() {
        Cinema c1 = new Cinema();
        c1.setCinemaId(1L);
        c1.setCinemaName("BOX Cinema Ha Noi");

        Promotion global = new Promotion();
        global.setPromotionId(1L);
        global.setVoucherCode("BOXALL");
        global.setPromotionName("Global Sale");
        global.setStatus("ACTIVE");
        global.setPromotionSource("CAMPAIGN");

        Promotion branch = new Promotion();
        branch.setPromotionId(2L);
        branch.setVoucherCode("HN20");
        branch.setPromotionName("Hanoi Promo");
        branch.setCinema(c1);
        branch.setStatus("INACTIVE");
        branch.setPromotionSource("CAMPAIGN");

        when(promotionRepository.findAllWithCinemaOrderByPromotionIdDesc()).thenReturn(List.of(branch, global));

        assertEquals(1, service.getPromotions(null, "GLOBAL", "ALL", "ALL").size());
        assertEquals(1, service.getPromotions(null, "BRANCH", "ALL", "ALL").size());
        assertEquals(1, service.getPromotions(null, "1", "INACTIVE", "ALL").size());
        assertEquals(1, service.getPromotions("boxall", "ALL", "ACTIVE", "ALL").size());
    }

    private AdminPromotionRequestDto baseRequest(String type, BigDecimal value) {
        AdminPromotionRequestDto req = new AdminPromotionRequestDto();
        req.setPromotionName("Summer Campaign");
        req.setDescription("Valid for summer movies");
        req.setVoucherCode("summer30");
        req.setDiscountType(type);
        req.setDiscountValue(value);
        req.setMinOrderAmount(BigDecimal.ZERO);
        req.setStartAt(LocalDateTime.now().plusHours(1));
        req.setEndAt(LocalDateTime.now().plusDays(30));
        req.setStatus("ACTIVE");
        return req;
    }
}
