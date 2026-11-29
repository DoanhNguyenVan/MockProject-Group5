package com.boxcinema.manager.service;

import com.boxcinema.common.entity.Promotion;
import com.boxcinema.manager.dto.ManagerPromotionRequestDto;

import java.util.List;

public interface ManagerPromotionService {
    List<Promotion> getPromotionsByCinema(Long cinemaId, String status);

    Promotion createManagerPromotion(Long managerCinemaId, ManagerPromotionRequestDto request);

    Promotion updateManagerPromotion(Long managerCinemaId, Long promotionId, ManagerPromotionRequestDto request);

    void deleteManagerPromotion(Long managerCinemaId, Long promotionId);
}
