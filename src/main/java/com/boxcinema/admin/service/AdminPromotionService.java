package com.boxcinema.admin.service;

import com.boxcinema.admin.dto.AdminPromotionRequestDto;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;

import java.util.List;

public interface AdminPromotionService {

    List<Promotion> getAllPromotions();

    List<Promotion> getPromotions(String search, String cinemaScope, String status, String source);

    List<Cinema> getAllCinemas();

    Promotion createPromotion(AdminPromotionRequestDto request);

    Promotion updatePromotion(Long promotionId, AdminPromotionRequestDto request);

    Promotion togglePromotionStatus(Long promotionId);

    void deletePromotion(Long promotionId);
}
