-- =============================================================================
-- BOX Cinema - Complete Database Initialization Script (MySQL 8 & TiDB Cloud)
-- =============================================================================
-- Includes all 67 tables (full schema parity with Spring Boot JPA entities)
-- plus initial seed data and default refund/F&B governance configurations.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS box_cinema
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE box_cinema;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =============================================================================
-- SECTION 1: COMPLETE SCHEMA (67 TABLES)
-- =============================================================================

-- Table: cinemas
CREATE TABLE IF NOT EXISTS `cinemas` (
  `cinema_id` bigint NOT NULL AUTO_INCREMENT,
  `cinema_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `city` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`cinema_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: users
CREATE TABLE IF NOT EXISTS `users` (
  `user_id` bigint NOT NULL AUTO_INCREMENT,
  `full_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `google_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `cinema_id` bigint DEFAULT NULL,
  `account_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `last_login_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `avatar_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `email` (`email`),
  UNIQUE KEY `phone` (`phone`),
  UNIQUE KEY `google_id` (`google_id`),
  KEY `fk_users_cinema` (`cinema_id`),
  CONSTRAINT `fk_users_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: promotions
CREATE TABLE IF NOT EXISTS `promotions` (
  `promotion_id` bigint NOT NULL AUTO_INCREMENT,
  `promotion_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `voucher_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `discount_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `discount_value` decimal(12,2) NOT NULL,
  `max_discount` decimal(12,2) DEFAULT NULL,
  `min_order_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `applicable_scope` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ALL',
  `start_at` datetime NOT NULL,
  `end_at` datetime NOT NULL,
  `usage_limit` int DEFAULT NULL,
  `usage_count` int NOT NULL DEFAULT '0',
  `per_user_limit` int DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `is_public` tinyint(1) NOT NULL DEFAULT '1',
  `promotion_source` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'CAMPAIGN',
  `target_user_id` bigint DEFAULT NULL,
  `target_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cinema_id` bigint DEFAULT NULL,
  PRIMARY KEY (`promotion_id`),
  UNIQUE KEY `voucher_code` (`voucher_code`),
  KEY `fk_promotions_target_user` (`target_user_id`),
  CONSTRAINT `fk_promotions_target_user` FOREIGN KEY (`target_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: movies
CREATE TABLE IF NOT EXISTS `movies` (
  `movie_id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `synopsis` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `duration_minutes` smallint NOT NULL,
  `age_rating` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `language` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `release_date` date NOT NULL,
  `end_date` date DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NOW_SHOWING',
  `poster_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `banner_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `trailer_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`movie_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: rooms
CREATE TABLE IF NOT EXISTS `rooms` (
  `room_id` bigint NOT NULL AUTO_INCREMENT,
  `cinema_id` bigint NOT NULL,
  `room_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `room_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`room_id`),
  KEY `fk_rooms_cinema` (`cinema_id`),
  CONSTRAINT `fk_rooms_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: showtimes
CREATE TABLE IF NOT EXISTS `showtimes` (
  `showtime_id` bigint NOT NULL AUTO_INCREMENT,
  `movie_id` bigint NOT NULL,
  `room_id` bigint NOT NULL,
  `start_at` datetime NOT NULL,
  `end_at` datetime NOT NULL,
  `base_price` decimal(12,2) NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`showtime_id`),
  KEY `fk_showtimes_movie` (`movie_id`),
  KEY `idx_showtimes_schedule` (`room_id`,`start_at`,`end_at`,`status`),
  CONSTRAINT `fk_showtimes_movie` FOREIGN KEY (`movie_id`) REFERENCES `movies` (`movie_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_showtimes_room` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`room_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: bookings
CREATE TABLE IF NOT EXISTS `bookings` (
  `booking_id` bigint NOT NULL AUTO_INCREMENT,
  `booking_code` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint DEFAULT NULL,
  `showtime_id` bigint DEFAULT NULL,
  `cinema_id` bigint DEFAULT NULL,
  `sold_by_staff_id` bigint DEFAULT NULL,
  `promotion_id` bigint DEFAULT NULL,
  `voucher_code_snapshot` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `promotion_discount_type_snapshot` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `promotion_discount_value_snapshot` decimal(12,2) DEFAULT NULL,
  `promotion_max_discount_snapshot` decimal(12,2) DEFAULT NULL,
  `promotion_end_at_snapshot` datetime DEFAULT NULL,
  `snapshot_review_required` tinyint(1) NOT NULL DEFAULT '0',
  `booking_channel` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `order_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'TICKET_ONLY',
  `guest_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `guest_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `guest_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `ticket_subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `food_subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `discount_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `service_fee` decimal(12,2) NOT NULL DEFAULT '0.00',
  `total_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `booking_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'HOLDING',
  `payment_deadline` datetime DEFAULT NULL,
  `confirmed_at` datetime DEFAULT NULL,
  `booked_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `expires_at` datetime DEFAULT NULL,
  `cancelled_at` datetime DEFAULT NULL,
  PRIMARY KEY (`booking_id`),
  UNIQUE KEY `booking_code` (`booking_code`),
  KEY `fk_bookings_showtime` (`showtime_id`),
  KEY `fk_bookings_promotion` (`promotion_id`),
  KEY `idx_bookings_user_showtime` (`user_id`,`showtime_id`,`booking_status`,`booked_at`),
  KEY `idx_bookings_staff_pos` (`sold_by_staff_id`,`booked_at`),
  KEY `fk_bookings_cinema` (`cinema_id`),
  CONSTRAINT `fk_bookings_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_bookings_promotion` FOREIGN KEY (`promotion_id`) REFERENCES `promotions` (`promotion_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_bookings_showtime` FOREIGN KEY (`showtime_id`) REFERENCES `showtimes` (`showtime_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_bookings_staff` FOREIGN KEY (`sold_by_staff_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_bookings_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: booking_checkin
CREATE TABLE IF NOT EXISTS `booking_checkin` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `staff_id` bigint DEFAULT NULL,
  `checked_in_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `result` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SUCCESS',
  PRIMARY KEY (`id`),
  UNIQUE KEY `booking_id` (`booking_id`),
  KEY `fk_checkin_staff` (`staff_id`),
  CONSTRAINT `fk_checkin_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_checkin_staff` FOREIGN KEY (`staff_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_combo
CREATE TABLE IF NOT EXISTS `food_combo` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `price` decimal(12,2) NOT NULL,
  `image_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `is_available` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_category
CREATE TABLE IF NOT EXISTS `food_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_item
CREATE TABLE IF NOT EXISTS `food_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `price` decimal(12,2) NOT NULL,
  `image_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `is_available` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_food_item_category` (`category_id`),
  CONSTRAINT `fk_food_item_category` FOREIGN KEY (`category_id`) REFERENCES `food_category` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: booking_food_item
CREATE TABLE IF NOT EXISTS `booking_food_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `item_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `food_item_id` bigint DEFAULT NULL,
  `variant_id` bigint DEFAULT NULL,
  `combo_id` bigint DEFAULT NULL,
  `product_name_snapshot` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `variant_name_snapshot` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantity` int NOT NULL,
  `unit_price_snapshot` decimal(12,2) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  `discount_allocated` decimal(12,2) NOT NULL DEFAULT '0.00',
  `net_paid_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `delivered_quantity` int NOT NULL DEFAULT '0',
  `refunded_quantity` int NOT NULL DEFAULT '0',
  `replacement_accepted_quantity` int NOT NULL DEFAULT '0',
  `delivery_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  PRIMARY KEY (`id`),
  KEY `fk_bfi_booking` (`booking_id`),
  KEY `fk_bfi_food_item` (`food_item_id`),
  KEY `fk_bfi_combo` (`combo_id`),
  CONSTRAINT `fk_bfi_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_bfi_combo` FOREIGN KEY (`combo_id`) REFERENCES `food_combo` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_bfi_food_item` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_variant
CREATE TABLE IF NOT EXISTS `food_variant` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `food_item_id` bigint NOT NULL,
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `price` decimal(12,2) NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`id`),
  KEY `fk_food_variant_item` (`food_item_id`),
  CONSTRAINT `fk_food_variant_item` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_combo_item
CREATE TABLE IF NOT EXISTS `food_combo_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `combo_id` bigint NOT NULL,
  `food_item_id` bigint NOT NULL,
  `variant_id` bigint DEFAULT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  KEY `fk_combo_item_combo` (`combo_id`),
  KEY `fk_combo_item_food` (`food_item_id`),
  KEY `fk_combo_item_variant` (`variant_id`),
  CONSTRAINT `fk_combo_item_combo` FOREIGN KEY (`combo_id`) REFERENCES `food_combo` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_combo_item_food` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_combo_item_variant` FOREIGN KEY (`variant_id`) REFERENCES `food_variant` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: booking_food_item_component
CREATE TABLE IF NOT EXISTS `booking_food_item_component` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_food_item_id` bigint NOT NULL,
  `booking_id` bigint NOT NULL,
  `food_item_id` bigint DEFAULT NULL,
  `variant_id` bigint DEFAULT NULL,
  `food_combo_item_id` bigint DEFAULT NULL,
  `component_name_snapshot` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `variant_name_snapshot` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantity_per_combo` int NOT NULL DEFAULT '1',
  `total_quantity` int NOT NULL,
  `catalog_unit_price_snapshot` decimal(12,2) NOT NULL DEFAULT '0.00',
  `allocated_unit_price` decimal(12,2) NOT NULL DEFAULT '0.00',
  `allocated_subtotal` decimal(12,2) NOT NULL DEFAULT '0.00',
  `discount_allocated` decimal(12,2) NOT NULL DEFAULT '0.00',
  `net_paid_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `delivered_quantity` int NOT NULL DEFAULT '0',
  `refunded_quantity` int NOT NULL DEFAULT '0',
  `replacement_accepted_quantity` int NOT NULL DEFAULT '0',
  `delivery_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_bfic_food_item` (`food_item_id`),
  KEY `fk_bfic_variant` (`variant_id`),
  KEY `fk_bfic_combo_item` (`food_combo_item_id`),
  KEY `idx_bfic_bfi` (`booking_food_item_id`),
  KEY `idx_bfic_booking` (`booking_id`),
  CONSTRAINT `fk_bfic_bfi` FOREIGN KEY (`booking_food_item_id`) REFERENCES `booking_food_item` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_bfic_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_bfic_combo_item` FOREIGN KEY (`food_combo_item_id`) REFERENCES `food_combo_item` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_bfic_food_item` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_bfic_variant` FOREIGN KEY (`variant_id`) REFERENCES `food_variant` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: products
CREATE TABLE IF NOT EXISTS `products` (
  `product_id` bigint NOT NULL AUTO_INCREMENT,
  `product_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `product_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `current_price` decimal(12,2) NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: booking_items
CREATE TABLE IF NOT EXISTS `booking_items` (
  `booking_item_id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  `quantity` int NOT NULL,
  `unit_price` decimal(12,2) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  PRIMARY KEY (`booking_item_id`),
  KEY `fk_booking_items_booking` (`booking_id`),
  KEY `fk_booking_items_product` (`product_id`),
  CONSTRAINT `fk_booking_items_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_booking_items_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: booking_qr
CREATE TABLE IF NOT EXISTS `booking_qr` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `token_hash` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `token_encrypted` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` datetime DEFAULT NULL,
  `used_at` datetime DEFAULT NULL,
  `revoked_at` datetime DEFAULT NULL,
  `ticket_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `qr_image_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `booking_id` (`booking_id`),
  UNIQUE KEY `token_hash` (`token_hash`),
  CONSTRAINT `fk_booking_qr_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: seat_types
CREATE TABLE IF NOT EXISTS `seat_types` (
  `seat_type_id` bigint NOT NULL AUTO_INCREMENT,
  `type_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `price_surcharge` decimal(12,2) NOT NULL DEFAULT '0.00',
  `shape_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'standard',
  PRIMARY KEY (`seat_type_id`),
  UNIQUE KEY `type_name` (`type_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: seats
CREATE TABLE IF NOT EXISTS `seats` (
  `seat_id` bigint NOT NULL AUTO_INCREMENT,
  `room_id` bigint NOT NULL,
  `seat_type_id` bigint NOT NULL,
  `seat_row` varchar(5) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `seat_number` smallint NOT NULL,
  `pair_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`seat_id`),
  UNIQUE KEY `uk_seats_room_row_number` (`room_id`,`seat_row`,`seat_number`),
  KEY `fk_seats_type` (`seat_type_id`),
  CONSTRAINT `fk_seats_room` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`room_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_seats_type` FOREIGN KEY (`seat_type_id`) REFERENCES `seat_types` (`seat_type_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: showtime_seats
CREATE TABLE IF NOT EXISTS `showtime_seats` (
  `showtime_seat_id` bigint NOT NULL AUTO_INCREMENT,
  `showtime_id` bigint NOT NULL,
  `seat_id` bigint NOT NULL,
  `seat_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'AVAILABLE',
  `hold_token_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `held_by_user_id` bigint DEFAULT NULL,
  `hold_session_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `hold_expires_at` datetime DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`showtime_seat_id`),
  UNIQUE KEY `uk_showtime_seat` (`showtime_id`,`seat_id`),
  KEY `fk_showtime_seats_seat` (`seat_id`),
  KEY `fk_showtime_seats_user` (`held_by_user_id`),
  KEY `idx_showtime_seats_lookup` (`showtime_id`,`seat_status`,`hold_expires_at`),
  CONSTRAINT `fk_showtime_seats_seat` FOREIGN KEY (`seat_id`) REFERENCES `seats` (`seat_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_showtime_seats_showtime` FOREIGN KEY (`showtime_id`) REFERENCES `showtimes` (`showtime_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_showtime_seats_user` FOREIGN KEY (`held_by_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: booking_seats
CREATE TABLE IF NOT EXISTS `booking_seats` (
  `booking_seat_id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `showtime_seat_id` bigint NOT NULL,
  `unit_price` decimal(12,2) NOT NULL,
  `gross_price` decimal(12,2) NOT NULL DEFAULT '0.00',
  `discount_allocated` decimal(12,2) NOT NULL DEFAULT '0.00',
  `net_paid_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `seat_label_snapshot` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'HOLDING',
  `active_seat_key` bigint DEFAULT NULL,
  PRIMARY KEY (`booking_seat_id`),
  UNIQUE KEY `active_seat_key` (`active_seat_key`),
  KEY `fk_booking_seats_booking` (`booking_id`),
  KEY `idx_booking_seats_seat` (`showtime_seat_id`,`status`),
  CONSTRAINT `fk_booking_seats_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_booking_seats_showtime_seat` FOREIGN KEY (`showtime_seat_id`) REFERENCES `showtime_seats` (`showtime_seat_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: customer_bank_accounts
CREATE TABLE IF NOT EXISTS `customer_bank_accounts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `bank_bin` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `bank_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `account_number_encrypted` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `account_number_masked` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `account_number_hash` char(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `account_holder_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_default` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cba_user_bin_hash` (`user_id`,`bank_bin`,`account_number_hash`),
  KEY `idx_cba_user_default` (`user_id`,`is_default`,`updated_at`),
  CONSTRAINT `fk_cba_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: incident_reports
CREATE TABLE IF NOT EXISTS `incident_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `incident_code` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `cinema_id` bigint NOT NULL,
  `showtime_id` bigint DEFAULT NULL,
  `room_id` bigint DEFAULT NULL,
  `booking_id` bigint DEFAULT NULL,
  `booking_food_item_id` bigint DEFAULT NULL,
  `booking_food_item_component_id` bigint DEFAULT NULL,
  `incident_group` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `incident_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `severity` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `evidence_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `affected_quantity` int DEFAULT NULL,
  `occurred_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `customer_notified_at` datetime DEFAULT NULL,
  `reported_by_staff_id` bigint NOT NULL,
  `status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING_VERIFICATION',
  `manager_verified_by` bigint DEFAULT NULL,
  `manager_decision` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `manager_note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `manager_decided_at` datetime DEFAULT NULL,
  `appealed_at` datetime DEFAULT NULL,
  `appealed_by` bigint DEFAULT NULL,
  `appeal_reason` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `admin_resolved_by` bigint DEFAULT NULL,
  `admin_decision` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `admin_note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `admin_resolved_at` datetime DEFAULT NULL,
  `final_conclusion` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `updated_by` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `cause_classification` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `affected_product_label` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `implicated_staff_user_id` bigint DEFAULT NULL,
  `implicated_staff_name_snapshot` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `implicated_staff_role_snapshot` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shift_info` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pos_transaction_ref` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `order_created_at_snapshot` datetime DEFAULT NULL,
  `preparation_time_snapshot` datetime DEFAULT NULL,
  `delivery_time_snapshot` datetime DEFAULT NULL,
  `staff_explanation` text COLLATE utf8mb4_unicode_ci,
  `staff_explanation_requested_at` datetime DEFAULT NULL,
  `staff_explanation_submitted_at` datetime DEFAULT NULL,
  `witness_info` text COLLATE utf8mb4_unicode_ci,
  `manager_findings` text COLLATE utf8mb4_unicode_ci,
  `compensation_decision` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `linked_refund_request_id` bigint DEFAULT NULL,
  `missing_evidence_notes` text COLLATE utf8mb4_unicode_ci,
  `hr_accountability_status` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `discovered_at` datetime DEFAULT NULL,
  `confirmed_at` datetime DEFAULT NULL,
  `confirmed_by_user_id` bigint DEFAULT NULL,
  `customer_facing_explanation` text COLLATE utf8mb4_unicode_ci,
  `responsible_department` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `mass_incident_lifecycle_status` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `first_notice_sent_at` datetime DEFAULT NULL,
  `notice_minutes_before_showtime` int DEFAULT NULL,
  `internal_waste_cost_vnd` decimal(12,2) NOT NULL DEFAULT '0.00',
  PRIMARY KEY (`id`),
  UNIQUE KEY `incident_code` (`incident_code`),
  KEY `fk_ir_room` (`room_id`),
  KEY `fk_ir_bfi` (`booking_food_item_id`),
  KEY `fk_ir_bfic` (`booking_food_item_component_id`),
  KEY `fk_ir_reporter` (`reported_by_staff_id`),
  KEY `fk_ir_mgr` (`manager_verified_by`),
  KEY `fk_ir_appealer` (`appealed_by`),
  KEY `fk_ir_admin` (`admin_resolved_by`),
  KEY `idx_ir_cinema_status` (`cinema_id`,`status`,`created_at`),
  KEY `idx_ir_showtime_status` (`showtime_id`,`status`),
  KEY `idx_ir_booking` (`booking_id`),
  KEY `fk_ir_updated_by` (`updated_by`),
  KEY `idx_ir_mass_lifecycle` (`mass_incident_lifecycle_status`,`cinema_id`),
  CONSTRAINT `fk_ir_admin` FOREIGN KEY (`admin_resolved_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_appealer` FOREIGN KEY (`appealed_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_bfi` FOREIGN KEY (`booking_food_item_id`) REFERENCES `booking_food_item` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_bfic` FOREIGN KEY (`booking_food_item_component_id`) REFERENCES `booking_food_item_component` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_ir_mgr` FOREIGN KEY (`manager_verified_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_reporter` FOREIGN KEY (`reported_by_staff_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_ir_room` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`room_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_showtime` FOREIGN KEY (`showtime_id`) REFERENCES `showtimes` (`showtime_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ir_updated_by` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_requests
CREATE TABLE IF NOT EXISTS `refund_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `request_code` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `booking_id` bigint NOT NULL,
  `cinema_id` bigint NOT NULL,
  `customer_user_id` bigint DEFAULT NULL,
  `customer_name` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `customer_phone` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `purchase_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `submitted_order_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `incident_report_id` bigint DEFAULT NULL,
  `reason_category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `evidence_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `to_bin` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `to_bank_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `to_account_number_encrypted` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `to_account_number_masked` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `to_account_number_hash` char(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `account_holder_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bank_note` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `saved_bank_account_id` bigint DEFAULT NULL,
  `requested_cash_total` decimal(12,2) NOT NULL DEFAULT '0.00',
  `approved_cash_total` decimal(12,2) NOT NULL DEFAULT '0.00',
  `approved_voucher_total` decimal(12,2) NOT NULL DEFAULT '0.00',
  `request_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING_REVIEW',
  `payout_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NOT_REQUIRED',
  `voucher_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NOT_REQUIRED',
  `workflow_status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'REQUESTED',
  `refund_method` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BANK_PAYOUT',
  `original_payment_id` bigint DEFAULT NULL,
  `original_payment_ref` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `refund_deadline_at` datetime DEFAULT NULL,
  `deadline_basis` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `deadline_exceeded` tinyint(1) NOT NULL DEFAULT '0',
  `deadline_exception_by` bigint DEFAULT NULL,
  `deadline_exception_reason` text COLLATE utf8mb4_unicode_ci,
  `deadline_exception_at` datetime DEFAULT NULL,
  `reviewed_by` bigint DEFAULT NULL,
  `reviewed_at` datetime DEFAULT NULL,
  `rejected_at` datetime DEFAULT NULL,
  `appeal_deadline_at` datetime DEFAULT NULL,
  `decision_note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `internal_note` text COLLATE utf8mb4_unicode_ci,
  `payout_decided_by` bigint DEFAULT NULL,
  `payout_decided_at` datetime DEFAULT NULL,
  `payout_decision_note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `fee_assessment_status` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fee_amount_vnd` bigint NOT NULL DEFAULT '0',
  `payout_blocked_reason` text COLLATE utf8mb4_unicode_ci,
  `recipient_snapshot_json` text COLLATE utf8mb4_unicode_ci,
  `recipient_snapshot_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `limit_override_applied` tinyint(1) NOT NULL DEFAULT '0',
  `limit_override_by` bigint DEFAULT NULL,
  `limit_override_reason` text COLLATE utf8mb4_unicode_ci,
  `limit_override_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `request_code` (`request_code`),
  KEY `fk_rr_customer` (`customer_user_id`),
  KEY `fk_rr_incident` (`incident_report_id`),
  KEY `fk_rr_reviewer` (`reviewed_by`),
  KEY `idx_rr_cinema_status` (`cinema_id`,`request_status`,`created_at`),
  KEY `idx_rr_booking` (`booking_id`),
  KEY `idx_rr_email_code` (`purchase_email`,`request_code`),
  KEY `fk_rr_payout_decider` (`payout_decided_by`),
  KEY `idx_rr_payout_queue` (`request_status`,`payout_status`,`created_at`),
  KEY `fk_rr_saved_bank` (`saved_bank_account_id`),
  KEY `idx_rr_workflow_status` (`workflow_status`,`cinema_id`,`created_at`),
  CONSTRAINT `fk_rr_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rr_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rr_customer` FOREIGN KEY (`customer_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rr_incident` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rr_payout_decider` FOREIGN KEY (`payout_decided_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rr_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rr_saved_bank` FOREIGN KEY (`saved_bank_account_id`) REFERENCES `customer_bank_accounts` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: email_outbox
CREATE TABLE IF NOT EXISTS `email_outbox` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint DEFAULT NULL,
  `refund_request_id` bigint DEFAULT NULL,
  `recipient_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BOOKING_CONFIRMATION',
  `subject` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `body_html` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `dedup_key` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `sent_at` datetime DEFAULT NULL,
  `last_error` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `incident_id` bigint DEFAULT NULL,
  `template_version` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `last_attempt_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_email_outbox_dedup` (`dedup_key`),
  KEY `fk_outbox_booking` (`booking_id`),
  KEY `fk_eo_refund_request` (`refund_request_id`),
  KEY `idx_email_outbox_incident_status` (`incident_id`,`status`),
  CONSTRAINT `fk_eo_refund_request` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_outbox_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: fnb_compensation_cases
CREATE TABLE IF NOT EXISTS `fnb_compensation_cases` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `case_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cinema_id` bigint NOT NULL,
  `booking_id` bigint NOT NULL,
  `booking_food_item_id` bigint DEFAULT NULL,
  `booking_food_item_component_id` bigint DEFAULT NULL,
  `affected_item_label` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `affected_quantity` int NOT NULL DEFAULT '1',
  `issue_type` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'REPORTED',
  `compensation_type` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NONE',
  `offered_substitute_description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `customer_decision` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `customer_decision_note` text COLLATE utf8mb4_unicode_ci,
  `customer_decided_at` datetime DEFAULT NULL,
  `replacement_scheduled_at` datetime DEFAULT NULL,
  `replacement_completed_at` datetime DEFAULT NULL,
  `food_safety_alert` tinyint(1) NOT NULL DEFAULT '0',
  `requires_component_pricing_investigation` tinyint(1) NOT NULL DEFAULT '0',
  `linked_refund_request_id` bigint DEFAULT NULL,
  `linked_incident_id` bigint DEFAULT NULL,
  `documented_exception_reason` text COLLATE utf8mb4_unicode_ci,
  `reported_by_user_id` bigint DEFAULT NULL,
  `verified_by_manager_id` bigint DEFAULT NULL,
  `manager_note` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `case_code` (`case_code`),
  KEY `fk_fcc_refund` (`linked_refund_request_id`),
  KEY `fk_fcc_incident` (`linked_incident_id`),
  KEY `idx_fcc_cinema_status` (`cinema_id`,`status`),
  KEY `idx_fcc_booking` (`booking_id`),
  KEY `idx_fcc_issue` (`issue_type`,`status`),
  CONSTRAINT `fk_fcc_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_fcc_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_fcc_incident` FOREIGN KEY (`linked_incident_id`) REFERENCES `incident_reports` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_fcc_refund` FOREIGN KEY (`linked_refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: fnb_policy_configs
CREATE TABLE IF NOT EXISTS `fnb_policy_configs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_key` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `config_value` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `updated_by_admin_id` bigint DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_fulfillment
CREATE TABLE IF NOT EXISTS `food_fulfillment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `cinema_id` bigint DEFAULT NULL,
  `status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'QUEUED',
  `fulfillment_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'COUNTER_PICKUP',
  `pickup_location` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `assigned_staff_id` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `preparing_at` datetime DEFAULT NULL,
  `ready_at` datetime DEFAULT NULL,
  `picked_up_at` datetime DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  UNIQUE KEY `booking_id` (`booking_id`),
  KEY `fk_ff_staff` (`assigned_staff_id`),
  KEY `fk_ff_cinema` (`cinema_id`),
  CONSTRAINT `fk_ff_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ff_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ff_staff` FOREIGN KEY (`assigned_staff_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_fulfillment_history
CREATE TABLE IF NOT EXISTS `food_fulfillment_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `food_fulfillment_id` bigint NOT NULL,
  `booking_id` bigint NOT NULL,
  `booking_food_item_id` bigint DEFAULT NULL,
  `booking_food_item_component_id` bigint DEFAULT NULL,
  `action_type` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `previous_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `quantity_affected` int NOT NULL DEFAULT '0',
  `delivered_item_name_snapshot` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `wrong_item_description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `replacement_description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `customer_accepted_replacement` tinyint(1) DEFAULT NULL,
  `staff_id` bigint DEFAULT NULL,
  `note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `evidence_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_ffh_bfi` (`booking_food_item_id`),
  KEY `fk_ffh_bfic` (`booking_food_item_component_id`),
  KEY `fk_ffh_staff` (`staff_id`),
  KEY `idx_ffh_ff_created` (`food_fulfillment_id`,`created_at`),
  KEY `idx_ffh_booking_created` (`booking_id`,`created_at`),
  CONSTRAINT `fk_ffh_bfi` FOREIGN KEY (`booking_food_item_id`) REFERENCES `booking_food_item` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ffh_bfic` FOREIGN KEY (`booking_food_item_component_id`) REFERENCES `booking_food_item_component` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ffh_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ffh_ff` FOREIGN KEY (`food_fulfillment_id`) REFERENCES `food_fulfillment` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ffh_staff` FOREIGN KEY (`staff_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: food_inventory
CREATE TABLE IF NOT EXISTS `food_inventory` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `food_item_id` bigint NOT NULL,
  `on_hand_quantity` int NOT NULL DEFAULT '100',
  `reserved_quantity` int NOT NULL DEFAULT '0',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `food_item_id` (`food_item_id`),
  CONSTRAINT `fk_inventory_food_item` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: genres
CREATE TABLE IF NOT EXISTS `genres` (
  `genre_id` bigint NOT NULL AUTO_INCREMENT,
  `genre_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`genre_id`),
  UNIQUE KEY `genre_name` (`genre_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: incident_affected_bookings
CREATE TABLE IF NOT EXISTS `incident_affected_bookings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `incident_report_id` bigint NOT NULL,
  `booking_id` bigint NOT NULL,
  `showtime_id` bigint NOT NULL,
  `refund_request_id` bigint DEFAULT NULL,
  `ticket_count` int NOT NULL DEFAULT '0',
  `ticket_eligible_cash_vnd` decimal(12,2) NOT NULL DEFAULT '0.00',
  `fnb_eligible_cash_vnd` decimal(12,2) NOT NULL DEFAULT '0.00',
  `eligible_voucher_vnd` decimal(12,2) NOT NULL DEFAULT '0.00',
  `fnb_fulfillment_case` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NONE',
  `internal_waste_cost_vnd` decimal(12,2) NOT NULL DEFAULT '0.00',
  `exclusion_note` text COLLATE utf8mb4_unicode_ci,
  `customer_notified_at` datetime DEFAULT NULL,
  `email_outbox_id` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_incident_affected_booking` (`incident_report_id`,`booking_id`),
  KEY `idx_iab_refund` (`refund_request_id`),
  KEY `idx_iab_booking` (`booking_id`),
  CONSTRAINT `fk_iab_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_iab_incident` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_iab_refund` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: incident_affected_showtimes
CREATE TABLE IF NOT EXISTS `incident_affected_showtimes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `incident_report_id` bigint NOT NULL,
  `showtime_id` bigint NOT NULL,
  `cinema_id` bigint NOT NULL,
  `movie_id` bigint DEFAULT NULL,
  `room_id` bigint DEFAULT NULL,
  `scheduled_start_at` datetime DEFAULT NULL,
  `scheduled_end_at` datetime DEFAULT NULL,
  `previous_showtime_status` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cancelled_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_incident_affected_showtime` (`incident_report_id`,`showtime_id`),
  KEY `idx_ias_showtime` (`showtime_id`),
  KEY `idx_ias_cinema_start` (`cinema_id`,`scheduled_start_at`),
  CONSTRAINT `fk_ias_incident` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ias_showtime` FOREIGN KEY (`showtime_id`) REFERENCES `showtimes` (`showtime_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: incident_verifications
CREATE TABLE IF NOT EXISTS `incident_verifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `incident_report_id` bigint NOT NULL,
  `actor_user_id` bigint NOT NULL,
  `actor_role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `action` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `decision` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `comment` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `evidence_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_iv_actor` (`actor_user_id`),
  KEY `idx_iv_incident_created` (`incident_report_id`,`created_at`),
  CONSTRAINT `fk_iv_actor` FOREIGN KEY (`actor_user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_iv_incident` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: inquiries
CREATE TABLE IF NOT EXISTS `inquiries` (
  `inquiry_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL,
  `full_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `inquiry_topic` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `inquiry_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `assigned_to` bigint DEFAULT NULL,
  `admin_response` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `responded_at` datetime DEFAULT NULL,
  `cinema_id` bigint DEFAULT NULL,
  PRIMARY KEY (`inquiry_id`),
  KEY `idx_inquiries_status` (`inquiry_status`,`created_at`),
  KEY `idx_inquiries_user` (`user_id`),
  KEY `idx_inquiries_assigned` (`assigned_to`),
  CONSTRAINT `fk_inquiries_assigned` FOREIGN KEY (`assigned_to`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_inquiries_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: manager_cinema_assignments
CREATE TABLE IF NOT EXISTS `manager_cinema_assignments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `manager_user_id` bigint NOT NULL,
  `cinema_id` bigint NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `active_pair_lock` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `effective_start_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `effective_end_at` datetime DEFAULT NULL,
  `assigned_by_admin_id` bigint DEFAULT NULL,
  `ended_by_admin_id` bigint DEFAULT NULL,
  `assignment_reason` text COLLATE utf8mb4_unicode_ci,
  `end_reason` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mca_active_pair` (`active_pair_lock`),
  KEY `fk_mca_assigned_by` (`assigned_by_admin_id`),
  KEY `fk_mca_ended_by` (`ended_by_admin_id`),
  KEY `idx_mca_manager_status` (`manager_user_id`,`status`),
  KEY `idx_mca_cinema_status` (`cinema_id`,`status`),
  KEY `idx_mca_created` (`created_at` DESC),
  CONSTRAINT `fk_mca_assigned_by` FOREIGN KEY (`assigned_by_admin_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_mca_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_mca_ended_by` FOREIGN KEY (`ended_by_admin_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_mca_manager` FOREIGN KEY (`manager_user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: manager_handovers
CREATE TABLE IF NOT EXISTS `manager_handovers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `handover_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cinema_id` bigint NOT NULL,
  `outgoing_manager_id` bigint DEFAULT NULL,
  `incoming_manager_id` bigint DEFAULT NULL,
  `incoming_admin_id` bigint DEFAULT NULL,
  `handover_type` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `effective_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `performed_by_admin_id` bigint NOT NULL,
  `reason` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `pending_refunds_count` int NOT NULL DEFAULT '0',
  `under_verification_count` int NOT NULL DEFAULT '0',
  `waiting_info_count` int NOT NULL DEFAULT '0',
  `awaiting_payout_count` int NOT NULL DEFAULT '0',
  `pending_appeals_count` int NOT NULL DEFAULT '0',
  `active_incidents_count` int NOT NULL DEFAULT '0',
  `processing_payouts_count` int NOT NULL DEFAULT '0',
  `unknown_payouts_count` int NOT NULL DEFAULT '0',
  `failed_payouts_count` int NOT NULL DEFAULT '0',
  `snapshot_json` longtext COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `handover_code` (`handover_code`),
  KEY `fk_mh_incoming_adm` (`incoming_admin_id`),
  KEY `fk_mh_performed_by` (`performed_by_admin_id`),
  KEY `idx_mh_cinema_created` (`cinema_id`,`created_at` DESC),
  KEY `idx_mh_outgoing` (`outgoing_manager_id`),
  KEY `idx_mh_incoming` (`incoming_manager_id`),
  CONSTRAINT `fk_mh_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_mh_incoming_adm` FOREIGN KEY (`incoming_admin_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_mh_incoming_mgr` FOREIGN KEY (`incoming_manager_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_mh_outgoing` FOREIGN KEY (`outgoing_manager_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_mh_performed_by` FOREIGN KEY (`performed_by_admin_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: movie_genres
CREATE TABLE IF NOT EXISTS `movie_genres` (
  `movie_id` bigint NOT NULL,
  `genre_id` bigint NOT NULL,
  PRIMARY KEY (`movie_id`,`genre_id`),
  KEY `idx_movie_genres_genre` (`genre_id`,`movie_id`),
  CONSTRAINT `fk_movie_genres_genre` FOREIGN KEY (`genre_id`) REFERENCES `genres` (`genre_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_movie_genres_movie` FOREIGN KEY (`movie_id`) REFERENCES `movies` (`movie_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: movie_reviews
CREATE TABLE IF NOT EXISTS `movie_reviews` (
  `review_id` bigint NOT NULL AUTO_INCREMENT,
  `movie_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `rating` tinyint DEFAULT NULL,
  `comment` text COLLATE utf8mb4_unicode_ci,
  `is_verified_viewer` tinyint(1) NOT NULL DEFAULT '0',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'VISIBLE',
  `admin_reply` text COLLATE utf8mb4_unicode_ci,
  `admin_replied_at` datetime DEFAULT NULL,
  `admin_replied_by` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`review_id`),
  UNIQUE KEY `uq_movie_review_user` (`movie_id`,`user_id`),
  KEY `idx_movie_reviews_movie_status_created` (`movie_id`,`status`,`created_at`),
  KEY `fk_movie_reviews_user` (`user_id`),
  CONSTRAINT `fk_movie_reviews_movie` FOREIGN KEY (`movie_id`) REFERENCES `movies` (`movie_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_movie_reviews_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: operational_anomaly_alerts
CREATE TABLE IF NOT EXISTS `operational_anomaly_alerts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `alert_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `alert_type` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `severity` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'OPEN',
  `cinema_id` bigint DEFAULT NULL,
  `manager_user_id` bigint DEFAULT NULL,
  `refund_request_id` bigint DEFAULT NULL,
  `appeal_id` bigint DEFAULT NULL,
  `incident_id` bigint DEFAULT NULL,
  `payout_transaction_id` bigint DEFAULT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `evidence_json` longtext COLLATE utf8mb4_unicode_ci,
  `dedup_key` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `detected_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `resolved_by_admin_id` bigint DEFAULT NULL,
  `resolved_at` datetime DEFAULT NULL,
  `resolution_note` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `alert_code` (`alert_code`),
  UNIQUE KEY `dedup_key` (`dedup_key`),
  KEY `idx_oaa_status_sev` (`status`,`severity`,`detected_at` DESC),
  KEY `idx_oaa_cinema` (`cinema_id`),
  KEY `idx_oaa_manager` (`manager_user_id`),
  KEY `idx_oaa_type` (`alert_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: order_voucher_redemptions
CREATE TABLE IF NOT EXISTS `order_voucher_redemptions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `promotion_id` bigint NOT NULL,
  `voucher_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `discount_type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `discount_value` decimal(12,2) NOT NULL,
  `max_discount` decimal(12,2) DEFAULT NULL,
  `eligible_amount` bigint NOT NULL DEFAULT '0',
  `actual_discount` bigint NOT NULL DEFAULT '0',
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'APPLIED',
  `redeemed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `restored_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ovr_booking_id` (`booking_id`),
  KEY `idx_ovr_promo_status` (`promotion_id`,`status`),
  KEY `idx_ovr_voucher_code` (`voucher_code`),
  CONSTRAINT `fk_ovr_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ovr_promotion` FOREIGN KEY (`promotion_id`) REFERENCES `promotions` (`promotion_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: tickets
CREATE TABLE IF NOT EXISTS `tickets` (
  `ticket_id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint DEFAULT NULL,
  `showtime_id` bigint DEFAULT NULL,
  `seat_id` bigint DEFAULT NULL,
  `price` decimal(12,2) NOT NULL DEFAULT '0.00',
  `gross_price` decimal(12,2) NOT NULL DEFAULT '0.00',
  `discount_allocated` decimal(12,2) NOT NULL DEFAULT '0.00',
  `net_paid_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `booking_seat_id` bigint NOT NULL,
  `ticket_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `qr_token_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `ticket_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'VALID',
  `refund_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NONE',
  `issued_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `checked_in_at` datetime DEFAULT NULL,
  `used_at` datetime DEFAULT NULL,
  `checked_in_by` bigint DEFAULT NULL,
  PRIMARY KEY (`ticket_id`),
  UNIQUE KEY `booking_seat_id` (`booking_seat_id`),
  UNIQUE KEY `ticket_code` (`ticket_code`),
  UNIQUE KEY `qr_token_hash` (`qr_token_hash`),
  KEY `fk_tickets_staff` (`checked_in_by`),
  CONSTRAINT `fk_tickets_booking_seat` FOREIGN KEY (`booking_seat_id`) REFERENCES `booking_seats` (`booking_seat_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tickets_staff` FOREIGN KEY (`checked_in_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: order_voucher_allocations
CREATE TABLE IF NOT EXISTS `order_voucher_allocations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `redemption_id` bigint NOT NULL,
  `booking_id` bigint NOT NULL,
  `item_kind` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `item_ref_key` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `ticket_id` bigint DEFAULT NULL,
  `booking_seat_id` bigint DEFAULT NULL,
  `booking_food_item_id` bigint DEFAULT NULL,
  `booking_food_item_component_id` bigint DEFAULT NULL,
  `gross_amount` bigint NOT NULL DEFAULT '0',
  `eligible_amount` bigint NOT NULL DEFAULT '0',
  `allocated_discount` bigint NOT NULL DEFAULT '0',
  `net_paid_amount` bigint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ova_redemption_item` (`redemption_id`,`item_ref_key`),
  KEY `fk_ova_seat` (`booking_seat_id`),
  KEY `fk_ova_food` (`booking_food_item_id`),
  KEY `fk_ova_comp` (`booking_food_item_component_id`),
  KEY `idx_ova_booking` (`booking_id`),
  KEY `idx_ova_ticket` (`ticket_id`),
  CONSTRAINT `fk_ova_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ova_comp` FOREIGN KEY (`booking_food_item_component_id`) REFERENCES `booking_food_item_component` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ova_food` FOREIGN KEY (`booking_food_item_id`) REFERENCES `booking_food_item` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ova_redemption` FOREIGN KEY (`redemption_id`) REFERENCES `order_voucher_redemptions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ova_seat` FOREIGN KEY (`booking_seat_id`) REFERENCES `booking_seats` (`booking_seat_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ova_ticket` FOREIGN KEY (`ticket_id`) REFERENCES `tickets` (`ticket_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: password_reset
CREATE TABLE IF NOT EXISTS `password_reset` (
  `user_id` bigint NOT NULL,
  `purpose` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PASSWORD_RESET',
  `challenge_id` char(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `otp_hash` char(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `failed_attempts` int NOT NULL DEFAULT '0',
  `resend_count` int NOT NULL DEFAULT '0',
  `send_count_in_window` int NOT NULL DEFAULT '0',
  `send_window_started_at` datetime(6) DEFAULT NULL,
  `last_sent_at` datetime(6) DEFAULT NULL,
  `otp_expires_at` datetime(6) DEFAULT NULL,
  `locked_until` datetime(6) DEFAULT NULL,
  `verified_at` datetime(6) DEFAULT NULL,
  `reset_token_hash` char(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reset_token_expires_at` datetime(6) DEFAULT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `updated_at` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`user_id`,`purpose`),
  UNIQUE KEY `uq_password_reset_challenge` (`challenge_id`),
  UNIQUE KEY `uq_password_reset_token` (`reset_token_hash`),
  CONSTRAINT `fk_password_reset_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `chk_password_reset_attempts` CHECK ((`failed_attempts` >= 0)),
  CONSTRAINT `chk_password_reset_purpose` CHECK ((`purpose` in ('PASSWORD_RESET','EMAIL_VERIFICATION'))),
  CONSTRAINT `chk_password_reset_resend` CHECK ((`resend_count` >= 0)),
  CONSTRAINT `chk_password_reset_status` CHECK ((`status` in ('PENDING','SENT','VERIFIED','COMPLETED','EXPIRED','LOCKED','DELIVERY_FAILED','REVOKED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: payment_webhook_event
CREATE TABLE IF NOT EXISTS `payment_webhook_event` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `payment_id` bigint DEFAULT NULL,
  `order_code` bigint NOT NULL,
  `transaction_reference` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `event_fingerprint` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `signature_verified` tinyint(1) NOT NULL DEFAULT '0',
  `received_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `processed_at` datetime DEFAULT NULL,
  `processing_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  PRIMARY KEY (`id`),
  UNIQUE KEY `event_fingerprint` (`event_fingerprint`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: payments
CREATE TABLE IF NOT EXISTS `payments` (
  `payment_id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `order_code` bigint DEFAULT NULL,
  `payment_link_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `qr_code_payload` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `checkout_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bin` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `account_number` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `account_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `payment_provider` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `payment_method` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `provider_transaction_id` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `idempotency_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `currency` char(3) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'VND',
  `payment_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `paid_at` datetime DEFAULT NULL,
  `expired_at` datetime DEFAULT NULL,
  PRIMARY KEY (`payment_id`),
  UNIQUE KEY `idempotency_key` (`idempotency_key`),
  UNIQUE KEY `order_code` (`order_code`),
  UNIQUE KEY `payment_link_id` (`payment_link_id`),
  KEY `idx_payments_lookup` (`booking_id`,`payment_status`,`created_at`),
  CONSTRAINT `fk_payments_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: payos_payout_transactions
CREATE TABLE IF NOT EXISTS `payos_payout_transactions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `reference_id` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `batch_code` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `idempotency_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `payos_payout_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `payos_transaction_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `provider_reference` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `payout_mode` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MOCK',
  `amount` bigint NOT NULL,
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `to_bin` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `to_account_number_masked` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `to_account_holder_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `approval_state` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `transaction_state` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `payos_response_code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `payos_response_desc` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `error_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `raw_response_sanitized` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `attempt_count` int NOT NULL DEFAULT '1',
  `active_request_lock` bigint DEFAULT NULL,
  `initiated_by` bigint DEFAULT NULL,
  `initiated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `last_reconciled_at` datetime DEFAULT NULL,
  `succeeded_at` datetime DEFAULT NULL,
  `failed_at` datetime DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `reference_id` (`reference_id`),
  UNIQUE KEY `idempotency_key` (`idempotency_key`),
  UNIQUE KEY `active_request_lock` (`active_request_lock`),
  KEY `fk_ppt_init` (`initiated_by`),
  KEY `idx_ppt_rr_status` (`refund_request_id`,`status`),
  KEY `idx_ppt_status_reconcile` (`status`,`last_reconciled_at`),
  KEY `idx_ppt_batch_code` (`batch_code`),
  KEY `idx_ppt_payos_payout_id` (`payos_payout_id`),
  CONSTRAINT `fk_ppt_init` FOREIGN KEY (`initiated_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ppt_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: payout_fee_assessments
CREATE TABLE IF NOT EXISTS `payout_fee_assessments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `payout_transaction_id` bigint DEFAULT NULL,
  `provider_name` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PAYOS',
  `fee_mode` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `approved_refund_vnd` bigint NOT NULL,
  `estimated_fee_vnd` bigint NOT NULL DEFAULT '0',
  `net_recipient_vnd` bigint NOT NULL,
  `total_debit_vnd` bigint NOT NULL,
  `guaranteed_full_receipt` tinyint(1) NOT NULL DEFAULT '0',
  `blocked` tinyint(1) NOT NULL DEFAULT '0',
  `block_reason` text COLLATE utf8mb4_unicode_ci,
  `assessed_by` bigint DEFAULT NULL,
  `assessed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_pfa_ppt` (`payout_transaction_id`),
  KEY `fk_pfa_assessor` (`assessed_by`),
  KEY `idx_pfa_rr` (`refund_request_id`,`assessed_at`),
  CONSTRAINT `fk_pfa_assessor` FOREIGN KEY (`assessed_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_pfa_ppt` FOREIGN KEY (`payout_transaction_id`) REFERENCES `payos_payout_transactions` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_pfa_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: payout_reconciliation_logs
CREATE TABLE IF NOT EXISTS `payout_reconciliation_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `payout_transaction_id` bigint NOT NULL,
  `refund_request_id` bigint NOT NULL,
  `trigger_source` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `previous_state` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_state` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `provider_code` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `provider_desc` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `actor_user_id` bigint DEFAULT NULL,
  `details_json` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_prl_actor` (`actor_user_id`),
  KEY `idx_prl_ppt_created` (`payout_transaction_id`,`created_at`),
  KEY `idx_prl_rr_created` (`refund_request_id`,`created_at`),
  CONSTRAINT `fk_prl_actor` FOREIGN KEY (`actor_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_prl_ppt` FOREIGN KEY (`payout_transaction_id`) REFERENCES `payos_payout_transactions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_prl_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_appeals
CREATE TABLE IF NOT EXISTS `refund_appeals` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `appeal_code` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `refund_request_id` bigint NOT NULL,
  `customer_user_id` bigint DEFAULT NULL,
  `purchase_email` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `appeal_reason` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `evidence_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'APPEAL_SUBMITTED',
  `active_appeal_lock` bigint DEFAULT NULL,
  `reviewed_by` bigint DEFAULT NULL,
  `reviewed_at` datetime DEFAULT NULL,
  `decision_note` text COLLATE utf8mb4_unicode_ci,
  `internal_note` text COLLATE utf8mb4_unicode_ci,
  `submitted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `appeal_code` (`appeal_code`),
  UNIQUE KEY `active_appeal_lock` (`active_appeal_lock`),
  KEY `fk_ra_customer` (`customer_user_id`),
  KEY `fk_ra_reviewer` (`reviewed_by`),
  KEY `idx_ra_rr_status` (`refund_request_id`,`status`),
  KEY `idx_ra_status_submitted` (`status`,`submitted_at`),
  CONSTRAINT `fk_ra_customer` FOREIGN KEY (`customer_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ra_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ra_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_appeal_history
CREATE TABLE IF NOT EXISTS `refund_appeal_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `appeal_id` bigint NOT NULL,
  `refund_request_id` bigint NOT NULL,
  `actor_user_id` bigint DEFAULT NULL,
  `actor_role` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `action` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `previous_status` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_rah2_rr` (`refund_request_id`),
  KEY `fk_rah2_actor` (`actor_user_id`),
  KEY `idx_rah2_appeal_created` (`appeal_id`,`created_at`),
  CONSTRAINT `fk_rah2_actor` FOREIGN KEY (`actor_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rah2_appeal` FOREIGN KEY (`appeal_id`) REFERENCES `refund_appeals` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rah2_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_request_items
CREATE TABLE IF NOT EXISTS `refund_request_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `item_kind` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `ticket_id` bigint DEFAULT NULL,
  `booking_seat_id` bigint DEFAULT NULL,
  `booking_food_item_id` bigint DEFAULT NULL,
  `booking_food_item_component_id` bigint DEFAULT NULL,
  `item_label_snapshot` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `purchased_quantity` int NOT NULL DEFAULT '1',
  `requested_quantity` int NOT NULL DEFAULT '1',
  `approved_quantity` int NOT NULL DEFAULT '0',
  `gross_unit_price` decimal(12,2) NOT NULL DEFAULT '0.00',
  `discount_allocated_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `net_paid_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `approved_cash_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `approved_voucher_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `item_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `decision_reason` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `decided_by` bigint DEFAULT NULL,
  `decided_at` datetime DEFAULT NULL,
  `active_lock_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `active_lock_key` (`active_lock_key`),
  KEY `fk_rri_bs` (`booking_seat_id`),
  KEY `fk_rri_decider` (`decided_by`),
  KEY `idx_rri_rr_status` (`refund_request_id`,`item_status`),
  KEY `idx_rri_ticket` (`ticket_id`),
  KEY `idx_rri_bfi` (`booking_food_item_id`),
  KEY `idx_rri_bfic` (`booking_food_item_component_id`),
  CONSTRAINT `fk_rri_bfi` FOREIGN KEY (`booking_food_item_id`) REFERENCES `booking_food_item` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rri_bfic` FOREIGN KEY (`booking_food_item_component_id`) REFERENCES `booking_food_item_component` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rri_bs` FOREIGN KEY (`booking_seat_id`) REFERENCES `booking_seats` (`booking_seat_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rri_decider` FOREIGN KEY (`decided_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rri_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rri_ticket` FOREIGN KEY (`ticket_id`) REFERENCES `tickets` (`ticket_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_approval_history
CREATE TABLE IF NOT EXISTS `refund_approval_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `refund_request_item_id` bigint DEFAULT NULL,
  `actor_user_id` bigint DEFAULT NULL,
  `actor_role` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `action` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `previous_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_rah_rri` (`refund_request_item_id`),
  KEY `fk_rah_actor` (`actor_user_id`),
  KEY `idx_rah_rr_created` (`refund_request_id`,`created_at`),
  CONSTRAINT `fk_rah_actor` FOREIGN KEY (`actor_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rah_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rah_rri` FOREIGN KEY (`refund_request_item_id`) REFERENCES `refund_request_items` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_audit_logs
CREATE TABLE IF NOT EXISTS `refund_audit_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint DEFAULT NULL,
  `entity_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `entity_id` bigint NOT NULL,
  `event_type` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `actor_user_id` bigint DEFAULT NULL,
  `actor_role` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cinema_id` bigint DEFAULT NULL,
  `ip_address` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `details_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ral_rr_created` (`refund_request_id`,`created_at`),
  KEY `idx_ral_entity` (`entity_type`,`entity_id`),
  CONSTRAINT `fk_ral_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_communications
CREATE TABLE IF NOT EXISTS `refund_communications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `sender_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `sender_user_id` bigint DEFAULT NULL,
  `sender_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `attachment_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email_dispatched` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_rc_sender` (`sender_user_id`),
  KEY `idx_rc_rr_created` (`refund_request_id`,`created_at`),
  CONSTRAINT `fk_rc_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rc_sender` FOREIGN KEY (`sender_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_evidence_files
CREATE TABLE IF NOT EXISTS `refund_evidence_files` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `storage_name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `original_filename` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content_type` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_size_bytes` bigint NOT NULL,
  `sha256_hash` char(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `scan_status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'CLEAN',
  `scan_details` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `refund_request_id` bigint DEFAULT NULL,
  `incident_report_id` bigint DEFAULT NULL,
  `uploaded_by_user_id` bigint DEFAULT NULL,
  `uploaded_by_email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `uploaded_by_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `storage_name` (`storage_name`),
  KEY `fk_ref_user` (`uploaded_by_user_id`),
  KEY `idx_ref_rr` (`refund_request_id`),
  KEY `idx_ref_ir` (`incident_report_id`),
  KEY `idx_ref_sha256` (`sha256_hash`),
  CONSTRAINT `fk_ref_ir` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ref_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ref_user` FOREIGN KEY (`uploaded_by_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_financial_ledger
CREATE TABLE IF NOT EXISTS `refund_financial_ledger` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `entry_code` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `idempotency_key` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `event_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cinema_id` bigint DEFAULT NULL,
  `booking_id` bigint DEFAULT NULL,
  `refund_request_id` bigint DEFAULT NULL,
  `fnb_case_id` bigint DEFAULT NULL,
  `payout_transaction_id` bigint DEFAULT NULL,
  `voucher_recovery_id` bigint DEFAULT NULL,
  `actor_user_id` bigint DEFAULT NULL,
  `actor_role` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `amount_vnd` bigint NOT NULL DEFAULT '0',
  `voucher_value_vnd` bigint NOT NULL DEFAULT '0',
  `fee_vnd` bigint NOT NULL DEFAULT '0',
  `currency` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'VND',
  `details_json` longtext COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `entry_code` (`entry_code`),
  UNIQUE KEY `idempotency_key` (`idempotency_key`),
  KEY `idx_rfl_cinema_created` (`cinema_id`,`created_at` DESC),
  KEY `idx_rfl_refund` (`refund_request_id`),
  KEY `idx_rfl_event_type` (`event_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_limit_buckets
CREATE TABLE IF NOT EXISTS `refund_limit_buckets` (
  `bucket_key` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `bucket_type` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `scope_id` bigint NOT NULL,
  `quota_date` date DEFAULT NULL,
  `reserved_amount_vnd` bigint NOT NULL DEFAULT '0',
  `committed_amount_vnd` bigint NOT NULL DEFAULT '0',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`bucket_key`),
  KEY `idx_rlb_type_scope_date` (`bucket_type`,`scope_id`,`quota_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_limit_config_history
CREATE TABLE IF NOT EXISTS `refund_limit_config_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_key` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `previous_amount_vnd` bigint DEFAULT NULL,
  `new_amount_vnd` bigint NOT NULL,
  `changed_by` bigint DEFAULT NULL,
  `reason` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_rlch_changed_by` (`changed_by`),
  KEY `idx_rlch_key_created` (`config_key`,`created_at`),
  CONSTRAINT `fk_rlch_changed_by` FOREIGN KEY (`changed_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_limit_configs
CREATE TABLE IF NOT EXISTS `refund_limit_configs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_key` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `limit_amount_vnd` bigint NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `updated_by` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `config_key` (`config_key`),
  KEY `fk_rlc_updated_by` (`updated_by`),
  CONSTRAINT `fk_rlc_updated_by` FOREIGN KEY (`updated_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_limit_overrides
CREATE TABLE IF NOT EXISTS `refund_limit_overrides` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `admin_user_id` bigint NOT NULL,
  `breached_limits_json` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `approved_amount_vnd` bigint NOT NULL,
  `override_reason` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_rlo_admin` (`admin_user_id`),
  KEY `idx_rlo_rr` (`refund_request_id`),
  CONSTRAINT `fk_rlo_admin` FOREIGN KEY (`admin_user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rlo_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: refund_limit_reservations
CREATE TABLE IF NOT EXISTS `refund_limit_reservations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `manager_user_id` bigint DEFAULT NULL,
  `cinema_id` bigint NOT NULL,
  `incident_report_id` bigint DEFAULT NULL,
  `quota_date` date NOT NULL,
  `amount_vnd` bigint NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'RESERVED',
  `active_lock_key` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `override_applied` tinyint(1) NOT NULL DEFAULT '0',
  `reserved_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `committed_at` datetime DEFAULT NULL,
  `released_at` datetime DEFAULT NULL,
  `release_reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `active_lock_key` (`active_lock_key`),
  KEY `idx_rlr_rr_status` (`refund_request_id`,`status`),
  KEY `idx_rlr_mgr_date` (`manager_user_id`,`quota_date`,`status`),
  KEY `idx_rlr_cinema_date` (`cinema_id`,`quota_date`,`status`),
  KEY `idx_rlr_incident` (`incident_report_id`,`status`),
  CONSTRAINT `fk_rlr_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_rlr_incident` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rlr_mgr` FOREIGN KEY (`manager_user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_rlr_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: staff_error_logs
CREATE TABLE IF NOT EXISTS `staff_error_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cinema_id` bigint NOT NULL,
  `staff_user_id` bigint NOT NULL,
  `reported_by_user_id` bigint NOT NULL,
  `incident_report_id` bigint DEFAULT NULL,
  `booking_id` bigint DEFAULT NULL,
  `error_category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `severity` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'LOW',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `corrective_action` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `verified_by_manager_id` bigint DEFAULT NULL,
  `status` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'LOGGED',
  `occurred_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `employee_name_snapshot` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `employee_role_snapshot` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shift_info` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `compensation_cost_vnd` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `fk_sel_staff` (`staff_user_id`),
  KEY `fk_sel_reporter` (`reported_by_user_id`),
  KEY `fk_sel_booking` (`booking_id`),
  KEY `fk_sel_mgr` (`verified_by_manager_id`),
  KEY `idx_sel_cinema_staff` (`cinema_id`,`staff_user_id`,`created_at`),
  KEY `idx_sel_incident` (`incident_report_id`),
  CONSTRAINT `fk_sel_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_sel_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_sel_incident` FOREIGN KEY (`incident_report_id`) REFERENCES `incident_reports` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_sel_mgr` FOREIGN KEY (`verified_by_manager_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_sel_reporter` FOREIGN KEY (`reported_by_user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_sel_staff` FOREIGN KEY (`staff_user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: user_activity_logs
CREATE TABLE IF NOT EXISTS `user_activity_logs` (
  `log_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL,
  `email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `role` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'GUEST',
  `action_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `page_url` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `page_title` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `ip_address` varchar(45) COLLATE utf8mb4_unicode_ci NOT NULL,
  `location` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `device_info` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `idx_user_activity` (`user_id`,`created_at`),
  KEY `idx_created_at` (`created_at`),
  KEY `idx_role_action` (`role`,`action_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: user_notifications
CREATE TABLE IF NOT EXISTS `user_notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `event_type` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `dedup_key` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `message` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `refund_request_id` bigint DEFAULT NULL,
  `appeal_id` bigint DEFAULT NULL,
  `is_read` tinyint(1) NOT NULL DEFAULT '0',
  `read_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_notifications_dedup` (`dedup_key`),
  KEY `idx_un_user_read_created` (`user_id`,`is_read`,`created_at` DESC),
  KEY `idx_un_user_created` (`user_id`,`created_at` DESC),
  KEY `idx_un_refund_request` (`refund_request_id`),
  KEY `idx_un_appeal` (`appeal_id`),
  CONSTRAINT `fk_un_appeal` FOREIGN KEY (`appeal_id`) REFERENCES `refund_appeals` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_un_refund_request` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_un_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: voucher_recoveries
CREATE TABLE IF NOT EXISTS `voucher_recoveries` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `refund_request_id` bigint NOT NULL,
  `refund_request_item_id` bigint DEFAULT NULL,
  `booking_id` bigint NOT NULL,
  `old_promotion_id` bigint DEFAULT NULL,
  `old_voucher_code_snapshot` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_promotion_id` bigint DEFAULT NULL,
  `new_voucher_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `recovery_amount` decimal(12,2) NOT NULL,
  `min_order_amount` decimal(12,2) NOT NULL DEFAULT '0.00',
  `expires_at` datetime DEFAULT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `last_error` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `active_item_lock` bigint DEFAULT NULL,
  `generated_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `new_promotion_id` (`new_promotion_id`),
  UNIQUE KEY `new_voucher_code` (`new_voucher_code`),
  UNIQUE KEY `active_item_lock` (`active_item_lock`),
  UNIQUE KEY `uk_vr_request_item` (`refund_request_id`,`refund_request_item_id`),
  KEY `fk_vr_rri` (`refund_request_item_id`),
  KEY `fk_vr_booking` (`booking_id`),
  KEY `fk_vr_old_promo` (`old_promotion_id`),
  CONSTRAINT `fk_vr_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_vr_new_promo` FOREIGN KEY (`new_promotion_id`) REFERENCES `promotions` (`promotion_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_vr_old_promo` FOREIGN KEY (`old_promotion_id`) REFERENCES `promotions` (`promotion_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_vr_rr` FOREIGN KEY (`refund_request_id`) REFERENCES `refund_requests` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_vr_rri` FOREIGN KEY (`refund_request_item_id`) REFERENCES `refund_request_items` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================================
-- SECTION 2: INITIAL SEED DATA
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. THỂ LOẠI PHIM (12 THỂ LOẠI CHUẨN)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO genres (genre_id, genre_name, description) VALUES
(1, 'Action', 'High-energy stunts, martial arts, adrenaline chases, and intense combat.'),
(2, 'Sci-Fi', 'Futuristic science, space travel, parallel dimensions, and groundbreaking concepts.'),
(3, 'Drama', 'Emotional narratives, deep character journeys, and powerful life stories.'),
(4, 'Horror', 'Supernatural mysteries, bone-chilling atmospheres, and psychological dread.'),
(5, 'Animation', 'Artistic animated storytelling and heart-warming experiences for all ages.'),
(6, 'Adventure', 'Epic quests, uncharted landscapes, and daring heroic journeys.'),
(7, 'Comedy', 'Lighthearted humor, clever wit, and hilarious everyday encounters.'),
(8, 'Thriller', 'Nail-biting suspense, rapid plot twists, and edge-of-your-seat excitement.'),
(9, 'Mystery', 'Perplexing crimes, master detectives, and intricate whodunits.'),
(10, 'Fantasy', 'Mythical realms, magical wonders, and legendary creatures.'),
(11, 'Crime', 'Underworld syndicates, heist masterminds, and moral dilemmas.'),
(12, 'Romance', 'Heartfelt romance, heartfelt connections, and modern relationship journeys.');

-- -----------------------------------------------------------------------------
-- 2. CỤM RẠP CHIẾU (5 RẠP ĐẠI DIỆN 5 KHU VỰC / THÀNH PHỐ LỚN)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO cinemas (cinema_id, cinema_name, address, city, phone, email, status) VALUES
(1, 'BOX Cinema Hà Nội', 'Tầng 4, Lotte Mall West Lake, 272 Võ Chí Công, Tây Hồ', 'Hà Nội', '024 3788 8899', 'hanoi@boxcinema.vn', 'ACTIVE'),
(2, 'BOX Cinema TP. Hồ Chí Minh', 'Tầng B1, Landmark 81, 720A Điện Biên Phủ, Bình Thạnh', 'TP. Hồ Chí Minh', '028 3822 8181', 'hcm@boxcinema.vn', 'ACTIVE'),
(3, 'BOX Cinema Đà Nẵng', 'Tầng 4, Vincom Plaza, 910A Ngô Quyền, Sơn Trà', 'Đà Nẵng', '0236 399 6688', 'danang@boxcinema.vn', 'ACTIVE'),
(4, 'BOX Cinema Hải Phòng', 'Tầng 4, Vincom Plaza Imperia, Thượng Lý, Hồng Bàng', 'Hải Phòng', '0225 366 8899', 'haiphong@boxcinema.vn', 'ACTIVE'),
(5, 'BOX Cinema Cần Thơ', 'Số 209, Đường 30 Tháng 4, Xuân Khánh, Ninh Kiều', 'Cần Thơ', '0292 376 8899', 'cantho@boxcinema.vn', 'ACTIVE');

-- -----------------------------------------------------------------------------
-- 3. PHÒNG CHIẾU PHIM (14 PHÒNG CHUẨN PHÂN BỔ CHO 5 RẠP)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO rooms (room_id, cinema_id, room_name, room_type, status) VALUES
-- Hà Nội: 4 phòng
(1, 1, 'Screen 01 - IMAX Laser', 'IMAX Laser', 'ACTIVE'),
(2, 1, 'Screen 02 - Dolby Atmos', 'Dolby Atmos', 'ACTIVE'),
(3, 1, 'Screen 03 - 4DX Motion', '4DX Motion', 'ACTIVE'),
(4, 1, 'Screen 04 - Standard Luxe', 'Standard', 'ACTIVE'),
-- TP. Hồ Chí Minh: 4 phòng
(5, 2, 'Screen 01 - IMAX Laser', 'IMAX Laser', 'ACTIVE'),
(6, 2, 'Screen 02 - Dolby Atmos', 'Dolby Atmos', 'ACTIVE'),
(7, 2, 'Screen 03 - 4DX Motion', '4DX Motion', 'ACTIVE'),
(8, 2, 'Screen 04 - Standard Luxe', 'Standard', 'ACTIVE'),
-- Đà Nẵng: 2 phòng
(9, 3, 'Screen 01 - IMAX Laser', 'IMAX Laser', 'ACTIVE'),
(10, 3, 'Screen 02 - Dolby Atmos', 'Dolby Atmos', 'ACTIVE'),
-- Hải Phòng: 2 phòng
(11, 4, 'Screen 01 - IMAX Laser', 'IMAX Laser', 'ACTIVE'),
(12, 4, 'Screen 02 - Standard Luxe', 'Standard', 'ACTIVE'),
-- Cần Thơ: 2 phòng
(13, 5, 'Screen 01 - Dolby Atmos', 'Dolby Atmos', 'ACTIVE'),
(14, 5, 'Screen 02 - Standard Luxe', 'Standard', 'ACTIVE');

-- -----------------------------------------------------------------------------
-- 4. BẢNG LOẠI GHẾ (SEAT TYPES)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO seat_types (seat_type_id, type_name, shape_type, description, price_surcharge) VALUES
(1, 'STANDARD', 'standard', 'Ghế tiêu chuẩn với tầm nhìn tối ưu và đệm êm ái.', 0.00),
(2, 'VIP', 'vip', 'Ghế VIP hàng giữa trung tâm, góc nhìn và âm thanh chuẩn nhất rạp.', 30000.00),
(3, 'SWEETBOX', 'sweetbox', 'Ghế sofa đôi Sweetbox rộng rãi ở hàng cuối dành cho 2 người.', 50000.00),
(4, 'IMAX_SEAT', 'imax', 'Ghế công thái học tối ưu tầm nhìn màn hình cực đại IMAX Laser.', 60000.00),
(5, 'SEAT_4DX', '4dx', 'Ghế chuyển động đa chiều kèm hiệu ứng gió, nước, ánh sáng 4DX.', 70000.00),
(6, 'RECLINER', 'recliner', 'Ghế ngả lưng bọc da cao cấp 180 độ tại phòng chiếu Gold Class.', 100000.00),
(7, 'WHEELCHAIR', 'wheelchair', 'Vị trí ưu tiên không gian phẳng dành cho khách hàng sử dụng xe lăn.', 0.00);

-- -----------------------------------------------------------------------------
-- 5. SƠ ĐỒ GHẾ VẬT LÝ CHO 14 PHÒNG CHIẾU (60-70 GHẾ MỖI PHÒNG)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO seats (room_id, seat_type_id, seat_row, seat_number, status, pair_id)
SELECT
    r.room_id,
    CASE
        WHEN r.room_type LIKE '%4DX%' OR r.room_type LIKE '%4D%' THEN 5
        WHEN r.room_type LIKE '%IMAX%' THEN
            CASE WHEN rw.seat_row = 'A' AND cl.seat_number IN (1, 10) THEN 7 ELSE 4 END
        ELSE
            CASE
                WHEN rw.seat_row = 'A' AND cl.seat_number IN (1, 2) THEN 7
                WHEN rw.seat_row IN ('A', 'B') THEN 1
                WHEN rw.seat_row IN ('C', 'D', 'E') THEN 2
                WHEN rw.seat_row = 'F' THEN 3
                ELSE 1
            END
    END AS seat_type_id,
    rw.seat_row,
    cl.seat_number,
    'ACTIVE' AS status,
    CASE
        WHEN r.room_type NOT LIKE '%4DX%' AND r.room_type NOT LIKE '%4D%'
             AND r.room_type NOT LIKE '%IMAX%'
             AND rw.seat_row = 'F' THEN
            CASE
                WHEN cl.seat_number IN (1, 2) THEN 'F1-F2'
                WHEN cl.seat_number IN (3, 4) THEN 'F3-F4'
                WHEN cl.seat_number IN (5, 6) THEN 'F5-F6'
                WHEN cl.seat_number IN (7, 8) THEN 'F7-F8'
                WHEN cl.seat_number IN (9, 10) THEN 'F9-F10'
                ELSE NULL
            END
        ELSE NULL
    END AS pair_id
FROM rooms r
CROSS JOIN (
    SELECT 'A' AS seat_row UNION ALL
    SELECT 'B' UNION ALL
    SELECT 'C' UNION ALL
    SELECT 'D' UNION ALL
    SELECT 'E' UNION ALL
    SELECT 'F'
) rw
CROSS JOIN (
    SELECT 1 AS seat_number UNION ALL
    SELECT 2 UNION ALL
    SELECT 3 UNION ALL
    SELECT 4 UNION ALL
    SELECT 5 UNION ALL
    SELECT 6 UNION ALL
    SELECT 7 UNION ALL
    SELECT 8 UNION ALL
    SELECT 9 UNION ALL
    SELECT 10
) cl
ORDER BY r.room_id, rw.seat_row, cl.seat_number;

-- Bổ sung hàng Sweetbox (G1-G10) cho các phòng IMAX
INSERT IGNORE INTO seats (room_id, seat_type_id, seat_row, seat_number, status, pair_id)
SELECT
    r.room_id,
    3 AS seat_type_id,
    'G' AS seat_row,
    cl.seat_number,
    'ACTIVE' AS status,
    CASE
        WHEN cl.seat_number IN (1, 2) THEN 'G1-G2'
        WHEN cl.seat_number IN (3, 4) THEN 'G3-G4'
        WHEN cl.seat_number IN (5, 6) THEN 'G5-G6'
        WHEN cl.seat_number IN (7, 8) THEN 'G7-G8'
        WHEN cl.seat_number IN (9, 10) THEN 'G9-G10'
        ELSE NULL
    END AS pair_id
FROM rooms r
CROSS JOIN (
    SELECT 1 AS seat_number UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
) cl
WHERE r.room_type LIKE '%IMAX%';

-- -----------------------------------------------------------------------------
-- 6. DANH MỤC 30 PHIM BOM TẤN (18 ĐANG CHIẾU + 12 SẮP CHIẾU)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO movies (
    movie_id, title, synopsis, duration_minutes, age_rating, language,
    release_date, end_date, status, poster_url, banner_url, trailer_url
) VALUES
(1, 'Dune: Part Two', 'Paul Atreides unites with Chani and the Fremen while seeking revenge against conspirators.', 166, 'T16', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg', 'https://image.tmdb.org/t/p/w1280/uhUO7vQQKvCTfQWubOt5MAKokbL.jpg', 'https://www.youtube.com/watch?v=Way9Dexny3w'),
(2, 'Deadpool & Wolverine', 'Wade Wilson teams up with Wolverine on a high-stakes multiverse mission.', 128, 'T18', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 14 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/8cdWjvZQUExUUTzyp4t6EDMubfO.jpg', 'https://image.tmdb.org/t/p/w1280/dvBCdCohwWbsP5qAaglOXagDMtk.jpg', 'https://www.youtube.com/watch?v=73_1biulkYk'),
(3, 'Oppenheimer', 'The story of J. Robert Oppenheimer and his role in the atomic bomb creation.', 180, 'T18', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 25 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg', 'https://image.tmdb.org/t/p/w1280/fm6KqXpk3M2HVveHwCrBSSBaO0V.jpg', 'https://www.youtube.com/watch?v=uYPbbksJxIg'),
(4, 'Inside Out 2', 'Joy and Sadness navigate new emotions in teenage Riley as Anxiety arrives.', 96, 'P', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/vpnVM9B6NMmQpWeZvzLvDESb2QY.jpg', 'https://image.tmdb.org/t/p/w1280/p5ozvmdgsmbWe0H8umaqFdJwY2P.jpg', 'https://www.youtube.com/watch?v=LEjhY15eCx0'),
(5, 'Godzilla x Kong: The New Empire', 'Two ancient titans clash in a battle that shapes humanity.', 115, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/tMefBSflR6PGQLv7WvFPpKLZkyk.jpg', 'https://image.tmdb.org/t/p/w1280/qrGtVF3YZvJneMmNkEiIZz2GdJd.jpg', 'https://www.youtube.com/watch?v=lV1OOlGwExg'),
(6, 'Avatar: The Way of Water', 'Jake Sully and Neytiri fight to protect their family on Pandora.', 192, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 30 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/t6HIqrRAclMCA60NsSmeqe9RmNV.jpg', 'https://image.tmdb.org/t/p/w1280/s16H6tpK2utvwDtzZ8Qy4qm5Emw.jpg', 'https://www.youtube.com/watch?v=d9MyW72ELq0'),
(7, 'Spider-Man: Across the Spider-Verse', 'Miles Morales catapults across the Multiverse with Gwen Stacy.', 140, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/8Vt6mWEReuy4Of61Lnj5Xj704m8.jpg', 'https://image.tmdb.org/t/p/w1280/4HodYYKEIsGOdinkGi2Ucz6X9i0.jpg', 'https://www.youtube.com/watch?v=cqGjhVJWtEg'),
(8, 'Exhuma', 'A shaman and a geomancer unearth a sinister ancestral grave.', 134, 'T18', 'Korean - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/muTc5q0q5N4yN4G8K1J4F2j9p4a.jpg', 'https://image.tmdb.org/t/p/w1280/f7J2m0m0p6X6k5q1j1p1p1p1p1p.jpg', 'https://www.youtube.com/watch?v=73_1biulkYk'),
(9, 'Kung Fu Panda 4', 'Po must train a new Dragon Warrior while facing the Chameleon.', 94, 'P', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 16 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/kDp1vUBnMpe8ak4rjgl3cLELqjU.jpg', 'https://image.tmdb.org/t/p/w1280/1XDDXPXGiI8id7MrUxK36ke7gkX.jpg', 'https://www.youtube.com/watch?v=_inKs4eeHiI'),
(10, 'Interstellar', 'Explorers travel through a wormhole in space to ensure humanity''s survival.', 169, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 22 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg', 'https://image.tmdb.org/t/p/w1280/rAiYTsqJJR9asvkF2Id01Stiezq.jpg', 'https://www.youtube.com/watch?v=zSWdZVtXT7E'),
(11, 'The Batman', 'Batman ventures into Gotham''s underworld to uncover corruption.', 176, 'T16', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 14 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/74xTEgt7R36Fpooo50r9T25onhq.jpg', 'https://image.tmdb.org/t/p/w1280/5P8SmMzSNYikXpxil6BYzJ16611.jpg', 'https://www.youtube.com/watch?v=mqqft2x_Aa4'),
(12, 'Top Gun: Maverick', 'Maverick leads Top Gun graduates on a specialized mission.', 130, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/62HCnUTziyWcpDaBO2i1DX17ljH.jpg', 'https://image.tmdb.org/t/p/w1280/odJ4hx6g6vBt4lBWKFD1tI8WS4x.jpg', 'https://www.youtube.com/watch?v=giXco2jaZ_4'),
(13, 'John Wick: Chapter 4', 'John Wick uncovers a path to defeating the High Table.', 169, 'T18', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/vZloFAK7NmvMGKE7VkF5UHaz0I.jpg', 'https://image.tmdb.org/t/p/w1280/h8gHn0OzRogL0GayvWGmBQ4a0Z0.jpg', 'https://www.youtube.com/watch?v=qEVUtrk8_B4'),
(14, 'Inception', 'A thief steals corporate secrets through dream-sharing technology.', 148, 'T16', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 24 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/oYuLEt3zVCKq57qu2F8dT7NIa6f.jpg', 'https://image.tmdb.org/t/p/w1280/s3TBrRGB1iav7gFOCNx3H31MoES.jpg', 'https://www.youtube.com/watch?v=YoHD9XEInc0'),
(15, 'Furiosa: A Mad Max Saga', 'Young Furiosa falls into the hands of a Biker Horde.', 148, 'T18', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 8 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/iADOJ8Zymht2JPMoy3R7xUMZqaC.jpg', 'https://image.tmdb.org/t/p/w1280/wNAhuOZ3Zf86J7NkWUr2qY4OF4W.jpg', 'https://www.youtube.com/watch?v=XJMuhwVlca4'),
(16, 'Alien: Romulus', 'Young space colonizers come face to face with the most terrifying life form.', 119, 'T18', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 6 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/b33nnKl12vfwhW7SQq9Qo3m3Dke.jpg', 'https://image.tmdb.org/t/p/w1280/9SSEUrSqhljBMzRe4aBTh17rUaC.jpg', 'https://www.youtube.com/watch?v=x0XDEhP4MQs'),
(17, 'Twisters', 'An update to the 1996 film Twister about tornado chasing.', 122, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 11 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/pjnD08FlMAIXsfOLKQbvmO0f0MD.jpg', 'https://image.tmdb.org/t/p/w1280/581JR99itkZ0XVRv2vNbhq76G2G.jpg', 'https://www.youtube.com/watch?v=jwaN0wce154'),
(18, 'Kingdom of the Planet of the Apes', 'Many years after Caesar, a young ape questions his history.', 145, 'T13', 'English - Vietnamese Subtitles', DATE_SUB(CURDATE(), INTERVAL 14 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 'NOW_SHOWING', 'https://image.tmdb.org/t/p/w780/gKkl37BQuKTanygYQG1pyYgLVgf.jpg', 'https://image.tmdb.org/t/p/w1280/fqv8v6AycXKsivp1TddsHR3MinQ.jpg', 'https://www.youtube.com/watch?v=XtFI7SNtVpY'),

-- 12 Phim sắp chiếu (COMING_SOON)
(19, 'Joker: Folie a Deux', 'Arthur Fleck awaits trial and finds love at Arkham.', 138, 'T18', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 15 DAY), DATE_ADD(CURDATE(), INTERVAL 60 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/aciP8Km0waTLGEYfLHikGHoxHgk.jpg', 'https://image.tmdb.org/t/p/w1280/uLqNGocnRhmq51680Xj13008p7K.jpg', 'https://www.youtube.com/watch?v=_OKAwz2NiJs'),
(20, 'Gladiator II', 'Lucius enters the Colosseum after his home is conquered.', 148, 'T18', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 25 DAY), DATE_ADD(CURDATE(), INTERVAL 75 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/2cxhvwyEwRlysAmRHbtKN0osugq.jpg', 'https://image.tmdb.org/t/p/w1280/euYIwmwkmz95mnEx7vke1CmhuNG.jpg', 'https://www.youtube.com/watch?v=4rgYUipGJNo'),
(21, 'Moana 2', 'Moana journeys to far seas after receiving an unexpected call.', 100, 'P', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 70 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/m9EtH1j3Toq9iTviJuZ5viinPdt.jpg', 'https://image.tmdb.org/t/p/w1280/tElnmtQ6yszmi5TCkbPhvd74W0r.jpg', 'https://www.youtube.com/watch?v=hDZ7y8RP5HE'),
(22, 'Wicked', 'The untold story of the witches of Oz.', 160, 'P', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 18 DAY), DATE_ADD(CURDATE(), INTERVAL 65 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/xDGbZ0JJ3mYaGKy4Nzd9Kph6M9L.jpg', 'https://image.tmdb.org/t/p/w1280/uKb22E5ww9u494rh9qfQzS338Ww.jpg', 'https://www.youtube.com/watch?v=6COmYeLsz4c'),
(23, 'Mufasa: The Lion King', 'The unlikely rise of the beloved king of the Pride Lands.', 118, 'P', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 30 DAY), DATE_ADD(CURDATE(), INTERVAL 80 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/lurEK87kukWNaHd0z3WsC5bNxRH.jpg', 'https://image.tmdb.org/t/p/w1280/b85bJijvJk7vCg7B9b85bJijvJk.jpg', 'https://www.youtube.com/watch?v=o17MF9vnabg'),
(24, 'Sonic the Hedgehog 3', 'Sonic, Knuckles, and Tails reunite against Shadow.', 110, 'P', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 35 DAY), DATE_ADD(CURDATE(), INTERVAL 85 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/d8Ryb8AunYAuycVKDp5HpdWPKgC.jpg', 'https://image.tmdb.org/t/p/w1280/t5k8q9w9y4J1p1p1p1p1p1p1p1.jpg', 'https://www.youtube.com/watch?v=qSu6i2iFMO0'),
(25, 'Nosferatu', 'A gothic tale of obsession between a haunted young woman and a vampire.', 132, 'T18', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 40 DAY), DATE_ADD(CURDATE(), INTERVAL 90 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/5SsvwE3yR2m6r4y5x2J1p1p1p1.jpg', 'https://image.tmdb.org/t/p/w1280/q8gHn0OzRogL0GayvWGmBQ4a0Z0.jpg', 'https://www.youtube.com/watch?v=73_1biulkYk'),
(26, 'A Quiet Place: Day One', 'Experience the day the world went quiet in New York City.', 99, 'T16', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 50 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/yrpPYKijwd9Ja5urQkqaRzFUm7.jpg', 'https://image.tmdb.org/t/p/w1280/2RVcJbWFmICRDVjdvPv8GFWl58o.jpg', 'https://www.youtube.com/watch?v=YPY7J-flzE8'),
(27, 'Beetlejuice Beetlejuice', 'Three generations of the Deetz family return to Winter River.', 105, 'T13', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_ADD(CURDATE(), INTERVAL 55 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/kKgQzkUCUm0meqZiwVoqqGFJwPT.jpg', 'https://image.tmdb.org/t/p/w1280/1wP1phHo2CROOqzahSVQY8v5970.jpg', 'https://www.youtube.com/watch?v=CoZqL9N6Rx4'),
(28, 'Venom: The Last Dance', 'Eddie and Venom are on the run hunted by both of their worlds.', 109, 'T13', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 22 DAY), DATE_ADD(CURDATE(), INTERVAL 65 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/aosm8NMQ3UzyAcg786hgObtdDrA.jpg', 'https://image.tmdb.org/t/p/w1280/3V4kLQg0kSqksct0umGRVa9Zrr5.jpg', 'https://www.youtube.com/watch?v=__2bjWbetsA'),
(29, 'Captain America: Brave New World', 'Sam Wilson finds himself in the middle of an international incident.', 118, 'T13', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 45 DAY), DATE_ADD(CURDATE(), INTERVAL 95 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/pzIddQEMWhWzfvLI3TwxUG2wYIW.jpg', 'https://image.tmdb.org/t/p/w1280/7h65MWooyURaqSqudyxSt6Vg97h.jpg', 'https://www.youtube.com/watch?v=1pHDWnXmK7Y'),
(30, 'Mission: Impossible - The Final Reckoning', 'Ethan Hunt and his IMF team face their most dangerous mission yet.', 165, 'T16', 'English - Vietnamese Subtitles', DATE_ADD(CURDATE(), INTERVAL 60 DAY), DATE_ADD(CURDATE(), INTERVAL 110 DAY), 'COMING_SOON', 'https://image.tmdb.org/t/p/w780/8cdWjvZQUExUUTzyp4t6EDMubfO.jpg', 'https://image.tmdb.org/t/p/w1280/dvBCdCohwWbsP5qAaglOXagDMtk.jpg', 'https://www.youtube.com/watch?v=73_1biulkYk');

-- -----------------------------------------------------------------------------
-- 7. LIÊN KẾT PHIM VỚI THỂ LOẠI (MOVIE_GENRES)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO movie_genres (movie_id, genre_id) VALUES
(1, 1), (1, 2), (1, 6),
(2, 1), (2, 7), (2, 2),
(3, 3), (3, 8),
(4, 5), (4, 7), (4, 3),
(5, 1), (5, 2), (5, 6),
(6, 1), (6, 2), (6, 6),
(7, 5), (7, 1), (7, 2),
(8, 4), (8, 9), (8, 8),
(9, 5), (9, 1), (9, 7),
(10, 2), (10, 3), (10, 6),
(11, 1), (11, 9), (11, 11),
(12, 1), (12, 3),
(13, 1), (13, 11), (13, 8),
(14, 1), (14, 2), (14, 8),
(15, 1), (15, 2), (15, 6),
(16, 4), (16, 2), (16, 8),
(17, 1), (17, 8), (17, 6),
(18, 1), (18, 2), (18, 6),
(19, 3), (19, 11), (19, 8),
(20, 1), (20, 3), (20, 6),
(21, 5), (21, 6), (21, 7),
(22, 10), (22, 3), (22, 12),
(23, 5), (23, 6), (23, 3),
(24, 5), (24, 1), (24, 7),
(25, 4), (25, 10), (25, 9),
(26, 4), (26, 2), (26, 8),
(27, 7), (27, 10), (27, 4),
(28, 1), (28, 2), (28, 8),
(29, 1), (29, 2), (29, 8),
(30, 1), (30, 8), (30, 6);

-- -----------------------------------------------------------------------------
-- 8. SUẤT CHIẾU PHIM TỰ ĐỘNG (SHOWTIMES: HÔM NAY VÀ 7 NGÀY TỚI QUA 14 PHÒNG)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO showtimes (movie_id, room_id, start_at, end_at, base_price, status)
SELECT
    m.movie_id,
    r.room_id,
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL d.day_offset DAY), t.slot_time) AS start_at,
    TIMESTAMPADD(MINUTE, m.duration_minutes + 15, TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL d.day_offset DAY), t.slot_time)) AS end_at,
    CASE 
        WHEN r.room_type = 'IMAX Laser' THEN 140000.00
        WHEN r.room_type = '4DX Motion' THEN 130000.00
        WHEN r.room_type = 'Dolby Atmos' THEN 105000.00
        ELSE 85000.00
    END AS base_price,
    'ACTIVE' AS status
FROM movies m
CROSS JOIN (
    SELECT 0 AS day_offset UNION ALL
    SELECT 1 UNION ALL
    SELECT 2 UNION ALL
    SELECT 3 UNION ALL
    SELECT 4 UNION ALL
    SELECT 5 UNION ALL
    SELECT 6
) d
CROSS JOIN (
    SELECT '09:30:00' AS slot_time UNION ALL
    SELECT '13:00:00' UNION ALL
    SELECT '16:15:00' UNION ALL
    SELECT '19:30:00' UNION ALL
    SELECT '22:15:00'
) t
JOIN rooms r ON r.room_id = (
    1 + ((m.movie_id * 3 + d.day_offset * 2 + TIME_TO_SEC(t.slot_time) / 3600) MOD 14)
)
WHERE m.status = 'NOW_SHOWING'
  AND (m.movie_id + d.day_offset) % 2 = 0;

-- -----------------------------------------------------------------------------
-- 9. TÀI KHOẢN HỆ THỐNG (ADMIN, MANAGER THEO TỪNG KHU VỰC, STAFF, CUSTOMER)
-- Mật khẩu mặc định: 123456
-- BCrypt Hash: $2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO users (user_id, full_name, email, phone, password_hash, role, cinema_id, account_status, created_at, updated_at) VALUES
-- Admin hệ thống (toàn quyền)
(1, 'BOX Cinema Administrator', 'admin@gmail.com', '0123456789', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
(2, 'System Administrator', 'admin@boxcinema.vn', '0909999990', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),

-- 5 Quản lý rạp (Manager đại diện 5 khu vực / thành phố)
(3, 'Manager Hà Nội', 'manager.hanoi@gmail.com', '0909000001', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 1, 'ACTIVE', NOW(), NOW()),
(4, 'Manager TP.HCM', 'manager.hcm@gmail.com', '0909000002', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 2, 'ACTIVE', NOW(), NOW()),
(5, 'Manager Đà Nẵng', 'manager.danang@gmail.com', '0909000003', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 3, 'ACTIVE', NOW(), NOW()),
(6, 'Manager Hải Phòng', 'manager.haiphong@gmail.com', '0909000004', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 4, 'ACTIVE', NOW(), NOW()),
(7, 'Manager Cần Thơ', 'manager.cantho@gmail.com', '0909000005', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 5, 'ACTIVE', NOW(), NOW()),

-- Tài khoản Manager & Staff tương thích ngược
(8, 'Manager1 (TP.HCM)', 'manager1@gmail.com', '0909999992', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 2, 'ACTIVE', NOW(), NOW()),
(9, 'Linh Pham (Manager)', 'manager@boxcinema.vn', '0901234569', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'MANAGER', 2, 'ACTIVE', NOW(), NOW()),
(10, 'Staff Hà Nội', 'staff.hanoi@gmail.com', '0908000001', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'STAFF', 1, 'ACTIVE', NOW(), NOW()),
(11, 'Staff TP.HCM', 'staff.hcm@gmail.com', '0908000002', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'STAFF', 2, 'ACTIVE', NOW(), NOW()),
(12, 'Staff1', 'staff1@gmail.com', '0909999993', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'STAFF', 2, 'ACTIVE', NOW(), NOW()),

-- Khách hàng mẫu
(13, 'Alex Nguyen', 'customer@gmail.com', '0901000004', '$2a$10$6s6R76Gelgn2VtHb.AbiuOOTCHicJesUsPsMvFBxS9pg02U2hoso.', 'CUSTOMER', NULL, 'ACTIVE', NOW(), NOW());

-- -----------------------------------------------------------------------------
-- 10. DANH MỤC F&B VÀ BẮP NƯỚC (FOOD & BEVERAGES)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO food_category (id, name, description, status) VALUES
(1, 'Bắp rang', 'Bắp rang bơ truyền thống, phô mai và sốt caramel hảo hạng', 'ACTIVE'),
(2, 'Nước uống', 'Nước ngọt có ga giải khát và nước suối tinh khiết', 'ACTIVE'),
(3, 'Đồ ăn', 'Xúc xích nướng, khoai tây chiên giòn rụm và snack', 'ACTIVE'),
(4, 'Combo', 'Các gói combo bắp nước siêu tiết kiệm dành cho cá nhân và nhóm', 'ACTIVE');

INSERT IGNORE INTO food_item (id, category_id, name, description, price, image_url, status, is_available) VALUES
(1, 1, 'Bắp Rang Bơ Truyền Thống', 'Hạt bắp nổ thơm lừng ngào ngạt vị bơ béo ngậy', 55000.00, '/assets/img/food/popcorn-butter.webp', 'ACTIVE', TRUE),
(2, 1, 'Bắp Phô Mai Thượng Hạng', 'Bắp ngô vàng giòn phủ lớp bột phô mai mặn ngọt đậm đà', 65000.00, '/assets/img/food/popcorn-cheese.webp', 'ACTIVE', TRUE),
(3, 1, 'Bắp Sốt Caramel Giòn Cay', 'Vị ngọt thanh đượm sốt caramel giòn tan từng miếng', 65000.00, '/assets/img/food/popcorn-caramel.webp', 'ACTIVE', TRUE),
(4, 2, 'Coca-Cola Tươi', 'Nước ngọt Coca-Cola mát lạnh sảng khoái', 35000.00, '/assets/img/food/coca-cola.webp', 'ACTIVE', TRUE),
(5, 2, 'Sprite Chanh Mát', 'Nước giải khát vị chanh sảng khoái bất tận', 35000.00, '/assets/img/food/sprite.webp', 'ACTIVE', TRUE),
(6, 2, 'Nước Suối Dasani', 'Nước khoáng tinh khiết đóng chai 500ml', 20000.00, '/assets/img/food/water.webp', 'ACTIVE', TRUE),
(7, 3, 'Xúc Xích Nướng Phô Mai', 'Xúc xích Đức xông khói nướng nóng kèm sốt mù tạt mật ong', 45000.00, '/assets/img/food/sausage.webp', 'ACTIVE', TRUE),
(8, 3, 'Khoai Tây Lắc Phô Mai', 'Khoai tây chiên giòn rụm lắc phô mai thơm phức', 45000.00, '/assets/img/food/fries.webp', 'ACTIVE', TRUE);

INSERT IGNORE INTO food_variant (id, food_item_id, name, price, status) VALUES
(1, 1, 'Size Tiêu Chuẩn (M)', 55000.00, 'ACTIVE'),
(2, 1, 'Size Lớn (L)', 69000.00, 'ACTIVE'),
(3, 2, 'Size Tiêu Chuẩn (M)', 65000.00, 'ACTIVE'),
(4, 2, 'Size Lớn (L)', 79000.00, 'ACTIVE'),
(5, 3, 'Size Tiêu Chuẩn (M)', 65000.00, 'ACTIVE'),
(6, 3, 'Size Lớn (L)', 79000.00, 'ACTIVE'),
(7, 4, 'Size Vừa (22oz)', 35000.00, 'ACTIVE'),
(8, 4, 'Size Lớn (32oz)', 45000.00, 'ACTIVE'),
(9, 5, 'Size Vừa (22oz)', 35000.00, 'ACTIVE'),
(10, 5, 'Size Lớn (32oz)', 45000.00, 'ACTIVE');

INSERT IGNORE INTO food_combo (id, name, description, price, image_url, status, is_available) VALUES
(1, 'Solo Combo', '1 Bắp rang bơ thơm lớn + 1 Nước ngọt có ga 32oz', 89000.00, '/assets/img/food/combo-solo.webp', 'ACTIVE', TRUE),
(2, 'Couple Movie Night Combo', '1 Bắp lớn (tự chọn vị) + 2 Nước ngọt 32oz + 1 Khoai tây lắc', 139000.00, '/assets/img/food/combo-couple.webp', 'ACTIVE', TRUE),
(3, 'VIP Blockbuster Party Combo', '2 Bắp khổng lồ + 4 Nước ngọt lớn + 2 Xúc xích nướng phô mai', 249000.00, '/assets/img/food/combo-vip.webp', 'ACTIVE', TRUE);

INSERT IGNORE INTO food_combo_item (id, combo_id, food_item_id, variant_id, quantity) VALUES
(1, 1, 1, 2, 1),
(2, 1, 4, 8, 1),
(3, 2, 2, 4, 1),
(4, 2, 4, 8, 2),
(5, 2, 8, NULL, 1),
(6, 3, 1, 2, 2),
(7, 3, 4, 8, 4),
(8, 3, 7, NULL, 2);

INSERT IGNORE INTO food_inventory (food_item_id, on_hand_quantity, reserved_quantity)
SELECT id, 500, 0 FROM food_item;

-- Bảng sản phẩm dùng chung (Admin products suite)
INSERT IGNORE INTO products (product_id, product_name, product_type, description, current_price, status) VALUES
(1, 'Solo Combo', 'COMBO', '1 Bắp lớn + 1 Nước ngọt 32oz', 89000.00, 'ACTIVE'),
(2, 'Couple Movie Night Combo', 'COMBO', '1 Bắp lớn + 2 Nước ngọt + 1 Khoai tây lắc', 139000.00, 'ACTIVE'),
(3, 'VIP Blockbuster Party Combo', 'COMBO', '2 Bắp lớn + 4 Nước ngọt + 2 Xúc xích nướng', 249000.00, 'ACTIVE'),
(4, 'Bắp Rang Bơ Truyền Thống', 'FOOD', 'Bắp rang bơ giòn rụm ngào bơ thơm', 55000.00, 'ACTIVE'),
(5, 'Coca-Cola Tươi 32oz', 'DRINK', 'Nước ngọt Coca-Cola mát lạnh sảng khoái', 39000.00, 'ACTIVE');

-- -----------------------------------------------------------------------------
-- 11. MÃ KHUYẾN MÃI & VOUCHER (PROMOTIONS)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO promotions (
    promotion_id, promotion_name, description, voucher_code,
    discount_type, discount_value, max_discount, min_order_amount,
    applicable_scope, start_at, end_at, usage_limit, usage_count, per_user_limit, status
) VALUES
(1, 'Giảm 10.000đ cho đơn từ 50.000đ', 'Voucher giảm giá cố định cho khách hàng', 'BOX10K', 'FIXED', 10000.00, 10000.00, 50000.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1000, 0, 5, 'ACTIVE'),
(2, 'Giảm 50% tối đa 30.000đ', 'Voucher giảm phần trăm có chặn mức tối đa', 'BOX50', 'PERCENT', 50.00, 30000.00, 0.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 500, 0, 2, 'ACTIVE'),
(3, 'Giảm 5.000đ không giới hạn đơn hàng', 'Voucher giảm giá áp dụng mọi đơn', 'BOX5K', 'FIXED', 5000.00, 5000.00, 0.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 2000, 0, 10, 'ACTIVE'),
(4, 'Giảm 100% tối đa 100.000đ', 'Voucher xem phim miễn phí có chặn trần', 'BOXFREE', 'PERCENT', 100.00, 100000.00, 0.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 100, 0, 1, 'ACTIVE'),
(5, 'Giảm 20.000đ cho đơn từ 100.000đ', 'Ưu đãi chào bạn mới', 'BOX20K', 'FIXED', 20000.00, 20000.00, 100000.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1000, 0, 2, 'ACTIVE'),
(6, 'Ưu Đãi Thứ Tư Vui Vẻ - Giảm 15%', 'Giảm 15% tối đa 50K cho đơn từ 150K', 'BOXMIDWEEK', 'PERCENT', 15.00, 50000.00, 150000.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 500, 0, 1, 'ACTIVE'),
(7, 'Đại Tiệc Phim Bom Tấn - Giảm 50K', 'Giảm 50K cho đơn hàng từ 250K', 'VIPPARTY', 'FIXED', 50000.00, 50000.00, 250000.00, 'ALL', '2026-01-01 00:00:00', '2027-12-31 23:59:59', 200, 0, 2, 'ACTIVE');

-- -----------------------------------------------------------------------------

-- Default Refund Governance Limits & F&B Policy Configs
INSERT IGNORE INTO refund_limit_configs (config_key, limit_amount_vnd, description, is_active) VALUES
    ('MANAGER_PER_REQUEST', 500000, 'Max VND a Manager can approve for a single refund request without Admin override', 1),
    ('MANAGER_DAILY', 2000000, 'Max cumulative VND a single Manager can approve per Asia/Ho_Chi_Minh calendar day', 1),
    ('CINEMA_DAILY', 5000000, 'Max cumulative VND a Cinema branch can approve per Asia/Ho_Chi_Minh calendar day', 1),
    ('INCIDENT_CUMULATIVE', 10000000, 'Max cumulative VND approved across all refund requests linked to a single incident', 1);

INSERT IGNORE INTO fnb_policy_configs (config_key, config_value, description) VALUES
    ('FNB_COMPLAINT_WINDOW_HOURS', '24', 'Default post-fulfillment complaint window (hours) for delivered wrong/missing/faulty F&B items.');

INSERT IGNORE INTO manager_cinema_assignments (manager_user_id, cinema_id, status, active_pair_lock, effective_start_at, assignment_reason)
SELECT u.user_id, u.cinema_id, 'ACTIVE', CONCAT(u.user_id, ':', u.cinema_id), COALESCE(u.updated_at, u.created_at, CURRENT_TIMESTAMP), 'Initial cinema manager assignment'
FROM users u
JOIN cinemas c ON c.cinema_id = u.cinema_id
WHERE UPPER(u.role) = 'MANAGER' AND u.cinema_id IS NOT NULL;

-- Verification Summary
SELECT
    (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()) AS total_tables,
    (SELECT COUNT(*) FROM cinemas) AS total_cinemas,
    (SELECT COUNT(*) FROM rooms) AS total_rooms,
    (SELECT COUNT(*) FROM seats) AS total_seats,
    (SELECT COUNT(*) FROM movies) AS total_movies,
    (SELECT COUNT(*) FROM showtimes) AS total_showtimes,
    (SELECT COUNT(*) FROM users) AS total_users,
    (SELECT COUNT(*) FROM food_item) AS total_food_items,
    (SELECT COUNT(*) FROM promotions) AS total_vouchers;
