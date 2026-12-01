package com.boxcinema.manager.service.impl;

import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.PromotionRepository;
import com.boxcinema.manager.dto.ManagerPromotionRequestDto;
import com.boxcinema.manager.service.ManagerPromotionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class ManagerPromotionServiceImpl implements ManagerPromotionService {

    private final PromotionRepository promotionRepository;
    private final CinemaRepository cinemaRepository;

    public ManagerPromotionServiceImpl(PromotionRepository promotionRepository,
                                       CinemaRepository cinemaRepository) {
        this.promotionRepository = promotionRepository;
        this.cinemaRepository = cinemaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Promotion> getPromotionsByCinema(Long cinemaId, String status) {
        List<Promotion> list = promotionRepository.findByCinema_CinemaIdOrderByPromotionIdDesc(cinemaId);
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            list = list.stream()
                    .filter(p -> status.equalsIgnoreCase(p.getStatus()))
                    .collect(Collectors.toList());
        }
        return list;
    }

    @Override
    public Promotion createManagerPromotion(Long managerCinemaId, ManagerPromotionRequestDto request) {
        validateRequest(request, true, null);

        String code = request.getVoucherCode().trim().toUpperCase();
        if (promotionRepository.existsByVoucherCodeIgnoreCase(code)) {
            throw new IllegalArgumentException("Voucher code \"" + code + "\" already exists!");
        }

        Cinema cinema = cinemaRepository.findById(managerCinemaId)
                .orElseThrow(() -> new IllegalArgumentException("Cinema not found with ID: " + managerCinemaId));

        Promotion promotion = new Promotion();
        promotion.setCinema(cinema);
        applyFields(promotion, request, code);

        return promotionRepository.save(promotion);
    }

    @Override
    public Promotion updateManagerPromotion(Long managerCinemaId, Long promotionId, ManagerPromotionRequestDto request) {
        Promotion existing = promotionRepository.findById(promotionId)
                .orElseThrow(() -> new IllegalArgumentException("Voucher not found with ID: " + promotionId));

        if (existing.getCinema() == null || !existing.getCinema().getCinemaId().equals(managerCinemaId)) {
            throw new IllegalArgumentException("You are not authorized to edit vouchers belonging to other cinemas or global promotions!");
        }

        validateRequest(request, false, existing.getStartAt());

        String code = request.getVoucherCode().trim().toUpperCase();
        if (promotionRepository.existsByVoucherCodeIgnoreCaseAndPromotionIdNot(code, promotionId)) {
            throw new IllegalArgumentException("Voucher code \"" + code + "\" already exists!");
        }

        applyFields(existing, request, code);
        return promotionRepository.save(existing);
    }

    @Override
    public void deleteManagerPromotion(Long managerCinemaId, Long promotionId) {
        Promotion existing = promotionRepository.findById(promotionId)
                .orElseThrow(() -> new IllegalArgumentException("Voucher not found with ID: " + promotionId));

        if (existing.getCinema() == null || !existing.getCinema().getCinemaId().equals(managerCinemaId)) {
            throw new IllegalArgumentException("You are not authorized to delete vouchers belonging to other cinemas or global promotions!");
        }

        long usageCount = promotionRepository.countTotalUsage(promotionId);
        if (usageCount > 0) {
            throw new IllegalStateException("Cannot delete voucher \"" + existing.getVoucherCode() + "\" because it has already been used in " + usageCount + " booking(s)! Please change its status to INACTIVE instead.");
        }

        promotionRepository.delete(existing);
    }

    private void applyFields(Promotion p, ManagerPromotionRequestDto req, String normalizedCode) {
        p.setPromotionName(req.getPromotionName().trim());
        p.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        p.setVoucherCode(normalizedCode);

        String type = req.getDiscountType().trim().toUpperCase();
        p.setDiscountType(type);
        p.setDiscountValue(req.getDiscountValue());
        p.setMaxDiscount("PERCENT".equals(type) ? req.getMaxDiscount() : null);
        p.setMinOrderAmount(req.getMinOrderAmount() != null ? req.getMinOrderAmount() : BigDecimal.ZERO);
        p.setStartAt(req.getStartAt());
        p.setEndAt(req.getEndAt());
        p.setUsageLimit(req.getUsageLimit());
        p.setPerUserLimit(req.getPerUserLimit());
        p.setStatus(req.getStatus() != null && !req.getStatus().isBlank()
                ? req.getStatus().trim().toUpperCase()
                : "ACTIVE");
    }

    private static final BigDecimal MIN_VND_AMOUNT = new BigDecimal("1000");
    private static final Set<String> VALID_STATUSES = Set.of("ACTIVE", "INACTIVE");

    private void validateRequest(ManagerPromotionRequestDto req, boolean isCreate, LocalDateTime existingStartAt) {
        if (req == null) {
            throw new IllegalArgumentException("Voucher payload is required!");
        }
        if (req.getPromotionName() == null || req.getPromotionName().isBlank()) {
            throw new IllegalArgumentException("Please enter promotion name!");
        }
        if (req.getPromotionName().trim().length() > 150) {
            throw new IllegalArgumentException("Promotion name cannot exceed 150 characters!");
        }
        if (req.getVoucherCode() == null || req.getVoucherCode().isBlank()) {
            throw new IllegalArgumentException("Please enter voucher code!");
        }
        if (!req.getVoucherCode().trim().matches("^[A-Za-z0-9_-]{3,50}$")) {
            throw new IllegalArgumentException("Voucher code must be 3-50 alphanumeric characters, dashes, or underscores!");
        }
        if (req.getDiscountType() == null
                || (!"PERCENT".equalsIgnoreCase(req.getDiscountType()) && !"FIXED".equalsIgnoreCase(req.getDiscountType()))) {
            throw new IllegalArgumentException("Invalid discount type! Must be PERCENT or FIXED.");
        }
        boolean isPercent = "PERCENT".equalsIgnoreCase(req.getDiscountType());
        if (req.getDiscountValue() == null || req.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Discount value must be greater than 0!");
        }
        if (isPercent) {
            if (req.getDiscountValue().compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("Percentage discount cannot exceed 100%!");
            }
            if (req.getMaxDiscount() != null) {
                if (!isWholeNumber(req.getMaxDiscount())) {
                    throw new IllegalArgumentException("Maximum discount cap must be a whole VND amount!");
                }
                if (req.getMaxDiscount().compareTo(MIN_VND_AMOUNT) < 0) {
                    throw new IllegalArgumentException("Maximum discount cap must be at least 1,000 VND (or leave blank for no cap)!");
                }
            }
        } else {
            if (!isWholeNumber(req.getDiscountValue())) {
                throw new IllegalArgumentException("Fixed discount amount must be a whole VND amount!");
            }
            if (req.getDiscountValue().compareTo(MIN_VND_AMOUNT) < 0) {
                throw new IllegalArgumentException("Fixed discount amount must be at least 1,000 VND!");
            }
        }
        if (req.getMinOrderAmount() != null) {
            if (!isWholeNumber(req.getMinOrderAmount())) {
                throw new IllegalArgumentException("Minimum order amount must be a whole VND amount!");
            }
            if (req.getMinOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Minimum order amount cannot be negative!");
            }
            if (!isPercent && req.getMinOrderAmount().compareTo(BigDecimal.ZERO) > 0
                    && req.getDiscountValue().compareTo(req.getMinOrderAmount()) > 0) {
                throw new IllegalArgumentException("Fixed discount amount cannot exceed minimum order amount!");
            }
        }
        if (req.getUsageLimit() != null && req.getUsageLimit() < 1) {
            throw new IllegalArgumentException("Total usage limit must be at least 1 (or leave blank for Unlimited)!");
        }
        if (req.getPerUserLimit() != null && req.getPerUserLimit() < 1) {
            throw new IllegalArgumentException("Per-user limit must be at least 1 (or leave blank for Unlimited)!");
        }
        if (req.getUsageLimit() != null && req.getPerUserLimit() != null
                && req.getPerUserLimit() > req.getUsageLimit()) {
            throw new IllegalArgumentException("Per-user limit cannot exceed total usage limit!");
        }
        if (req.getStartAt() == null) {
            throw new IllegalArgumentException("Please select start date and time!");
        }
        if (req.getEndAt() == null) {
            throw new IllegalArgumentException("Please select end date and time!");
        }
        if (!req.getEndAt().isAfter(req.getStartAt())) {
            throw new IllegalArgumentException("End time must be after start time!");
        }
        LocalDateTime nowMinute = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        if (isCreate) {
            if (req.getStartAt().isBefore(nowMinute)) {
                throw new IllegalArgumentException("Start time cannot be in the past!");
            }
            if (!req.getEndAt().isAfter(nowMinute)) {
                throw new IllegalArgumentException("End time cannot be in the past!");
            }
        } else {
            if (existingStartAt == null || !existingStartAt.isBefore(nowMinute)) {
                if (req.getStartAt().isBefore(nowMinute)) {
                    throw new IllegalArgumentException("Start time cannot be in the past!");
                }
            } else if (req.getStartAt().isBefore(existingStartAt.truncatedTo(ChronoUnit.MINUTES))) {
                throw new IllegalArgumentException("Cannot move start time earlier into the past!");
            }
        }
        String effectiveStatus = (req.getStatus() == null || req.getStatus().isBlank())
                ? "ACTIVE"
                : req.getStatus().trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(effectiveStatus)) {
            throw new IllegalArgumentException("Invalid status! Must be ACTIVE or INACTIVE.");
        }
        if ("ACTIVE".equals(effectiveStatus) && !req.getEndAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("End time must be in the future for an ACTIVE voucher (or set status to INACTIVE)!");
        }
    }

    private boolean isWholeNumber(BigDecimal value) {
        return value != null && value.stripTrailingZeros().scale() <= 0;
    }
}
