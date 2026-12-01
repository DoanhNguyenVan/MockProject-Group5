package com.boxcinema.manager.service;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.PromotionRepository;
import com.boxcinema.manager.dto.ManagerPromotionRequestDto;
import com.boxcinema.manager.service.impl.ManagerPromotionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ManagerPromotionServiceTest {

    @Mock
    private PromotionRepository promotionRepository;

    @Mock
    private CinemaRepository cinemaRepository;

    @InjectMocks
    private ManagerPromotionServiceImpl managerPromotionService;

    private Cinema cinemaHanoi;
    private Cinema cinemaHcm;

    @BeforeEach
    void setUp() {
        cinemaHanoi = new Cinema("BOX Cinema Hà Nội", "123 Phố Huế", "Hà Nội", "0241111111", "hanoi@boxcinema.vn");
        cinemaHanoi.setCinemaId(1L);

        cinemaHcm = new Cinema("BOX Cinema TP.HCM", "456 Nguyễn Huệ", "TP.HCM", "0282222222", "hcm@boxcinema.vn");
        cinemaHcm.setCinemaId(2L);
    }

    @Test
    void createManagerPromotion_success() {
        ManagerPromotionRequestDto req = buildValidRequest("HANOI20");

        when(promotionRepository.existsByVoucherCodeIgnoreCase("HANOI20")).thenReturn(false);
        when(cinemaRepository.findById(1L)).thenReturn(Optional.of(cinemaHanoi));
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(inv -> inv.getArgument(0));

        Promotion saved = managerPromotionService.createManagerPromotion(1L, req);

        assertNotNull(saved);
        assertEquals("HANOI20", saved.getVoucherCode());
        assertEquals(cinemaHanoi, saved.getCinema());
        verify(promotionRepository, times(1)).save(any(Promotion.class));
    }

    @Test
    void createManagerPromotion_throwsWhenDuplicateCode() {
        ManagerPromotionRequestDto req = buildValidRequest("HANOI20");
        when(promotionRepository.existsByVoucherCodeIgnoreCase("HANOI20")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                managerPromotionService.createManagerPromotion(1L, req)
        );
        assertTrue(ex.getMessage().contains("already exists"));
        verify(promotionRepository, never()).save(any());
    }

    @Test
    void updateManagerPromotion_throwsWhenOtherCinema() {
        Promotion hcmPromo = new Promotion();
        hcmPromo.setPromotionId(50L);
        hcmPromo.setVoucherCode("HCM10");
        hcmPromo.setCinema(cinemaHcm);

        when(promotionRepository.findById(50L)).thenReturn(Optional.of(hcmPromo));

        ManagerPromotionRequestDto req = buildValidRequest("HCM10");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                managerPromotionService.updateManagerPromotion(1L, 50L, req)
        );
        assertTrue(ex.getMessage().contains("not authorized"));
    }

    @Test
    void deleteManagerPromotion_throwsWhenUsedInBookings() {
        Promotion hanoiPromo = new Promotion();
        hanoiPromo.setPromotionId(10L);
        hanoiPromo.setVoucherCode("HN20");
        hanoiPromo.setCinema(cinemaHanoi);

        when(promotionRepository.findById(10L)).thenReturn(Optional.of(hanoiPromo));
        when(promotionRepository.countTotalUsage(10L)).thenReturn(3L);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                managerPromotionService.deleteManagerPromotion(1L, 10L)
        );
        assertTrue(ex.getMessage().contains("already been used"));
        verify(promotionRepository, never()).delete(any());
    }

    @Test
    void createManagerPromotion_rejectsInvalidLimitsPastEndAndFixedOverMinOrder() {
        ManagerPromotionRequestDto badLimits = buildValidRequest("HANOI_LIM");
        badLimits.setUsageLimit(1);
        badLimits.setPerUserLimit(6);
        assertThrows(IllegalArgumentException.class, () -> managerPromotionService.createManagerPromotion(1L, badLimits));

        ManagerPromotionRequestDto pastStart = buildValidRequest("HANOI_PAST_START");
        pastStart.setStartAt(LocalDateTime.now().minusDays(2));
        pastStart.setEndAt(LocalDateTime.now().plusDays(5));
        pastStart.setStatus("INACTIVE");
        assertThrows(IllegalArgumentException.class, () -> managerPromotionService.createManagerPromotion(1L, pastStart));

        ManagerPromotionRequestDto pastEnd = buildValidRequest("HANOI_PAST");
        pastEnd.setStartAt(LocalDateTime.now().minusDays(3));
        pastEnd.setEndAt(LocalDateTime.now().minusDays(1));
        pastEnd.setStatus("ACTIVE");
        assertThrows(IllegalArgumentException.class, () -> managerPromotionService.createManagerPromotion(1L, pastEnd));

        ManagerPromotionRequestDto fixedOverMin = buildValidRequest("HANOI_FIX");
        fixedOverMin.setDiscountType("FIXED");
        fixedOverMin.setDiscountValue(new BigDecimal("50000"));
        fixedOverMin.setMinOrderAmount(new BigDecimal("19000"));
        assertThrows(IllegalArgumentException.class, () -> managerPromotionService.createManagerPromotion(1L, fixedOverMin));

        ManagerPromotionRequestDto zeroCap = buildValidRequest("HANOI_CAP");
        zeroCap.setMaxDiscount(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> managerPromotionService.createManagerPromotion(1L, zeroCap));
    }

    private ManagerPromotionRequestDto buildValidRequest(String code) {
        ManagerPromotionRequestDto req = new ManagerPromotionRequestDto();
        req.setPromotionName("Hanoi Promo");
        req.setVoucherCode(code);
        req.setDiscountType("PERCENT");
        req.setDiscountValue(new BigDecimal("20"));
        req.setMaxDiscount(new BigDecimal("50000"));
        req.setMinOrderAmount(new BigDecimal("100000"));
        req.setStartAt(LocalDateTime.now());
        req.setEndAt(LocalDateTime.now().plusDays(7));
        req.setStatus("ACTIVE");
        return req;
    }
}
