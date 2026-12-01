package com.boxcinema.admin.service.impl;

import com.boxcinema.admin.dto.AdminPromotionRequestDto;
import com.boxcinema.admin.service.AdminPromotionService;
import com.boxcinema.common.entity.Cinema;
import com.boxcinema.common.entity.Promotion;
import com.boxcinema.common.repository.CinemaRepository;
import com.boxcinema.common.repository.PromotionRepository;
import org.springframework.data.domain.Sort;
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
public class AdminPromotionServiceImpl implements AdminPromotionService {

    private static final Set<String> VALID_SCOPES = Set.of("ALL", "TICKET", "FOOD_AND_COMBO");
    private static final Set<String> VALID_STATUSES = Set.of("ACTIVE", "INACTIVE");

    private final PromotionRepository promotionRepository;
    private final CinemaRepository cinemaRepository;

    public AdminPromotionServiceImpl(PromotionRepository promotionRepository,
                                     CinemaRepository cinemaRepository) {
        this.promotionRepository = promotionRepository;
        this.cinemaRepository = cinemaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Promotion> getAllPromotions() {
        return promotionRepository.findAllWithCinemaOrderByPromotionIdDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Promotion> getPromotions(String search, String cinemaScope, String status, String source) {
        List<Promotion> list = promotionRepository.findAllWithCinemaOrderByPromotionIdDesc();

        if (cinemaScope != null && !cinemaScope.isBlank() && !"ALL".equalsIgnoreCase(cinemaScope)) {
            if ("GLOBAL".equalsIgnoreCase(cinemaScope)) {
                list = list.stream()
                        .filter(p -> p.getCinema() == null)
                        .collect(Collectors.toList());
            } else if ("BRANCH".equalsIgnoreCase(cinemaScope)) {
                list = list.stream()
                        .filter(p -> p.getCinema() != null)
                        .collect(Collectors.toList());
            } else {
                try {
                    Long targetCinemaId = Long.parseLong(cinemaScope.trim());
                    list = list.stream()
                            .filter(p -> p.getCinema() != null && targetCinemaId.equals(p.getCinema().getCinemaId()))
                            .collect(Collectors.toList());
                } catch (NumberFormatException ignored) {
                    // Ignore malformed scope param and fall through
                }
            }
        }

        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
            list = list.stream()
                    .filter(p -> normalizedStatus.equalsIgnoreCase(p.getStatus()))
                    .collect(Collectors.toList());
        }

        if (source != null && !source.isBlank() && !"ALL".equalsIgnoreCase(source)) {
            String normalizedSource = source.trim().toUpperCase(Locale.ROOT);
            list = list.stream()
                    .filter(p -> {
                        String promoSource = p.getPromotionSource() != null
                                ? p.getPromotionSource().trim().toUpperCase(Locale.ROOT)
                                : "CAMPAIGN";
                        return normalizedSource.equals(promoSource);
                    })
                    .collect(Collectors.toList());
        }

        if (search != null && !search.isBlank()) {
            String q = search.trim().toLowerCase(Locale.ROOT);
            list = list.stream()
                    .filter(p -> containsIgnoreCase(p.getVoucherCode(), q)
                            || containsIgnoreCase(p.getPromotionName(), q)
                            || containsIgnoreCase(p.getDescription(), q)
                            || containsIgnoreCase(p.getTargetEmail(), q)
                            || (p.getCinema() != null && containsIgnoreCase(p.getCinema().getCinemaName(), q))
                            || (p.getCinema() == null && ("all cinemas".contains(q) || "global".contains(q) || "toan he thong".contains(q))))
                    .collect(Collectors.toList());
        }

        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cinema> getAllCinemas() {
        return cinemaRepository.findAll(Sort.by(Sort.Direction.ASC, "cinemaName"));
    }

    @Override
    public Promotion createPromotion(AdminPromotionRequestDto request) {
        validateRequest(request, true, null);

        String code = request.getVoucherCode().trim().toUpperCase(Locale.ROOT);
        if (promotionRepository.existsByVoucherCodeIgnoreCase(code)) {
            throw new IllegalArgumentException("Voucher code \"" + code + "\" already exists!");
        }

        Promotion promotion = new Promotion();
        promotion.setCinema(resolveCinema(request.getCinemaId()));
        promotion.setPublic(true);
        promotion.setPromotionSource("CAMPAIGN");
        applyFields(promotion, request, code);

        return promotionRepository.save(promotion);
    }

    @Override
    public Promotion updatePromotion(Long promotionId, AdminPromotionRequestDto request) {
        Promotion existing = promotionRepository.findById(promotionId)
                .orElseThrow(() -> new IllegalArgumentException("Voucher not found with ID: " + promotionId));

        validateRequest(request, false, existing.getStartAt());

        String code = request.getVoucherCode().trim().toUpperCase(Locale.ROOT);
        if (promotionRepository.existsByVoucherCodeIgnoreCaseAndPromotionIdNot(code, promotionId)) {
            throw new IllegalArgumentException("Voucher code \"" + code + "\" already exists!");
        }

        existing.setCinema(resolveCinema(request.getCinemaId()));
        applyFields(existing, request, code);

        return promotionRepository.save(existing);
    }

    @Override
    public Promotion togglePromotionStatus(Long promotionId) {
        Promotion existing = promotionRepository.findById(promotionId)
                .orElseThrow(() -> new IllegalArgumentException("Voucher not found with ID: " + promotionId));

        String nextStatus = "ACTIVE".equalsIgnoreCase(existing.getStatus()) ? "INACTIVE" : "ACTIVE";
        existing.setStatus(nextStatus);
        return promotionRepository.save(existing);
    }

    @Override
    public void deletePromotion(Long promotionId) {
        Promotion existing = promotionRepository.findById(promotionId)
                .orElseThrow(() -> new IllegalArgumentException("Voucher not found with ID: " + promotionId));

        long bookingRefs = promotionRepository.countAllBookingReferences(promotionId);
        long redemptionRefs = promotionRepository.countRedemptionReferences(promotionId);
        long recoveryRefs = promotionRepository.countVoucherRecoveryReferences(promotionId);

        if (bookingRefs > 0 || redemptionRefs > 0 || recoveryRefs > 0) {
            throw new IllegalStateException(
                    "Cannot delete voucher \"" + existing.getVoucherCode()
                            + "\" because it is already referenced by existing bookings or voucher history ("
                            + Math.max(bookingRefs, redemptionRefs)
                            + " record(s)). Please switch its status to INACTIVE instead.");
        }

        promotionRepository.delete(existing);
    }

    private Cinema resolveCinema(Long cinemaId) {
        if (cinemaId == null) {
            return null; // System-wide (All Cinemas)
        }
        return cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new IllegalArgumentException("Selected cinema not found (ID: " + cinemaId + ")."));
    }

    private void applyFields(Promotion p, AdminPromotionRequestDto req, String normalizedCode) {
        p.setPromotionName(req.getPromotionName().trim());
        String desc = req.getDescription() != null ? req.getDescription().trim() : null;
        p.setDescription(desc != null && !desc.isEmpty() ? desc : null);
        p.setVoucherCode(normalizedCode);

        String scope = req.getApplicableScope() != null && !req.getApplicableScope().isBlank()
                ? req.getApplicableScope().trim().toUpperCase(Locale.ROOT)
                : "ALL";
        p.setApplicableScope(VALID_SCOPES.contains(scope) ? scope : "ALL");

        String type = req.getDiscountType().trim().toUpperCase(Locale.ROOT);
        p.setDiscountType(type);
        p.setDiscountValue(req.getDiscountValue());
        p.setMaxDiscount("PERCENT".equals(type) ? req.getMaxDiscount() : null);
        p.setMinOrderAmount(req.getMinOrderAmount() != null ? req.getMinOrderAmount() : BigDecimal.ZERO);
        p.setStartAt(req.getStartAt());
        p.setEndAt(req.getEndAt());
        p.setUsageLimit(req.getUsageLimit());
        p.setPerUserLimit(req.getPerUserLimit());

        String normalizedStatus = req.getStatus() != null && !req.getStatus().isBlank()
                ? req.getStatus().trim().toUpperCase(Locale.ROOT)
                : "ACTIVE";
        p.setStatus(VALID_STATUSES.contains(normalizedStatus) ? normalizedStatus : "ACTIVE");
    }

    private static final BigDecimal MIN_VND_AMOUNT = new BigDecimal("1000");

    private void validateRequest(AdminPromotionRequestDto req, boolean isCreate, LocalDateTime existingStartAt) {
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
        if (req.getApplicableScope() != null && !req.getApplicableScope().isBlank()
                && !VALID_SCOPES.contains(req.getApplicableScope().trim().toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Invalid applicable scope! Must be ALL, TICKET, or FOOD_AND_COMBO.");
        }
    }

    private boolean isWholeNumber(BigDecimal value) {
        return value != null && value.stripTrailingZeros().scale() <= 0;
    }

    private boolean containsIgnoreCase(String value, String queryLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(queryLower);
    }
}
