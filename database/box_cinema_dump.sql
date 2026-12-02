-- MySQL dump 10.13  Distrib 8.0.43, for Win64 (x86_64)
--
-- Host: localhost    Database: box_cinema
-- ------------------------------------------------------
-- Server version	8.0.43

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `box_cinema`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `box_cinema` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `box_cinema`;

--
-- Table structure for table `booking_checkin`
--

DROP TABLE IF EXISTS `booking_checkin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_checkin` (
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
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_checkin`
--

LOCK TABLES `booking_checkin` WRITE;
/*!40000 ALTER TABLE `booking_checkin` DISABLE KEYS */;
INSERT INTO `booking_checkin` VALUES (1,2,3,'2026-11-16 20:01:37','SUCCESS'),(2,5,1,'2026-11-16 20:18:20','SUCCESS');
/*!40000 ALTER TABLE `booking_checkin` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_food_item`
--

DROP TABLE IF EXISTS `booking_food_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_food_item` (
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
) ENGINE=InnoDB AUTO_INCREMENT=58 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_food_item`
--

LOCK TABLES `booking_food_item` WRITE;
/*!40000 ALTER TABLE `booking_food_item` DISABLE KEYS */;
INSERT INTO `booking_food_item` VALUES (3,2,'FOOD',1,2,NULL,'Bắp Rang Bơ Truyền Thống','Size Lớn (L)',1,69000.00,69000.00,0.00,69000.00,1,0,0,'DELIVERED'),(4,2,'COMBO',NULL,NULL,1,'Solo Combo',NULL,1,89000.00,89000.00,0.00,89000.00,1,0,0,'DELIVERED'),(5,5,'COMBO',NULL,NULL,1,'Solo Combo',NULL,1,89000.00,89000.00,0.00,89000.00,0,0,0,'PENDING'),(6,7,'FOOD',4,1,NULL,'Coca-Cola Tươi','Size Tiêu Chuẩn (M)',1,55000.00,55000.00,0.00,55000.00,0,0,0,'PENDING'),(7,7,'COMBO',NULL,NULL,1,'Solo Combo',NULL,1,89000.00,89000.00,0.00,89000.00,0,0,0,'PENDING'),(8,9,'COMBO',NULL,NULL,1,'Solo Combo',NULL,1,8900.00,8900.00,0.00,8900.00,0,0,0,'PENDING'),(9,15,'FOOD',7,NULL,NULL,'Xúc Xích Nướng Phô Mai',NULL,1,4500.00,4500.00,0.00,4500.00,0,0,0,'RELEASED'),(10,16,'COMBO',NULL,NULL,2,'Couple Movie Night Combo',NULL,1,13900.00,13900.00,0.00,13900.00,0,0,0,'PENDING');
/*!40000 ALTER TABLE `booking_food_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_food_item_component`
--

DROP TABLE IF EXISTS `booking_food_item_component`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_food_item_component` (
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
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_food_item_component`
--

LOCK TABLES `booking_food_item_component` WRITE;
/*!40000 ALTER TABLE `booking_food_item_component` DISABLE KEYS */;
INSERT INTO `booking_food_item_component` VALUES (34,4,2,1,2,1,'Bắp Rang Bơ Truyền Thống','Size Lớn (L)',1,1,6900.00,53868.42,53868.00,0.00,53868.00,1,0,0,'DELIVERED','2026-11-21 21:29:28'),(35,4,2,4,8,2,'Coca-Cola Tươi','Size Lớn (32oz)',1,1,4500.00,35131.58,35132.00,0.00,35132.00,1,0,0,'DELIVERED','2026-11-21 21:29:28'),(36,5,5,1,2,1,'Bắp Rang Bơ Truyền Thống','Size Lớn (L)',1,1,6900.00,53868.42,53868.00,0.00,53868.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(37,5,5,4,8,2,'Coca-Cola Tươi','Size Lớn (32oz)',1,1,4500.00,35131.58,35132.00,0.00,35132.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(38,7,7,1,2,1,'Bắp Rang Bơ Truyền Thống','Size Lớn (L)',1,1,6900.00,53868.42,53868.00,0.00,53868.00,0,1,0,'REFUNDED','2026-11-21 21:29:28'),(39,7,7,4,8,2,'Coca-Cola Tươi','Size Lớn (32oz)',1,1,4500.00,35131.58,35132.00,0.00,35132.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(40,8,9,1,2,1,'Bắp Rang Bơ Truyền Thống','Size Lớn (L)',1,1,6900.00,5386.84,5387.00,0.00,5387.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(41,8,9,4,8,2,'Coca-Cola Tươi','Size Lớn (32oz)',1,1,4500.00,3513.16,3513.00,0.00,3513.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(42,10,16,2,4,3,'Bắp Phô Mai Thượng Hạng','Size Lớn (L)',1,1,7900.00,5131.31,5131.00,0.00,5131.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(43,10,16,4,8,4,'Coca-Cola Tươi','Size Lớn (32oz)',2,2,4500.00,2922.90,5846.00,0.00,5846.00,0,0,0,'PENDING','2026-11-21 21:29:28'),(44,10,16,8,NULL,5,'Khoai Tây Lắc Phô Mai',NULL,1,1,4500.00,2922.90,2923.00,0.00,2923.00,0,0,0,'PENDING','2026-11-21 21:29:28');
/*!40000 ALTER TABLE `booking_food_item_component` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_items`
--

DROP TABLE IF EXISTS `booking_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_items` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_items`
--

LOCK TABLES `booking_items` WRITE;
/*!40000 ALTER TABLE `booking_items` DISABLE KEYS */;
/*!40000 ALTER TABLE `booking_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_qr`
--

DROP TABLE IF EXISTS `booking_qr`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_qr` (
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
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_qr`
--

LOCK TABLES `booking_qr` WRITE;
/*!40000 ALTER TABLE `booking_qr` DISABLE KEYS */;
INSERT INTO `booking_qr` VALUES (1,2,'70c7eb526c54340ebde78faf65eb6c8c5f46aaa0c18db616329655f18a252304','WgE8xmE3FP2dSd2QQiYzlb0qUjsTEXDhrsOheyRaSNxHfM78h7Xx6arWUCH9HFH5DJWr21ulmnTgohKw8/4Lsf1pTlQv7aTeSA9k35oWHi0=','USED','2026-11-16 19:55:39','2026-11-17 05:26:00',NULL,NULL,NULL,NULL),(2,5,'cacfbadbf1659ce787baa3dbd6e7a5300cb6cf3bc302f0c257adb6c6adb3ffcb','QOS4fo2CFohD86ZassqloQ064pB4rtmuavJBwIRDDtQihxMQ/ZLKvHd1P7Hk8eOYpx++rL8Pq4FwK4cv1IlrZJSt3oYFbU9/chwKd7tv+xo=','USED','2026-11-16 20:16:38','2026-11-17 02:56:00',NULL,NULL,NULL,NULL),(3,7,'da053c1dabd5b09fa40b87158a19385155b8aef4cccddfd857693afbddfd3a0a','KNrKknYVv0UhNTrJlS6J64ceYvOua6zztxOLavxYAdno0ePtFgxGZIaCzRjsKriaE+nMhYLms0TgOSv9ZlpQ7ZSt3oYFbU9/chwKd7tv+xo=','ACTIVE','2026-11-16 20:39:36','2026-11-17 02:56:00',NULL,NULL,NULL,NULL),(4,8,'8491ee56e61082b3693c9268712556773b9d1e6f16d1a6082ca93d32048ee2d7','1AH2o64GV9IVIrc7k8I1daHs7/0ZqycrYO/P0v2NwJ3P9fZMNEaB/4aoQXHw0WIECr0AXO22DkMSw+r28MskbpSt3oYFbU9/chwKd7tv+xo=','ACTIVE','2026-11-16 20:48:18','2026-11-17 15:14:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/42d8576569e02cf6c28d23c306f8e3ec8390da2aa8bd9a1cec2857cfda93784b','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-8.png'),(5,9,'e4861b721c6b7ec812c4c4c55d7bedbde2b5eed94d5d4a1b16a738c8cddd54b3','I+/XTMYZvzmukWlqGiiEFtDZgSdat8I3diIC0E8dY+pgm04QR2wQfR+hr8ipDV4blK3ehgVtT39yHAp3u2/7Gg==','ACTIVE','2026-11-17 10:50:02','2026-11-17 17:29:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/BOX1.fM1pddCHQtzCHSPszs-YO-vDcQjXBfxicVx8QUZ5r0U','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-9.png'),(6,10,'cd6f983f5eebf6ed7e2708b9f416160028877eb02778040003d0b5fa351a7dd2','SMgKc2SBFpcnRuAJkErz0h7mQ9kARJiCSl+YnBQj4sOEDWU+vKeAOu43U/FTlPCIlK3ehgVtT39yHAp3u2/7Gg==','ACTIVE','2026-11-17 10:58:04','2026-11-17 17:29:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/BOX1._M5M6xOk7zdAhlv_It2fiVKdpNXqow6zSbb0aFntT6M','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-10.png'),(7,11,'c2c71470b0488666904894b42a2fd2de7c0933d911be22d08a0c8ac6f3f17ae8','gFyfvKJSynKE5nxotGQiFJTHKNjtqjHaFxN7lqv2xSD6tHfsSHwaQ9KvdYnZp+UDlK3ehgVtT39yHAp3u2/7Gg==','ACTIVE','2026-11-17 12:46:40','2026-11-17 19:56:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/BOX1._EY-9c59AKDlw-h4VXMVEEst0stzPraBUPsil-gEJcY','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-11.png'),(8,12,'614e4665d80fde7044a52a961b0afc8a85af70ab7867e0085cad14c0a0dd63fb','BM+tUzZ41x7lft+1I6THgUSmyOZP3upMOj2ftiiLiYaVossR4Gw/wvcDJPuTmQnGlK3ehgVtT39yHAp3u2/7Gg==','ACTIVE','2026-11-17 12:51:19','2026-11-17 19:44:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/BOX1.Jh-zDW0gpoIXkXWqwxX7zgtJuAcnC-yYQ6OvLLR0f0o','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-12.png'),(9,16,'c6ccfb97c09e8ef92f60d4a43e9ecf83c3eaf0cbe060a023655af405feaf717c','SMo/HGGcHSCxhkIvvNRntkhVboXFSlM4bnh8vcU2mqotTUmx3tQPpCc1um0GDEIElK3ehgVtT39yHAp3u2/7Gg==','ACTIVE','2026-11-17 14:59:41','2026-11-17 22:08:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/BOX1._NMe7cChG4NakuNe6R-AUPci9U8qKQTrpuTuq-c8Z0s','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-16.png'),(17,67,'ee4cc7698cf16f5ace603e6a18016a06cd1273835599352169e8020925bbacb5','GCM1:wL4YmTMpbGUjOEoyLEG9am3gBUdPYZmDBsiU11/nzP5Y9yEiIW6oMvXO3h1scDWl/nwuJsjg4ogUwTTXuy7/PNRvKnYbKN3GWUaL+g==','REVOKED','2026-11-28 19:09:02','2026-12-01 01:10:00',NULL,NULL,'https://absence-turret-chapped.ngrok-free.dev/t/BOX1.9pv9geoPUxOhRZc7fT0Jpn1i9DOYxhBze6BKoTAkDE4','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-67.png'),(18,69,'5f36b3b906c11a4ac02b7be5bee49d7a723d4863eb37314b7d8aff05dd60f50b','GCM1:C/5xD/eZEXbc7M6ywEk/00/y+0pU7BNbXA1qo6MPaj6+ETlz6KWsDk/bScX5Um14WB4ST+kbYQZAmLpu9MoBkNP50vpIpHbstz5aLQ==','REVOKED','2026-12-01 15:36:25','2026-12-01 23:14:00',NULL,NULL,'http://localhost:8080/t/BOX1.58OFiXqJ6ITCLR3lR-G2cRYiuC5Av8Gf8S5p3Df8nic','C:\\Users\\dangi\\.gemini\\antigravity\\scratch\\MockProject-Group5\\uploads\\booking-qr\\qr-booking-69.png');
/*!40000 ALTER TABLE `booking_qr` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_seats`
--

DROP TABLE IF EXISTS `booking_seats`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_seats` (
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
) ENGINE=InnoDB AUTO_INCREMENT=77 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_seats`
--

LOCK TABLES `booking_seats` WRITE;
/*!40000 ALTER TABLE `booking_seats` DISABLE KEYS */;
INSERT INTO `booking_seats` VALUES (3,2,1033,90000.00,90000.00,0.00,90000.00,'A1','BOOKED',NULL),(4,2,1034,90000.00,90000.00,0.00,90000.00,'A2','BOOKED',NULL),(5,5,8,120000.00,120000.00,0.00,120000.00,'C5','BOOKED',NULL),(6,5,30,120000.00,120000.00,0.00,120000.00,'C6','BOOKED',NULL),(7,6,1037,120000.00,120000.00,0.00,120000.00,'C8','EXPIRED',NULL),(8,6,1039,120000.00,120000.00,0.00,120000.00,'C9','EXPIRED',NULL),(9,7,1040,90000.00,90000.00,0.00,90000.00,'A3','BOOKED',NULL),(10,7,1041,90000.00,90000.00,0.00,90000.00,'A4','BOOKED',NULL),(11,8,1037,12000.00,12000.00,0.00,12000.00,'C8','BOOKED',NULL),(12,8,1039,12000.00,12000.00,0.00,12000.00,'C9','BOOKED',NULL),(13,9,1393,12000.00,12000.00,0.00,12000.00,'E9','BOOKED',NULL),(14,9,1394,12000.00,12000.00,0.00,12000.00,'E10','BOOKED',NULL),(15,10,1395,12000.00,12000.00,0.00,12000.00,'D9','BOOKED',NULL),(16,10,1397,12000.00,12000.00,0.00,12000.00,'D10','BOOKED',NULL),(17,11,1398,12000.00,12000.00,0.00,12000.00,'E10','BOOKED',NULL),(18,12,1401,12000.00,12000.00,0.00,12000.00,'E9','BOOKED',NULL),(19,13,1399,12000.00,12000.00,0.00,12000.00,'E10','EXPIRED',NULL),(20,14,1399,12000.00,12000.00,0.00,12000.00,'E10','EXPIRED',NULL),(21,14,1404,12000.00,12000.00,0.00,12000.00,'E8','EXPIRED',NULL),(22,15,1405,14000.00,14000.00,0.00,14000.00,'F5','EXPIRED',NULL),(23,15,1406,14000.00,14000.00,0.00,14000.00,'F6','EXPIRED',NULL),(24,16,1479,16000.00,16000.00,0.00,16000.00,'D6','BOOKED',NULL),(25,16,1480,16000.00,16000.00,0.00,16000.00,'D7','BOOKED',NULL),(26,17,1553,12000.00,12000.00,0.00,0.00,'E9','EXPIRED',NULL),(27,17,1555,12000.00,12000.00,0.00,0.00,'E10','EXPIRED',NULL),(67,65,1556,4000.00,4000.00,0.00,4000.00,'E9','EXPIRED',NULL),(68,65,1557,4000.00,4000.00,0.00,4000.00,'E10','EXPIRED',NULL),(69,66,1558,6000.00,6000.00,0.00,6000.00,'F9','EXPIRED',NULL),(70,66,1559,6000.00,6000.00,0.00,6000.00,'F10','EXPIRED',NULL),(71,67,1556,4000.00,4000.00,0.00,4000.00,'E9','REFUNDED',NULL),(72,67,1557,4000.00,4000.00,0.00,4000.00,'E10','REFUNDED',NULL),(73,68,1561,148000.00,148000.00,0.00,148000.00,'E10','EXPIRED',NULL),(74,68,1560,148000.00,148000.00,0.00,148000.00,'E9','EXPIRED',NULL),(75,69,1562,19500.00,19500.00,0.00,19500.00,'F9','REFUNDED',NULL),(76,69,1563,19500.00,19500.00,0.00,19500.00,'F10','REFUNDED',NULL);
/*!40000 ALTER TABLE `booking_seats` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookings`
--

DROP TABLE IF EXISTS `bookings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookings` (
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
) ENGINE=InnoDB AUTO_INCREMENT=70 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookings`
--

LOCK TABLES `bookings` WRITE;
/*!40000 ALTER TABLE `bookings` DISABLE KEYS */;
INSERT INTO `bookings` VALUES (2,'BOX-20261116-8110',11,1,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_AND_FOOD','Nguyễn Văn Đoan','doannguyen@example.com','0987654321',180000.00,158000.00,338000.00,0.00,0.00,338000.00,'CONFIRMED','2026-11-16 20:05:29','2026-11-16 19:55:39','2026-11-16 19:55:15','2026-11-21 20:43:09','2026-11-16 20:05:15',NULL),(3,'BOX-20261116-1733',NULL,1,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','Khách vãng lai','testpayos@gmail.com','0987654321',0.00,0.00,0.00,0.00,0.00,0.00,'EXPIRED','2026-11-16 20:24:47',NULL,'2026-11-16 20:14:46','2026-11-28 18:35:48','2026-11-16 20:24:46','2026-11-28 18:35:47'),(4,'BOX-20261116-2330',NULL,33,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','Khách vãng lai','candydark05@gmail.com','0987654321',0.00,0.00,0.00,0.00,0.00,0.00,'EXPIRED','2026-11-16 20:25:46',NULL,'2026-11-16 20:15:46','2026-11-28 18:35:48','2026-11-16 20:25:46','2026-11-28 18:35:47'),(5,'BOX-20261116-1225',11,33,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_AND_FOOD','Đặng Ích Dũng','candydark05@gmail.com','0967629020',240000.00,89000.00,329000.00,0.00,0.00,329000.00,'CONFIRMED','2026-11-16 20:26:32','2026-11-16 20:16:38','2026-11-16 20:16:32','2026-11-21 20:43:09','2026-11-16 20:26:32',NULL),(6,'BOX-20261116-6456',11,122,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',240000.00,0.00,240000.00,0.00,0.00,240000.00,'EXPIRED','2026-11-16 20:49:22',NULL,'2026-11-16 20:39:22','2026-11-28 18:35:48','2026-11-16 20:49:22','2026-11-28 18:35:47'),(7,'BOX-20261116-8735',11,33,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_AND_FOOD','Đặng Ích Dũng','candydark05@gmail.com','0967629020',180000.00,144000.00,324000.00,0.00,0.00,324000.00,'CONFIRMED','2026-11-16 20:49:23','2026-11-16 20:39:36','2026-11-16 20:39:23','2026-11-21 20:43:09','2026-11-16 20:49:23',NULL),(8,'BOX-20261116-3484',11,122,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',24000.00,0.00,24000.00,0.00,0.00,24000.00,'CONFIRMED','2026-11-16 20:56:09','2026-11-16 20:48:18','2026-11-16 20:46:09','2026-11-21 20:43:09','2026-11-16 20:56:09',NULL),(9,'BOX-20261117-6774',11,778,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_AND_FOOD','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',24000.00,8900.00,32900.00,0.00,0.00,32900.00,'CONFIRMED','2026-11-17 10:55:59','2026-11-17 10:50:02','2026-11-17 10:45:58','2026-11-21 20:43:09','2026-11-17 10:55:58',NULL),(10,'BOX-20261117-1821',11,778,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',24000.00,0.00,24000.00,0.00,0.00,24000.00,'CONFIRMED','2026-11-17 11:07:33','2026-11-17 10:58:04','2026-11-17 10:57:33','2026-11-21 20:43:09','2026-11-17 11:07:33',NULL),(11,'BOX-20261117-8499',11,763,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',12000.00,0.00,12000.00,0.00,0.00,12000.00,'CONFIRMED','2026-11-17 12:55:45','2026-11-17 12:46:40','2026-11-17 12:45:44','2026-11-21 20:43:09','2026-11-17 12:55:44',NULL),(12,'BOX-20261117-3050',186,764,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','Dũng Đặng','dangichdung88@gmail.com','+84967629029',12000.00,0.00,12000.00,0.00,0.00,12000.00,'CONFIRMED','2026-11-17 13:00:30','2026-11-17 12:51:19','2026-11-17 12:50:30','2026-11-21 20:43:09','2026-11-17 13:00:30',NULL),(13,'BOX-20261117-2727',11,764,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',12000.00,0.00,12000.00,0.00,0.00,12000.00,'EXPIRED','2026-11-17 13:05:13',NULL,'2026-11-17 12:55:13','2026-11-28 18:35:48','2026-11-17 13:05:13','2026-11-28 18:35:47'),(14,'BOX-20261117-3997',11,764,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',24000.00,0.00,24000.00,0.00,0.00,24000.00,'EXPIRED','2026-11-17 13:07:50',NULL,'2026-11-17 12:57:50','2026-11-28 18:35:48','2026-11-17 13:07:50','2026-11-28 18:35:47'),(15,'BOX-20261117-8094',11,750,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_AND_FOOD','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',28000.00,4500.00,32500.00,0.00,0.00,32500.00,'EXPIRED','2026-11-17 13:58:16',NULL,'2026-11-17 13:48:16','2026-11-28 18:35:48','2026-11-17 13:58:16','2026-11-28 18:35:47'),(16,'BOX-20261117-4375',186,911,3,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_AND_FOOD','Dũng Đặng','dangichdung88@gmail.com','+84967629029',32000.00,13900.00,45900.00,0.00,0.00,45900.00,'CONFIRMED','2026-11-17 15:07:40','2026-11-17 14:59:41','2026-11-17 14:57:39','2026-11-21 20:43:09','2026-11-17 15:07:39',NULL),(17,'BOX-20261118-9137',11,752,3,NULL,2,'BOXDUO',NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020',24000.00,0.00,24000.00,24000.00,0.00,0.00,'EXPIRED','2026-11-18 15:34:50',NULL,'2026-11-18 15:24:49','2026-11-28 18:35:48','2026-11-18 15:34:49','2026-11-28 18:35:47'),(65,'BOX-20261128-2813',625,1665,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','doanhnguyenvan273@gmail.com','+84967629021',8000.00,0.00,8000.00,0.00,0.00,8000.00,'EXPIRED','2026-11-28 19:07:29',NULL,'2026-11-28 18:57:29','2026-11-28 19:07:33','2026-11-28 19:07:29','2026-11-28 19:07:33'),(66,'BOX-20261128-5551',625,1665,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','doanhnguyenvan273@gmail.com','+84967629021',12000.00,0.00,12000.00,0.00,0.00,12000.00,'EXPIRED','2026-11-28 19:10:05',NULL,'2026-11-28 19:00:05','2026-11-28 19:10:09','2026-11-28 19:10:05','2026-11-28 19:10:09'),(67,'BOX-20261128-8650',625,1665,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','doanhnguyenvan273@gmail.com','+84967629021',8000.00,0.00,8000.00,0.00,0.00,8000.00,'REFUNDED','2026-11-28 19:18:07','2026-11-28 19:09:02','2026-11-28 19:08:07','2026-11-28 19:33:46','2026-11-28 19:18:07',NULL),(68,'BOX-20261201-7263',625,1678,2,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','doanhnguyenvan273@gmail.com','+84967629021',296000.00,0.00,296000.00,0.00,0.00,296000.00,'EXPIRED','2026-12-01 15:34:19',NULL,'2026-12-01 15:24:19','2026-12-01 15:34:24','2026-12-01 15:34:19','2026-12-01 15:34:24'),(69,'BOX-20261201-3926',625,1677,2,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,'ONLINE','TICKET_ONLY','8 Đặng Ích Dũng','doanhnguyenvan273@gmail.com','+84967629021',39000.00,0.00,39000.00,0.00,0.00,39000.00,'REFUNDED','2026-12-01 15:38:10','2026-12-01 15:36:25','2026-12-01 15:28:10','2026-12-02 00:30:54','2026-12-01 15:38:10',NULL);
/*!40000 ALTER TABLE `bookings` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cinemas`
--

DROP TABLE IF EXISTS `cinemas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cinemas` (
  `cinema_id` bigint NOT NULL AUTO_INCREMENT,
  `cinema_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `city` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`cinema_id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cinemas`
--

LOCK TABLES `cinemas` WRITE;
/*!40000 ALTER TABLE `cinemas` DISABLE KEYS */;
INSERT INTO `cinemas` VALUES (1,'BOX Cinema Royal City','Floor B2, Vincom Mega Mall Royal City, 72A Nguyen Trai','Ha Noi','02473001234','royalcity@boxcinema.vn','ACTIVE','2026-11-16 14:05:05'),(2,'BOX Cinema Landmark 81','Floor B1, Landmark 81 Tower, 720A Dien Bien Phu, Ward 22, Binh Thanh','Ho Chi Minh City','02873005678','landmark81@boxcinema.vn','ACTIVE','2026-11-16 14:05:05'),(3,'BOX Cinema Da Nang Riverside','36 Bach Dang Street, Hai Chau 1 Ward, Hai Chau District','Da Nang','02363889999','danang@boxcinema.vn','ACTIVE','2026-11-16 14:05:05');
/*!40000 ALTER TABLE `cinemas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_bank_accounts`
--

DROP TABLE IF EXISTS `customer_bank_accounts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer_bank_accounts` (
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
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_bank_accounts`
--

LOCK TABLES `customer_bank_accounts` WRITE;
/*!40000 ALTER TABLE `customer_bank_accounts` DISABLE KEYS */;
INSERT INTO `customer_bank_accounts` VALUES (1,625,'970422','MB Bank (MBBank)','GCM1:3+5EYfQNjn+7H5EZUDyaYiNCf8ro0X6jkkvfCfjRUl5yFcgUC0o=','******3118','059a937b3fba22fe9c0048a52e3e42beab905a3530fe1f0e62ca56feb2d741f9','NGUYEN VAN DOANH',NULL,0,'2026-11-28 19:12:31','2026-11-28 19:12:31');
/*!40000 ALTER TABLE `customer_bank_accounts` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `email_outbox`
--

DROP TABLE IF EXISTS `email_outbox`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `email_outbox` (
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
) ENGINE=InnoDB AUTO_INCREMENT=210 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `email_outbox`
--

LOCK TABLES `email_outbox` WRITE;
/*!40000 ALTER TABLE `email_outbox` DISABLE KEYS */;
INSERT INTO `email_outbox` VALUES (1,2,NULL,'doannguyen@example.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'FAILED',3,'2026-11-16 19:55:39',NULL,'org.hibernate.loader.MultipleBagFetchException: cannot simultaneously fetch multiple bags: [com.boxcinema.entity.Booking.bookingFoodItems, com.boxcinema.entity.Booking.bookingSeats]',NULL,NULL,NULL),(2,5,NULL,'candydark05@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-16 20:16:38','2026-11-16 20:16:45',NULL,NULL,NULL,NULL),(3,7,NULL,'candydark05@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-16 20:39:36','2026-11-16 20:39:43',NULL,NULL,NULL,NULL),(4,8,NULL,'dangichdung87@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-16 20:48:18','2026-11-16 20:48:23',NULL,NULL,NULL,NULL),(5,8,NULL,'dangichdung87@gmail.com','RESEND_CONFIRMATION',NULL,NULL,NULL,'FAILED',3,'2026-11-16 23:58:04',NULL,'Vui lòng đăng nhập để truy cập thông tin vé của đơn hàng này.',NULL,NULL,NULL),(6,9,NULL,'dangichdung87@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',2,'2026-11-17 10:50:02','2026-11-17 10:55:20',NULL,NULL,NULL,NULL),(7,10,NULL,'dangichdung87@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-17 10:58:04','2026-11-17 10:58:09',NULL,NULL,NULL,NULL),(8,10,NULL,'dangichdung87@gmail.com','RESEND_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-17 11:02:31','2026-11-17 11:02:41',NULL,NULL,NULL,NULL),(9,11,NULL,'dangichdung87@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-17 12:46:40','2026-11-17 12:46:49',NULL,NULL,NULL,NULL),(10,12,NULL,'dangichdung88@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-17 12:51:19','2026-11-17 12:51:24',NULL,NULL,NULL,NULL),(11,16,NULL,'dangichdung88@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,NULL,'SENT',0,'2026-11-17 14:59:41','2026-11-17 14:59:46',NULL,NULL,NULL,NULL),(161,7,55,'candydark05@gmail.com','REFUND_RECEIVED','BOX Cinema - Refund Request Received (#RFD-20261121-5170)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#2563eb;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Received</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear Candy Customer,</p><p>We have <strong>received</strong> your refund request <strong>#RFD-20261121-5170</strong> for order <strong>BOX-20261116-8735</strong>.</p><div style=\'background:#fef3c7;border:1px solid #f59e0b;padding:12px;border-radius:8px;margin:12px 0;color:#92400e;\'><strong>Important Notice:</strong> Your request is currently <strong>pending review and verification</strong>. It has <strong>NOT yet been approved or refunded</strong>.</div><p><strong>Requested Items:</strong></p><ul><li>Bắp Rang Bơ Truyền Thống (Size Lớn (L)) &mdash; Solo Combo (Qty: 1)</li></ul><p><strong>Registered Payout Account:</strong> MB Bank (MBBank) (970422) - ******4567</p><p>You can track updates at our Contact &amp; Refund Support page using code <strong>RFD-20261121-5170</strong> and your purchase email.</p></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_RECEIVED:55','SENT',0,'2026-11-21 21:31:48','2026-11-21 21:31:54',NULL,NULL,NULL,NULL),(162,7,55,'candydark05@gmail.com','REFUND_MORE_INFO','BOX Cinema - Additional Information Needed (#RFD-20261121-5170)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#d97706;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Additional Information Requested</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear Candy Customer,</p><p>Our cinema team needs additional details to verify refund request <strong>#RFD-20261121-5170</strong>:</p><blockquote style=\'background:#f8fafc;border-left:4px solid #d97706;padding:12px;margin:12px 0;\'>Please confirm whether the popcorn box seal was damaged at pickup.</blockquote><p>Please visit BOX Cinema\'s <strong>/contact</strong> page under <em>Track Request Status &amp; Communication</em>, enter request code <strong>RFD-20261121-5170</strong> and your purchase email to reply.</p></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_MORE_INFO:55:62','SENT',0,'2026-11-21 21:36:31','2026-11-21 21:36:40',NULL,NULL,NULL,NULL),(163,7,55,'candydark05@gmail.com','REFUND_APPROVED','BOX Cinema - Refund Request Approved (#RFD-20261121-5170)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#059669;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Approved</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear Candy Customer,</p><p>Your refund request <strong>#RFD-20261121-5170</strong> has been <strong>APPROVED</strong>.</p><ul><li><strong>Approved Cash Refund:</strong> 53,868 VND</li><li><strong>Voucher Value Recovery:</strong> 0 VND</li></ul><div style=\'background:#eff6ff;border:1px solid #3b82f6;padding:12px;border-radius:8px;margin:12px 0;color:#1e40af;\'><strong>Transfer Status:</strong> Our automated PayOS Payout transfer is now being initiated to MB Bank (MBBank) (******4567). <strong>Funds have NOT yet arrived in your bank account</strong> — you will receive a separate confirmation email once the bank transfer succeeds.</div></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_APPROVED:55','SENT',0,'2026-11-21 21:41:35','2026-11-21 21:41:41',NULL,NULL,NULL,NULL),(164,7,55,'candydark05@gmail.com','REFUND_PAYOUT_SUCCEEDED','BOX Cinema - Bank Transfer Completed (#RFD-20261121-5170)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#10b981;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Payout Succeeded</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear Candy Customer,</p><p>Your refund bank transfer for request <strong>#RFD-20261121-5170</strong> has <strong>SUCCEEDED</strong>.</p><ul><li><strong>Transferred Amount:</strong> 53,868 VND</li><li><strong>Destination Bank:</strong> MB Bank (MBBank) (BIN 970422)</li><li><strong>Recipient Account:</strong> ******4567</li><li><strong>Reference ID:</strong> RFD-55-A1</li><li><strong>PayOS Payout ID:</strong> MOCK-PO-RFD-55-A1</li><li><strong>Completed At:</strong> 21/11/2026 21:41</li></ul></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_PAYOUT_SUCCEEDED:55','SENT',0,'2026-11-21 21:41:35','2026-11-21 21:41:45',NULL,NULL,NULL,NULL),(201,67,NULL,'doanhnguyenvan273@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,'BOOKING_CONFIRMATION:67','SENT',0,'2026-11-28 19:09:02','2026-11-28 19:09:09',NULL,NULL,NULL,NULL),(202,67,68,'doanhnguyenvan273@gmail.com','REFUND_RECEIVED','BOX Cinema - Refund Request Received (#RFD-20261128-3896)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#2563eb;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Received</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>We have <strong>received</strong> your refund request <strong>#RFD-20261128-3896</strong> for order <strong>BOX-20261128-8650</strong>.</p><div style=\'background:#fef3c7;border:1px solid #f59e0b;padding:12px;border-radius:8px;margin:12px 0;color:#92400e;\'><strong>Important Notice:</strong> Your request is currently <strong>pending review and verification</strong>. It has <strong>NOT yet been approved or refunded</strong>.</div><p><strong>Requested Items:</strong></p><ul><li>Ticket E9 (TCK-20261128-8650-E9) (Qty: 1)</li><li>Ticket E10 (TCK-20261128-8650-E10) (Qty: 1)</li></ul><p><strong>Registered Payout Account:</strong> MB Bank (MBBank) (970422) - ******3118</p><p>You can track updates at our Contact &amp; Refund Support page using code <strong>RFD-20261128-3896</strong> and your purchase email.</p></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_RECEIVED:68','SENT',0,'2026-11-28 19:12:31','2026-11-28 19:12:40',NULL,NULL,NULL,NULL),(203,67,68,'doanhnguyenvan273@gmail.com','REFUND_APPROVED','BOX Cinema - Refund Request Approved (#RFD-20261128-3896)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#059669;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Approved</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>Your refund request <strong>#RFD-20261128-3896</strong> has been <strong>APPROVED</strong>.</p><ul><li><strong>Approved Cash Refund:</strong> 8,000 VND</li><li><strong>Voucher Value Recovery:</strong> 0 VND</li></ul><div style=\'background:#eff6ff;border:1px solid #3b82f6;padding:12px;border-radius:8px;margin:12px 0;color:#1e40af;\'><strong>Transfer Status:</strong> Your refund request has passed business verification and is now queued for final Admin PayOS Payout disbursement to MB Bank (MBBank) (******3118). <strong>Funds have NOT yet arrived in your bank account</strong> — you will receive a separate confirmation email once the bank transfer succeeds.</div></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_APPROVED:68','SENT',0,'2026-11-28 19:14:13','2026-11-28 19:14:19',NULL,NULL,NULL,NULL),(204,67,68,'doanhnguyenvan273@gmail.com','REFUND_PAYOUT_SUCCEEDED','BOX Cinema - Bank Transfer Completed (#RFD-20261128-3896)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#10b981;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Payout Succeeded</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>Your refund bank transfer for request <strong>#RFD-20261128-3896</strong> has <strong>SUCCEEDED</strong>.</p><ul><li><strong>Transferred Amount:</strong> 8,000 VND</li><li><strong>Destination Bank:</strong> MB Bank (MBBank) (BIN 970422)</li><li><strong>Recipient Account:</strong> ******3118</li><li><strong>Reference ID:</strong> RFD-68-A1</li><li><strong>PayOS Payout ID:</strong> batch_accdd80ef19a4e59ae3e3e8967d44218</li><li><strong>Completed At:</strong> 28/11/2026 19:33</li></ul></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_PAYOUT_SUCCEEDED:68','SENT',0,'2026-11-28 19:33:46','2026-11-28 19:33:51',NULL,NULL,NULL,NULL),(205,69,NULL,'doanhnguyenvan273@gmail.com','BOOKING_CONFIRMATION',NULL,NULL,'BOOKING_CONFIRMATION:69','SENT',0,'2026-12-01 15:36:25','2026-12-01 15:36:31',NULL,NULL,NULL,NULL),(206,69,69,'doanhnguyenvan273@gmail.com','REFUND_RECEIVED','BOX Cinema - Refund Request Received (#RFD-20261201-1554)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#2563eb;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Received</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>We have <strong>received</strong> your refund request <strong>#RFD-20261201-1554</strong> for order <strong>BOX-20261201-3926</strong>.</p><div style=\'background:#fef3c7;border:1px solid #f59e0b;padding:12px;border-radius:8px;margin:12px 0;color:#92400e;\'><strong>Important Notice:</strong> Your request is currently <strong>pending review and verification</strong>. It has <strong>NOT yet been approved or refunded</strong>.</div><p><strong>Requested Items:</strong></p><ul><li>Ticket F9 (TCK-20261201-3926-F9) (Qty: 1)</li><li>Ticket F10 (TCK-20261201-3926-F10) (Qty: 1)</li></ul><p><strong>Registered Payout Account:</strong> MB Bank (MBBank) (970422) - ******3118</p><p>You can track updates at our Contact &amp; Refund Support page using code <strong>RFD-20261201-1554</strong> and your purchase email.</p></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_RECEIVED:69','SENT',0,'2026-12-01 15:44:30','2026-12-01 15:44:35',NULL,NULL,NULL,NULL),(207,69,70,'doanhnguyenvan273@gmail.com','REFUND_RECEIVED','BOX Cinema - Refund Request Received (#RFD-20261201-7208)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#2563eb;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Received</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>We have <strong>received</strong> your refund request <strong>#RFD-20261201-7208</strong> for order <strong>BOX-20261201-3926</strong>.</p><div style=\'background:#fef3c7;border:1px solid #f59e0b;padding:12px;border-radius:8px;margin:12px 0;color:#92400e;\'><strong>Important Notice:</strong> Your request is currently <strong>pending review and verification</strong>. It has <strong>NOT yet been approved or refunded</strong>.</div><p><strong>Requested Items:</strong></p><ul><li>Ticket F9 (TCK-20261201-3926-F9) (Qty: 1)</li><li>Ticket F10 (TCK-20261201-3926-F10) (Qty: 1)</li></ul><p><strong>Registered Payout Account:</strong> MB Bank (MBBank) (970422) - ******3118</p><p>You can track updates at our Contact &amp; Refund Support page using code <strong>RFD-20261201-7208</strong> and your purchase email.</p></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_RECEIVED:70','SENT',0,'2026-12-01 15:55:04','2026-12-01 15:55:09',NULL,NULL,NULL,NULL),(208,69,70,'doanhnguyenvan273@gmail.com','REFUND_APPROVED','BOX Cinema - Refund Request Approved (#RFD-20261201-7208)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#059669;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Request Approved</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>Your refund request <strong>#RFD-20261201-7208</strong> has been <strong>APPROVED</strong>.</p><ul><li><strong>Approved Cash Refund:</strong> 39,000 VND</li><li><strong>Voucher Value Recovery:</strong> 0 VND</li></ul><div style=\'background:#eff6ff;border:1px solid #3b82f6;padding:12px;border-radius:8px;margin:12px 0;color:#1e40af;\'><strong>Transfer Status:</strong> Your refund request has passed business verification and is now queued for final Admin PayOS Payout disbursement to MB Bank (MBBank) (******3118). <strong>Funds have NOT yet arrived in your bank account</strong> — you will receive a separate confirmation email once the bank transfer succeeds.</div></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_APPROVED:70','SENT',0,'2026-12-01 23:17:06','2026-12-01 23:17:12',NULL,NULL,NULL,'2026-12-01 23:17:12'),(209,69,70,'doanhnguyenvan273@gmail.com','REFUND_PAYOUT_SUCCEEDED','BOX Cinema - Bank Transfer Completed (#RFD-20261201-7208)','<!DOCTYPE html><html><head><meta charset=\'utf-8\'/></head><body style=\'font-family:Arial,sans-serif;background:#f8fafc;padding:20px;margin:0;\'><div style=\'max-width:600px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;\'><div style=\'background:#10b981;color:#ffffff;padding:18px 24px;\'><h2 style=\'margin:0;font-size:20px;\'>BOX CINEMA &bull; Refund Payout Succeeded</h2></div><div style=\'padding:24px;color:#0f172a;line-height:1.55;font-size:14px;\'><p>Dear 8 Đặng &Iacute;ch Dũng,</p><p>Your refund bank transfer for request <strong>#RFD-20261201-7208</strong> has <strong>SUCCEEDED</strong>.</p><ul><li><strong>Transferred Amount:</strong> 39,000 VND</li><li><strong>Destination Bank:</strong> MB Bank (MBBank) (BIN 970422)</li><li><strong>Recipient Account:</strong> ******3118</li><li><strong>Reference ID:</strong> RFD-70-A7</li><li><strong>PayOS Payout ID:</strong> batch_07f3d34009a442d289652859e5f26ebd</li><li><strong>Completed At:</strong> 02/12/2026 00:30</li></ul></div><div style=\'background:#f1f5f9;padding:12px 24px;color:#64748b;font-size:12px;\'>BOX Cinema Customer Care &bull; 1900 6868 &bull; support@boxcinema.vn</div></div></body></html>','REFUND_PAYOUT_SUCCEEDED:70','SENT',0,'2026-12-02 00:30:54','2026-12-02 00:30:59',NULL,NULL,NULL,'2026-12-02 00:30:59');
/*!40000 ALTER TABLE `email_outbox` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `fnb_compensation_cases`
--

DROP TABLE IF EXISTS `fnb_compensation_cases`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fnb_compensation_cases` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `fnb_compensation_cases`
--

LOCK TABLES `fnb_compensation_cases` WRITE;
/*!40000 ALTER TABLE `fnb_compensation_cases` DISABLE KEYS */;
/*!40000 ALTER TABLE `fnb_compensation_cases` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `fnb_policy_configs`
--

DROP TABLE IF EXISTS `fnb_policy_configs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fnb_policy_configs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_key` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `config_value` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `updated_by_admin_id` bigint DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `config_key` (`config_key`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `fnb_policy_configs`
--

LOCK TABLES `fnb_policy_configs` WRITE;
/*!40000 ALTER TABLE `fnb_policy_configs` DISABLE KEYS */;
INSERT INTO `fnb_policy_configs` VALUES (1,'FNB_COMPLAINT_WINDOW_HOURS','24','Default post-fulfillment complaint window (hours) for delivered wrong/missing/faulty F&B items. Paid-but-unavailable items are always eligible immediately without ticket show-end delay.',NULL,'2026-12-01 20:19:47');
/*!40000 ALTER TABLE `fnb_policy_configs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_category`
--

DROP TABLE IF EXISTS `food_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_category`
--

LOCK TABLES `food_category` WRITE;
/*!40000 ALTER TABLE `food_category` DISABLE KEYS */;
INSERT INTO `food_category` VALUES (1,'Bắp rang','Bắp rang bơ truyền thống, phô mai và sốt caramel hảo hạng','ACTIVE','2026-11-16 19:30:21','2026-11-16 19:30:21'),(2,'Nước uống','Nước ngọt có ga giải khát và nước suối tinh khiết','ACTIVE','2026-11-16 19:30:21','2026-11-16 19:30:21'),(3,'Đồ ăn','Xúc xích nướng, khoai tây chiên giòn rụm và snack','ACTIVE','2026-11-16 19:30:21','2026-11-16 19:30:21'),(4,'Combo','Các gói combo bắp nước siêu tiết kiệm dành cho cá nhân và nhóm','ACTIVE','2026-11-16 19:30:21','2026-11-16 19:30:21');
/*!40000 ALTER TABLE `food_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_combo`
--

DROP TABLE IF EXISTS `food_combo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_combo` (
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
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_combo`
--

LOCK TABLES `food_combo` WRITE;
/*!40000 ALTER TABLE `food_combo` DISABLE KEYS */;
INSERT INTO `food_combo` VALUES (1,'Solo Combo','1 Bắp rang bơ thơm lớn + 1 Nước ngọt có ga 32oz',8900.00,'https://images.unsplash.com/photo-1505686994434-e3cc5abf1330?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(2,'Couple Movie Night Combo','1 Bắp lớn (tự chọn vị) + 2 Nước ngọt 32oz + 1 Khoai tây lắc',13900.00,'https://images.unsplash.com/photo-1518133835878-5a93cc3f89e5?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:40'),(3,'VIP Blockbuster Party Combo','2 Bắp khổng lồ + 4 Nước ngọt lớn + 2 Xúc xích nướng phô mai',24900.00,'https://images.unsplash.com/photo-1555396273-367ea4eb4db5?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:40');
/*!40000 ALTER TABLE `food_combo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_combo_item`
--

DROP TABLE IF EXISTS `food_combo_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_combo_item` (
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
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_combo_item`
--

LOCK TABLES `food_combo_item` WRITE;
/*!40000 ALTER TABLE `food_combo_item` DISABLE KEYS */;
INSERT INTO `food_combo_item` VALUES (1,1,1,2,1),(2,1,4,8,1),(3,2,2,4,1),(4,2,4,8,2),(5,2,8,NULL,1),(6,3,1,2,2),(7,3,4,8,4),(8,3,7,NULL,2);
/*!40000 ALTER TABLE `food_combo_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_fulfillment`
--

DROP TABLE IF EXISTS `food_fulfillment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_fulfillment` (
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
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_fulfillment`
--

LOCK TABLES `food_fulfillment` WRITE;
/*!40000 ALTER TABLE `food_fulfillment` DISABLE KEYS */;
INSERT INTO `food_fulfillment` VALUES (1,2,1,'PICKED_UP','COUNTER_PICKUP','BOX Cinema Royal City - Concession Counter',3,'2026-11-16 19:55:39','2026-11-16 20:02:19','2026-11-16 20:02:19','2026-11-16 20:02:19','2026-11-21 20:43:09','Handed to customer'),(2,5,1,'READY','COUNTER_PICKUP','BOX Cinema Royal City - Concession Counter',1,'2026-11-16 20:16:38','2026-11-16 20:18:42','2026-11-16 20:18:42',NULL,'2026-11-21 20:43:09','Mời khách ra quầy nhận'),(3,7,1,'QUEUED','COUNTER_PICKUP','BOX Cinema Royal City - Concession Counter',NULL,'2026-11-16 20:39:36',NULL,NULL,NULL,'2026-11-21 20:43:09',NULL),(4,9,3,'READY','COUNTER_PICKUP','BOX Cinema Da Nang Riverside - Concession Counter',187,'2026-11-17 10:50:02','2026-11-17 14:35:37','2026-11-17 14:35:38',NULL,'2026-11-21 20:43:09',NULL),(5,16,3,'QUEUED','COUNTER_PICKUP','BOX Cinema Da Nang Riverside - Concession Counter',NULL,'2026-11-17 14:59:41',NULL,NULL,NULL,'2026-11-21 20:43:09',NULL);
/*!40000 ALTER TABLE `food_fulfillment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_fulfillment_history`
--

DROP TABLE IF EXISTS `food_fulfillment_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_fulfillment_history` (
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
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_fulfillment_history`
--

LOCK TABLES `food_fulfillment_history` WRITE;
/*!40000 ALTER TABLE `food_fulfillment_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `food_fulfillment_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_inventory`
--

DROP TABLE IF EXISTS `food_inventory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_inventory` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `food_item_id` bigint NOT NULL,
  `on_hand_quantity` int NOT NULL DEFAULT '100',
  `reserved_quantity` int NOT NULL DEFAULT '0',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `food_item_id` (`food_item_id`),
  CONSTRAINT `fk_inventory_food_item` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_inventory`
--

LOCK TABLES `food_inventory` WRITE;
/*!40000 ALTER TABLE `food_inventory` DISABLE KEYS */;
INSERT INTO `food_inventory` VALUES (1,1,195,0,'2026-11-17 10:50:02'),(2,2,199,0,'2026-11-17 14:59:41'),(3,3,200,0,'2026-11-16 19:30:21'),(4,4,193,0,'2026-11-17 14:59:41'),(5,5,200,0,'2026-11-16 19:30:21'),(6,6,200,0,'2026-11-16 19:30:21'),(7,7,200,0,'2026-11-28 18:35:48'),(8,8,199,0,'2026-11-17 14:59:41');
/*!40000 ALTER TABLE `food_inventory` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_item`
--

DROP TABLE IF EXISTS `food_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_item` (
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
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_item`
--

LOCK TABLES `food_item` WRITE;
/*!40000 ALTER TABLE `food_item` DISABLE KEYS */;
INSERT INTO `food_item` VALUES (1,1,'Bắp Rang Bơ Truyền Thống','Hạt bắp nổ thơm lừng ngào ngạt vị bơ béo ngậy',5500.00,'https://images.unsplash.com/photo-1578849278619-e73505e9610f?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(2,1,'Bắp Phô Mai Thượng Hạng','Bắp ngô vàng giòn phủ lớp bột phô mai mặn ngọt đậm đà',6500.00,'https://images.unsplash.com/photo-1585647347483-22b66260dfff?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(3,1,'Bắp Sốt Caramel Giòn Cay','Vị ngọt thanh đượm sốt caramel giòn tan từng miếng',6500.00,'https://images.unsplash.com/photo-1572177812156-58036aae439c?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(4,2,'Coca-Cola Tươi','Nước ngọt Coca-Cola mát lạnh sảng khoái',3500.00,'https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(5,2,'Sprite Chanh Mát','Nước giải khát vị chanh sảng khoái bất tận',3500.00,'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(6,2,'Nước Suối Dasani','Nước khoáng tinh khiết đóng chai 500ml',2000.00,'https://images.unsplash.com/photo-1560023907-5f339617ea30?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(7,3,'Xúc Xích Nướng Phô Mai','Xúc xích Đức xông khói nướng nóng kèm sốt mù tạt mật ong',4500.00,'https://images.unsplash.com/photo-1619740455993-9e612b1af08a?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39'),(8,3,'Khoai Tây Lắc Phô Mai','Khoai tây chiên giòn rụm lắc phô mai thơm phức',4500.00,'https://images.unsplash.com/photo-1541592106381-b31e9677c0e5?w=600&auto=format&fit=crop&q=80','ACTIVE',1,'2026-11-16 19:30:21','2026-11-16 22:02:39');
/*!40000 ALTER TABLE `food_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `food_variant`
--

DROP TABLE IF EXISTS `food_variant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `food_variant` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `food_item_id` bigint NOT NULL,
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `price` decimal(12,2) NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`id`),
  KEY `fk_food_variant_item` (`food_item_id`),
  CONSTRAINT `fk_food_variant_item` FOREIGN KEY (`food_item_id`) REFERENCES `food_item` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `food_variant`
--

LOCK TABLES `food_variant` WRITE;
/*!40000 ALTER TABLE `food_variant` DISABLE KEYS */;
INSERT INTO `food_variant` VALUES (1,1,'Size Tiêu Chuẩn (M)',5500.00,'ACTIVE'),(2,1,'Size Lớn (L)',6900.00,'ACTIVE'),(3,2,'Size Tiêu Chuẩn (M)',6500.00,'ACTIVE'),(4,2,'Size Lớn (L)',7900.00,'ACTIVE'),(5,3,'Size Tiêu Chuẩn (M)',6500.00,'ACTIVE'),(6,3,'Size Lớn (L)',7900.00,'ACTIVE'),(7,4,'Size Vừa (22oz)',3500.00,'ACTIVE'),(8,4,'Size Lớn (32oz)',4500.00,'ACTIVE'),(9,5,'Size Vừa (22oz)',3500.00,'ACTIVE'),(10,5,'Size Lớn (32oz)',4500.00,'ACTIVE');
/*!40000 ALTER TABLE `food_variant` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `genres`
--

DROP TABLE IF EXISTS `genres`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `genres` (
  `genre_id` bigint NOT NULL AUTO_INCREMENT,
  `genre_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`genre_id`),
  UNIQUE KEY `genre_name` (`genre_name`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `genres`
--

LOCK TABLES `genres` WRITE;
/*!40000 ALTER TABLE `genres` DISABLE KEYS */;
INSERT INTO `genres` VALUES (1,'Action','High-octane thrillers, intense pursuits, and visual spectacles.'),(2,'Sci-Fi','Futuristic worlds, deep space exploration, and advanced technology.'),(3,'Horror','Psychological suspense, thrilling mysteries, and edge-of-seat chills.'),(4,'Animation','Vibrant animated stories perfect for family entertainment.'),(5,'Comedy','Lighthearted humor, hilarious banter, and joyful escapism.'),(6,'Romance','Heartfelt love stories, emotional journeys, and touching bonds.'),(7,'Drama','Compelling human stories, moral conflicts, and emotional depth.');
/*!40000 ALTER TABLE `genres` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `incident_affected_bookings`
--

DROP TABLE IF EXISTS `incident_affected_bookings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `incident_affected_bookings` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `incident_affected_bookings`
--

LOCK TABLES `incident_affected_bookings` WRITE;
/*!40000 ALTER TABLE `incident_affected_bookings` DISABLE KEYS */;
/*!40000 ALTER TABLE `incident_affected_bookings` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `incident_affected_showtimes`
--

DROP TABLE IF EXISTS `incident_affected_showtimes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `incident_affected_showtimes` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `incident_affected_showtimes`
--

LOCK TABLES `incident_affected_showtimes` WRITE;
/*!40000 ALTER TABLE `incident_affected_showtimes` DISABLE KEYS */;
/*!40000 ALTER TABLE `incident_affected_showtimes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `incident_reports`
--

DROP TABLE IF EXISTS `incident_reports`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `incident_reports` (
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
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `incident_reports`
--

LOCK TABLES `incident_reports` WRITE;
/*!40000 ALTER TABLE `incident_reports` DISABLE KEYS */;
INSERT INTO `incident_reports` VALUES (16,'INC-20261121-3923',1,33,1,7,NULL,NULL,'PRODUCT_INCIDENT','DEFECTIVE_FOOD','HIGH','Popcorn batch stale on Counter 1','Staff checked Counter 1 batch for BOX-20261116-8735; Solo Combo popcorn was cold and seal damaged.',NULL,NULL,'2026-11-21 21:37:02',NULL,582,'VERIFIED',583,'VERIFIED','Confirmed defective popcorn batch on Counter 1. Approved for refund review.','2026-11-21 21:37:46',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'CONFIRMED',NULL,'2026-11-21 21:37:02','2026-11-21 21:37:46',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0.00),(17,'INC-20261121-4765',1,33,1,7,NULL,NULL,'STAFF_ERROR','WRONG_FOOD_DELIVERED','MEDIUM','Handed Sprite instead of Coca-Cola at Counter 1','Staff accidentally handed Sprite instead of Coca-Cola; exchanged immediately at counter.',NULL,NULL,'2026-11-21 21:37:49','2026-12-01 23:11:00',582,'VERIFIED',583,'REJECTED','Camera verification incomplete; customer exchange confirmation photo not attached.','2026-11-21 21:40:39','2026-11-21 21:41:06',582,'POS Counter 1 log and supervisor witness confirm immediate Coca-Cola exchange occurred; customer declined receipt photo.',584,'OVERRIDDEN_VERIFIED','Overturned after verifying POS Counter 1 exchange log and shift supervisor witness statement.','2026-11-21 21:42:04','CONFIRMED',187,'2026-11-21 21:37:49','2026-12-01 23:11:12',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0.00);
/*!40000 ALTER TABLE `incident_reports` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `incident_verifications`
--

DROP TABLE IF EXISTS `incident_verifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `incident_verifications` (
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
) ENGINE=InnoDB AUTO_INCREMENT=73 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `incident_verifications`
--

LOCK TABLES `incident_verifications` WRITE;
/*!40000 ALTER TABLE `incident_verifications` DISABLE KEYS */;
INSERT INTO `incident_verifications` VALUES (53,16,582,'STAFF','SUBMITTED',NULL,'Staff checked Counter 1 batch for BOX-20261116-8735; Solo Combo popcorn was cold and seal damaged.',NULL,'2026-11-21 21:37:02'),(54,16,583,'MANAGER','MANAGER_VERIFIED','VERIFIED','Confirmed defective popcorn batch on Counter 1. Approved for refund review.',NULL,'2026-11-21 21:37:46'),(55,17,582,'STAFF','SUBMITTED',NULL,'Staff accidentally handed Sprite instead of Coca-Cola; exchanged immediately at counter.',NULL,'2026-11-21 21:37:49'),(56,17,583,'MANAGER','MANAGER_REJECTED','REJECTED','Camera verification incomplete; customer exchange confirmation photo not attached.',NULL,'2026-11-21 21:40:39'),(57,17,582,'STAFF','APPEAL_SUBMITTED',NULL,'POS Counter 1 log and supervisor witness confirm immediate Coca-Cola exchange occurred; customer declined receipt photo.',NULL,'2026-11-21 21:41:06'),(58,17,584,'ADMIN','ADMIN_RESOLVED','OVERRIDDEN_VERIFIED','Overturned after verifying POS Counter 1 exchange log and shift supervisor witness statement.',NULL,'2026-11-21 21:42:04'),(71,17,187,'ADMIN','CUSTOMER_NOTIFIED_UPDATED',NULL,'Updated customer_notified_at to null',NULL,'2026-12-01 23:11:08'),(72,17,187,'ADMIN','CUSTOMER_NOTIFIED_UPDATED',NULL,'Updated customer_notified_at to 2026-12-01T23:11',NULL,'2026-12-01 23:11:12');
/*!40000 ALTER TABLE `incident_verifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inquiries`
--

DROP TABLE IF EXISTS `inquiries`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inquiries` (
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
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inquiries`
--

LOCK TABLES `inquiries` WRITE;
/*!40000 ALTER TABLE `inquiries` DISABLE KEYS */;
INSERT INTO `inquiries` VALUES (1,4,'─Éß║Àng ├ìch D┼®ng','customer@gmail.com','0901000004','Phß║ún hß╗ôi rß║íp','The IMAX laser audio and screen clarity at Royal City is truly outstanding!','RESPONDED',NULL,NULL,'2026-11-16 14:05:05','2026-11-16 14:39:49',NULL,NULL);
/*!40000 ALTER TABLE `inquiries` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `manager_cinema_assignments`
--

DROP TABLE IF EXISTS `manager_cinema_assignments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `manager_cinema_assignments` (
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
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `manager_cinema_assignments`
--

LOCK TABLES `manager_cinema_assignments` WRITE;
/*!40000 ALTER TABLE `manager_cinema_assignments` DISABLE KEYS */;
INSERT INTO `manager_cinema_assignments` VALUES (1,2,1,'ACTIVE','2:1','2026-11-16 23:29:19',NULL,NULL,NULL,'Backfilled active Cinema assignment from legacy users.cinema_id',NULL,'2026-12-01 19:46:41','2026-12-01 19:46:41'),(2,7,1,'ACTIVE','7:1','2026-11-21 20:43:09',NULL,NULL,NULL,'Backfilled active Cinema assignment from legacy users.cinema_id',NULL,'2026-12-01 19:46:41','2026-12-01 19:46:41'),(3,583,1,'ACTIVE','583:1','2026-11-21 21:32:25',NULL,NULL,NULL,'Backfilled active Cinema assignment from legacy users.cinema_id',NULL,'2026-12-01 19:46:41','2026-12-01 19:46:41');
/*!40000 ALTER TABLE `manager_cinema_assignments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `manager_handovers`
--

DROP TABLE IF EXISTS `manager_handovers`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `manager_handovers` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `manager_handovers`
--

LOCK TABLES `manager_handovers` WRITE;
/*!40000 ALTER TABLE `manager_handovers` DISABLE KEYS */;
/*!40000 ALTER TABLE `manager_handovers` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `movie_genres`
--

DROP TABLE IF EXISTS `movie_genres`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movie_genres` (
  `movie_id` bigint NOT NULL,
  `genre_id` bigint NOT NULL,
  PRIMARY KEY (`movie_id`,`genre_id`),
  KEY `idx_movie_genres_genre` (`genre_id`,`movie_id`),
  CONSTRAINT `fk_movie_genres_genre` FOREIGN KEY (`genre_id`) REFERENCES `genres` (`genre_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_movie_genres_movie` FOREIGN KEY (`movie_id`) REFERENCES `movies` (`movie_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `movie_genres`
--

LOCK TABLES `movie_genres` WRITE;
/*!40000 ALTER TABLE `movie_genres` DISABLE KEYS */;
INSERT INTO `movie_genres` VALUES (1,1),(1,2),(1,3),(2,1),(2,2),(2,7),(3,1),(3,2),(3,5),(4,1),(4,4),(4,5),(5,4),(5,5),(5,6),(5,7),(6,1),(6,2),(7,2),(7,7),(8,1),(8,2),(9,6),(9,7),(10,1),(10,4),(11,1);
/*!40000 ALTER TABLE `movie_genres` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `movie_reviews`
--

DROP TABLE IF EXISTS `movie_reviews`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movie_reviews` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `movie_reviews`
--

LOCK TABLES `movie_reviews` WRITE;
/*!40000 ALTER TABLE `movie_reviews` DISABLE KEYS */;
/*!40000 ALTER TABLE `movie_reviews` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `movies`
--

DROP TABLE IF EXISTS `movies`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movies` (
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
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `movies`
--

LOCK TABLES `movies` WRITE;
/*!40000 ALTER TABLE `movies` DISABLE KEYS */;
INSERT INTO `movies` VALUES (1,'Alien: Romulus','While scavenging the deep ends of a derelict space station, a group of young space colonizers come face to face with the most terrifying life form in the universe.',119,'T18','English with Subtitles','2026-11-06','2026-12-31','NOW_SHOWING','/assets/img/posters/alien-romulus.jpg','/assets/img/banners/alien-romulus.jpg','https://www.youtube.com/watch?v=x0XDEhP4MQs','2026-11-16 14:05:05','2026-11-16 22:57:08'),(2,'Dune: Part Two','Paul Atreides unites with Chani and the Fremen while seeking revenge against the conspirators who destroyed his family in an epic galactic war.',166,'T16','English with Subtitles','2026-11-06','2026-12-31','NOW_SHOWING','/assets/img/posters/dune-part-two.jpg','/assets/img/banners/dune-part-two.jpg','https://www.youtube.com/watch?v=Way9Dexny3w','2026-11-16 14:05:05','2026-11-16 22:57:08'),(3,'Deadpool & Wolverine','Deadpool unites with Wolverine on a high-stakes, multiversal mission that reshapes the future of the cinematic universe with witty banter and brutal action.',128,'T18','English with Subtitles','2026-11-06','2026-12-31','NOW_SHOWING','/assets/img/posters/deadpool-and-wolverine.jpg','/assets/img/banners/deadpool-and-wolverine.jpg','https://www.youtube.com/watch?v=73_1biulkYk','2026-11-16 14:05:05','2026-11-16 22:57:08'),(4,'Despicable Me 4','Gru welcomes a new family member, Gru Jr., who is intent on tormenting his dad, just as a new nemesis escapes prison seeking revenge.',94,'P','English with Subtitles','2026-11-06','2026-12-31','NOW_SHOWING','/assets/img/posters/despicable-me-4.jpg','/assets/img/banners/despicable-me-4.jpg','https://www.youtube.com/watch?v=qQlr9-rF32A','2026-11-16 14:05:05','2026-11-16 22:57:08'),(5,'Inside Out 2','Riley enters adolescence, and her Headquarters undergoes a sudden demolition to make room for brand new emotions, including Anxiety, Envy, and Embarrassment.',131,'T18','English with Subtitles','2026-11-06','2026-12-31','NOW_SHOWING','/assets/img/posters/inside-out-2.jpg','/assets/img/banners/inside-out-2.jpg','https://www.youtube.com/watch?v=EG8e3Jj1bWk','2026-11-16 14:05:05','2026-11-16 22:57:08'),(6,'Avatar: The Way of Water','Jake Sully and Neytiri have formed a family and are doing everything to stay together. However, they must leave their home and explore the regions of Pandora.',192,'T13','English with Subtitles','2026-12-20','2027-02-28','COMING_SOON','/assets/img/posters/avatar-the-way-of-water.jpg','/assets/img/banners/avatar-the-way-of-water.jpg','https://www.youtube.com/watch?v=d9MyW72ELq0','2026-11-16 14:05:05','2026-11-16 22:57:08'),(7,'Oppenheimer','The story of American scientist J. Robert Oppenheimer and his role in the development of the atomic bomb.',180,'T18','English','2024-07-21','2026-12-31','NOW_SHOWING','/assets/img/posters/oppenheimer.jpg','/assets/img/banners/oppenheimer.jpg','https://www.youtube.com/watch?v=uYPbbksJxIg','2026-11-16 21:57:08','2026-11-16 22:57:08'),(8,'Godzilla x Kong: The New Empire','Following their explosive showdown, Godzilla and Kong must reunite against a colossal undiscovered threat hidden within our world.',115,'T13','English','2024-03-29','2026-12-31','NOW_SHOWING','/assets/img/posters/godzilla-x-kong.jpg','/assets/img/banners/godzilla-x-kong.jpg','https://www.youtube.com/watch?v=lV1OOlGwExg','2026-11-16 21:57:08','2026-11-16 22:57:08'),(9,'Past Lives','Nora and Hae Sung, two deeply connected childhood friends, are wrest apart after Nora\'s family emigrates from South Korea.',106,'T16','Korean / English','2024-01-15','2026-12-31','NOW_SHOWING','/assets/img/posters/past-lives.jpg','/assets/img/banners/past-lives.jpg','https://www.youtube.com/watch?v=kA244xewjcI','2026-11-16 21:57:08','2026-11-16 22:57:08'),(10,'Spider-Man: Across the Spider-Verse','Miles Morales catapults across the Multiverse, where he encounters a team of Spider-People charged with protecting its very existence.',140,'P','English','2024-06-02','2026-12-31','NOW_SHOWING','/assets/img/posters/spiderman-spider-verse.jpg','/assets/img/banners/spiderman-spider-verse.jpg','https://www.youtube.com/watch?v=cqGjhVJWtEg','2026-11-16 21:57:08','2026-11-16 22:57:08'),(11,'Avenger','1234',120,'T16','English','2026-11-17','2026-11-30','COMING_SOON','https://www.vintagemovieposters.co.uk/wp-content/uploads/2023/03/IMG_1887-scaled.jpeg','https://www.vintagemovieposters.co.uk/wp-content/uploads/2023/03/IMG_1887-scaled.jpeg','','2026-11-17 13:56:34','2026-11-17 13:56:34');
/*!40000 ALTER TABLE `movies` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `operational_anomaly_alerts`
--

DROP TABLE IF EXISTS `operational_anomaly_alerts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operational_anomaly_alerts` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `operational_anomaly_alerts`
--

LOCK TABLES `operational_anomaly_alerts` WRITE;
/*!40000 ALTER TABLE `operational_anomaly_alerts` DISABLE KEYS */;
/*!40000 ALTER TABLE `operational_anomaly_alerts` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_voucher_allocations`
--

DROP TABLE IF EXISTS `order_voucher_allocations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_voucher_allocations` (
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
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_voucher_allocations`
--

LOCK TABLES `order_voucher_allocations` WRITE;
/*!40000 ALTER TABLE `order_voucher_allocations` DISABLE KEYS */;
INSERT INTO `order_voucher_allocations` VALUES (1,1,17,'SEAT','SEAT:26',NULL,26,NULL,NULL,12000,12000,0,12000,'2026-11-26 16:13:31'),(2,1,17,'SEAT','SEAT:27',NULL,27,NULL,NULL,12000,12000,0,12000,'2026-11-26 16:13:31');
/*!40000 ALTER TABLE `order_voucher_allocations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_voucher_redemptions`
--

DROP TABLE IF EXISTS `order_voucher_redemptions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_voucher_redemptions` (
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
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_voucher_redemptions`
--

LOCK TABLES `order_voucher_redemptions` WRITE;
/*!40000 ALTER TABLE `order_voucher_redemptions` DISABLE KEYS */;
INSERT INTO `order_voucher_redemptions` VALUES (1,17,2,'BOXDUO','FIXED',30000.00,NULL,24000,24000,'CANCELLED','2026-11-18 15:24:49',NULL,'2026-11-26 16:13:30','2026-11-28 18:35:47');
/*!40000 ALTER TABLE `order_voucher_redemptions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `password_reset`
--

DROP TABLE IF EXISTS `password_reset`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `password_reset` (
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
  CONSTRAINT `chk_password_reset_purpose` CHECK ((`purpose` in (_cp850'PASSWORD_RESET',_cp850'EMAIL_VERIFICATION'))),
  CONSTRAINT `chk_password_reset_resend` CHECK ((`resend_count` >= 0)),
  CONSTRAINT `chk_password_reset_status` CHECK ((`status` in (_cp850'PENDING',_cp850'SENT',_cp850'VERIFIED',_cp850'COMPLETED',_cp850'EXPIRED',_cp850'LOCKED',_cp850'DELIVERY_FAILED',_cp850'REVOKED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `password_reset`
--

LOCK TABLES `password_reset` WRITE;
/*!40000 ALTER TABLE `password_reset` DISABLE KEYS */;
INSERT INTO `password_reset` VALUES (625,'EMAIL_VERIFICATION','35a0f713-6a70-4a98-8b40-a64939d4d6eb',NULL,'COMPLETED',0,0,1,'2026-11-28 18:52:18.594887','2026-11-28 18:52:23.464362','2026-11-28 18:57:18.594887',NULL,'2026-11-28 18:53:45.681110',NULL,NULL,'2026-11-28 18:53:45.681110','2026-11-28 18:52:18.621531','2026-11-28 18:53:45.682110');
/*!40000 ALTER TABLE `password_reset` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment_webhook_event`
--

DROP TABLE IF EXISTS `payment_webhook_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_webhook_event` (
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
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment_webhook_event`
--

LOCK TABLES `payment_webhook_event` WRITE;
/*!40000 ALTER TABLE `payment_webhook_event` DISABLE KEYS */;
INSERT INTO `payment_webhook_event` VALUES (1,1,833729100940,'SIM-TXN-1794833739258','d0912bb96fa7d8ccdc8b87ba1cbc6abf3f3d9f4b941b4f21e2432b550fc34d5b',1,'2026-11-16 19:55:39','2026-11-16 19:55:39','PROCESSED'),(2,4,834991589166,'SIM-TXN-1794834997815','4e043898416766bb3f458ead90d527e43b0ccca49d49390e53af9963d83af8a5',1,'2026-11-16 20:16:38','2026-11-16 20:16:38','PROCESSED'),(3,6,836362724676,'REAL-TEST-TXN-1','fdd0628e2542ff436d16585fb22163d310df12cb1cb13f1c16cd654bb51f9da4',1,'2026-11-16 20:39:36','2026-11-16 20:39:36','PROCESSED'),(4,7,836768671497,'FT26320544892088','1c824c4684632f6d138ac83033a875bf8f645d4ec84b46fb6096912073427085',1,'2026-11-16 20:48:18','2026-11-16 20:48:18','PROCESSED'),(5,8,887158718239,'FT26321590500366','c7892dad22be537b3102396c1619d05def73251c601cc5548cab31dea010e6a6',1,'2026-11-17 10:50:02','2026-11-17 10:50:02','PROCESSED'),(6,9,887853220561,'FT26321088023891','8538ffa3200ef96c978a547791230f8c9c9062d4966dfef328ea730ab38e9667',1,'2026-11-17 10:58:04','2026-11-17 10:58:04','PROCESSED'),(7,10,894344689389,'FT26321657080909','be0a690abee9ab87aad8fb9147461410e5c2332278d1fed74c1d3d77e29bd71e',1,'2026-11-17 12:46:40','2026-11-17 12:46:40','PROCESSED'),(8,11,894629618807,'FT26321800574126','42078d56fb11f5edf365d578df75b1ac20abcab0696654fa0a2193f0988c45a2',1,'2026-11-17 12:51:19','2026-11-17 12:51:19','PROCESSED'),(9,15,902259701895,'FT26321847292206','0717b0c09c1f3421ed7248f69eef321fcdcde0d9371f203bd2dc8d485ec21fad',1,'2026-11-17 14:59:41','2026-11-17 14:59:41','PROCESSED'),(10,19,867687287962,'FT26332079349720','f45b2c83eef1930a0f2831a714d9ded2b1ca404a62ba68da65ecc7c3f00c0576',1,'2026-11-28 19:09:02','2026-11-28 19:09:02','PROCESSED'),(11,21,113690187678,'FT26335718641210','cc42753932fe59b62e499a07c4535c8e029ec30c85a78d3d380eab57075a3992',1,'2026-12-01 15:36:25','2026-12-01 15:36:25','PROCESSED');
/*!40000 ALTER TABLE `payment_webhook_event` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payments`
--

DROP TABLE IF EXISTS `payments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payments` (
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
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payments`
--

LOCK TABLES `payments` WRITE;
/*!40000 ALTER TABLE `payments` DISABLE KEYS */;
INSERT INTO `payments` VALUES (1,2,833729100940,'payos_link_833729100940','BOX940','00020101021238540010A0000007270124000697042201121098765432100208QRIBFTTA52046011530370454063380005802VN62100806BOX9406304A73E','https://pay.payos.vn/web/payos_link_833729100940',NULL,NULL,NULL,'PAYOS','PAYOS_QR','SIM-TXN-1794833739258','IDEMP-833729100940-1794833729101',338000.00,'VND','PAID','2026-11-16 19:55:29','2026-11-16 19:55:39','2026-11-16 20:05:29'),(2,3,834886585607,'023b59fcfc584a8ea7942f950b3a29cb','BOX85607','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405100005802VN62240820CSZ6FS6EJP2 BOX8560763041DF6','https://pay.payos.vn/web/023b59fcfc584a8ea7942f950b3a29cb','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-834886585607-1794834886586',10000.00,'VND','EXPIRED','2026-11-16 20:14:47',NULL,'2026-11-16 20:24:47'),(3,4,834945593983,'66cf6e69908447d78a869b97d1b0367b','BOX93983','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405100005802VN62240820CSPO8C7Q1Z0 BOX9398363046EEE','https://pay.payos.vn/web/66cf6e69908447d78a869b97d1b0367b','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-834945593983-1794834945594',10000.00,'VND','EXPIRED','2026-11-16 20:15:46',NULL,'2026-11-16 20:25:46'),(4,5,834991589166,'4baf26cfbdce4367a04bbe9a293475e3','BOX89166','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA530370454063290005802VN62240820CSVIQRTLH87 BOX8916663047099','https://pay.payos.vn/web/4baf26cfbdce4367a04bbe9a293475e3','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','SIM-TXN-1794834997815','IDEMP-834991589166-1794834991589',329000.00,'VND','PAID','2026-11-16 20:16:32','2026-11-16 20:16:38','2026-11-16 20:26:32'),(5,6,836362270541,'c0ecd7f34ed845be9b1051397d2553ce','BOX70541','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA530370454062400005802VN62240820CS4CK9477X4 BOX7054163048289','https://pay.payos.vn/web/c0ecd7f34ed845be9b1051397d2553ce','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-836362270541-1794836362271',240000.00,'VND','EXPIRED','2026-11-16 20:39:22',NULL,'2026-11-16 20:49:22'),(6,7,836362724676,'00d1bf900bce4289bb59506601f30c8f','BOX24676','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA530370454063240005802VN62240820CS0SJCCTSA4 BOX246766304CD5A','https://pay.payos.vn/web/00d1bf900bce4289bb59506601f30c8f','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','REAL-TEST-TXN-1','IDEMP-836362724676-1794836362724',324000.00,'VND','PAID','2026-11-16 20:39:23','2026-11-16 20:39:36','2026-11-16 20:49:23'),(7,8,836768671497,'06589751f1e2456fa711fdbd21a3978b','BOX71497','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405240005802VN62240820CSBJM8HGKK7 BOX714976304CD31','https://pay.payos.vn/web/06589751f1e2456fa711fdbd21a3978b','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26320544892088','IDEMP-836768671497-1794836768671',24000.00,'VND','PAID','2026-11-16 20:46:09','2026-11-16 20:48:18','2026-11-16 20:56:09'),(8,9,887158718239,'a249fd69a4d64a5d8afd2c2924972499','BOX18239','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405329005802VN62240820CS0S57ALTX9 BOX1823963042FCF','https://pay.payos.vn/web/a249fd69a4d64a5d8afd2c2924972499','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26321590500366','IDEMP-887158718239-1794887158720',32900.00,'VND','PAID','2026-11-17 10:45:59','2026-11-17 10:50:02','2026-11-17 10:55:59'),(9,10,887853220561,'2e5d6a5e32c7410f80ba84355004c52c','BOX20561','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405240005802VN62240820CS0TPS0Y2G2 BOX205616304E349','https://pay.payos.vn/web/2e5d6a5e32c7410f80ba84355004c52c','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26321088023891','IDEMP-887853220561-1794887853220',24000.00,'VND','PAID','2026-11-17 10:57:33','2026-11-17 10:58:04','2026-11-17 11:07:33'),(10,11,894344689389,'080bedeced8142c58d83384fa5bc2510','BOX89389','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405120005802VN62240820CSU67CKOKR0 BOX893896304D8DA','https://pay.payos.vn/web/080bedeced8142c58d83384fa5bc2510','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26321657080909','IDEMP-894344689389-1794894344689',12000.00,'VND','PAID','2026-11-17 12:45:45','2026-11-17 12:46:40','2026-11-17 12:55:45'),(11,12,894629618807,'0c25029012d546448faa5c440a107ad9','BOX18807','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405120005802VN62240820CS40EKF98R1 BOX1880763049221','https://pay.payos.vn/web/0c25029012d546448faa5c440a107ad9','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26321800574126','IDEMP-894629618807-1794894629619',12000.00,'VND','PAID','2026-11-17 12:50:30','2026-11-17 12:51:19','2026-11-17 13:00:30'),(12,13,894912825153,'09cbf997e2c445ca8c92b591db974e3d','BOX25153','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405120005802VN62240820CS3UEHY5Q43 BOX2515363041C97','https://pay.payos.vn/web/09cbf997e2c445ca8c92b591db974e3d','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-894912825153-1794894912826',12000.00,'VND','EXPIRED','2026-11-17 12:55:13',NULL,'2026-11-17 13:05:13'),(13,14,895070080636,'b81e4f17cf8f4b1d9098e610bc49d0af','BOX80636','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405240005802VN62240820CSHQTMZNVW1 BOX8063663046672','https://pay.payos.vn/web/b81e4f17cf8f4b1d9098e610bc49d0af','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-895070080636-1794895070080',24000.00,'VND','EXPIRED','2026-11-17 12:57:50',NULL,'2026-11-17 13:07:50'),(14,15,898095876049,'b18dbaeec088446ca5992130f55d66e6','BOX76049','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405325005802VN62240820CS8VIOV7M38 BOX760496304ED91','https://pay.payos.vn/web/b18dbaeec088446ca5992130f55d66e6','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-898095876049-1794898095879',32500.00,'VND','EXPIRED','2026-11-17 13:48:16',NULL,'2026-11-17 13:58:16'),(15,16,902259701895,'b87a5d365c194e1698de297a1ba73ea2','BOX1895','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405459005802VN62230819CSEVLTCVCR5 BOX189563049755','https://pay.payos.vn/web/b87a5d365c194e1698de297a1ba73ea2','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26321847292206','IDEMP-902259701895-1794902259701',45900.00,'VND','PAID','2026-11-17 14:57:40','2026-11-17 14:59:41','2026-11-17 15:07:40'),(16,17,990289512120,'f180b9bd0f874717afabd72ebf508c19','BOX12120','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA5303704540420005802VN62240820CS8RQ40KCV0 BOX1212063042FBA','https://pay.payos.vn/web/f180b9bd0f874717afabd72ebf508c19','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-990289512120-1794990289513',2000.00,'VND','EXPIRED','2026-11-18 15:24:50',NULL,'2026-11-18 15:34:50'),(17,65,867049414525,'payos_link_867049414525','BOX14525','00020101021238540010A0000007270124000697042201121098765432100208QRIBFTTA520460115303704540480005802VN62120808BOX145256304DDF7','https://pay.payos.vn/web/payos_link_867049414525','970422','0000000000','BOX CINEMA MOCK','PAYOS','PAYOS_QR',NULL,'IDEMP-867049414525-95651118830000',8000.00,'VND','EXPIRED','2026-11-28 18:57:29',NULL,'2026-11-28 19:07:29'),(18,66,867205088875,'payos_link_867205088875','BOX88875','00020101021238540010A0000007270124000697042201121098765432100208QRIBFTTA5204601153037045405120005802VN62120808BOX88875630447CF','https://pay.payos.vn/web/payos_link_867205088875','970422','0000000000','BOX CINEMA MOCK','PAYOS','PAYOS_QR',NULL,'IDEMP-867205088875-95806791176300',12000.00,'VND','EXPIRED','2026-11-28 19:00:05',NULL,'2026-11-28 19:10:05'),(19,67,867687287962,'b7c9454334134a049d5a1d682748f164','BOX87962','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA5303704540480005802VN62240820CSYMYQ3S339 BOX879626304CDE1','https://pay.payos.vn/web/b7c9454334134a049d5a1d682748f164','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26332079349720','IDEMP-867687287962-96288990546300',8000.00,'VND','PAID','2026-11-28 19:08:07','2026-11-28 19:09:02','2026-11-28 19:18:07'),(20,68,113459252758,'97b397f196f34fdb840ba4decbaa2b3d','BOX52758','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA530370454062960005802VN62240820CSNCVRTLMJ6 BOX5275863041A92','https://pay.payos.vn/web/97b397f196f34fdb840ba4decbaa2b3d','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR',NULL,'IDEMP-113459252758-9566477413000',296000.00,'VND','EXPIRED','2026-12-01 15:24:19',NULL,'2026-12-01 15:34:19'),(21,69,113690187678,'e1481fda7d7441b5ab8027b2631de3a0','BOX87678','00020101021238540010A00000072701240006970422011009676290200208QRIBFTTA53037045405390005802VN62240820CS7Q8GDV3W2 BOX8767863043DE3','https://pay.payos.vn/web/e1481fda7d7441b5ab8027b2631de3a0','970422','0967629020','DANG ICH DUNG','PAYOS','PAYOS_QR','FT26335718641210','IDEMP-113690187678-9797410701000',39000.00,'VND','PAID','2026-12-01 15:28:10','2026-12-01 15:36:25','2026-12-01 15:38:10');
/*!40000 ALTER TABLE `payments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payos_payout_transactions`
--

DROP TABLE IF EXISTS `payos_payout_transactions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payos_payout_transactions` (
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
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payos_payout_transactions`
--

LOCK TABLES `payos_payout_transactions` WRITE;
/*!40000 ALTER TABLE `payos_payout_transactions` DISABLE KEYS */;
INSERT INTO `payos_payout_transactions` VALUES (36,55,'RFD-55-A1',NULL,'65f6ef09-de63-45a3-87a3-4e2e9459abd0','MOCK-PO-RFD-55-A1','mock_txn_a06dc6d2','FT-MOCK-1795272094943','MOCK',53868,'BOX REFUND 55','970422','******4567','CANDY CUSTOMER','refund','SUCCEEDED','COMPLETED','SUCCEEDED','00','success',NULL,NULL,1,55,583,'2026-11-21 21:41:35','2026-11-21 21:41:35','2026-11-21 21:41:35',NULL,'2026-11-21 21:41:35'),(45,68,'RFD-68-A1',NULL,'a549dc8c-ab5e-4206-97c2-506e8780405a','batch_accdd80ef19a4e59ae3e3e8967d44218','batch_txn_fba2cf0429654cc7a52069157bc75dfb','105574343','LIVE',8000,'BOX REFUND 68','970422','******3118','NGUYEN VAN DOANH','refund','SUCCEEDED','COMPLETED','SUCCEEDED','00','success',NULL,'{\"code\":\"00\",\"desc\":\"success\",\"data\":{\"id\":\"batch_accdd80ef19a4e59ae3e3e8967d44218\",\"referenceId\":\"RFD-68-A1\",\"transactions\":[{\"id\":\"batch_txn_fba2cf0429654cc7a52069157bc75dfb\",\"referenceId\":\"RFD-68-A1\",\"amount\":8000,\"description\":\"BOX REFUND 68\",\"toBin\":\"******\",\"toAccountNumber\":\"******\",\"toAccountName\":\"******\",\"reference\":\"******\",\"transactionDatetime\":\"2026-11-28T19:33:46+07:00\",\"errorMessage\":null,\"errorCode\":null,\"state\":\"SUCCEEDED\"}],\"category\":[\"refund\"],\"approvalState\":\"COMPLETED\",\"cre',1,68,187,'2026-11-28 19:33:41','2026-11-28 19:33:46','2026-11-28 19:33:46',NULL,'2026-11-28 19:33:46'),(46,70,'RFD-70-A1',NULL,'dbd63e1b-44e9-47b7-9870-ad0a61efd506',NULL,NULL,NULL,'LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','FAILED',NULL,'FAILED','403',NULL,'PayOS rejected credentials or IP whitelist.','{\"code\":\"403\",\"desc\":\"Địa chỉ IP không được phép truy cập hệ thống\",\"data\":null}',1,NULL,187,'2026-12-01 23:17:32','2026-12-01 23:17:32',NULL,'2026-12-01 23:17:32','2026-12-01 23:17:32'),(47,70,'RFD-70-A2',NULL,'ca015bf2-f02a-4db7-939e-5fc6700d83e7',NULL,NULL,NULL,'LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','FAILED',NULL,'FAILED','403',NULL,'PayOS rejected credentials or IP whitelist.','{\"code\":\"403\",\"desc\":\"Địa chỉ IP không được phép truy cập hệ thống\",\"data\":null}',2,NULL,187,'2026-12-01 23:19:22','2026-12-01 23:19:22',NULL,'2026-12-01 23:19:22','2026-12-01 23:19:22'),(48,70,'RFD-70-A3',NULL,'fa71b591-d65b-4b3a-a53c-213654494a43',NULL,NULL,NULL,'LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','FAILED',NULL,'FAILED','403',NULL,'PayOS rejected credentials or IP whitelist.','{\"code\":\"403\",\"desc\":\"Địa chỉ IP không được phép truy cập hệ thống\",\"data\":null}',3,NULL,187,'2026-12-01 23:19:46','2026-12-01 23:19:46',NULL,'2026-12-01 23:19:46','2026-12-01 23:19:46'),(49,70,'RFD-70-A4',NULL,'d06373be-5e98-44f6-81f3-a9ff6ae834b9',NULL,NULL,NULL,'LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','FAILED',NULL,'FAILED','403',NULL,'PayOS rejected credentials or IP whitelist.','{\"code\":\"403\",\"desc\":\"Địa chỉ IP không được phép truy cập hệ thống\",\"data\":null}',4,NULL,187,'2026-12-01 23:20:57','2026-12-01 23:20:57',NULL,'2026-12-01 23:20:57','2026-12-01 23:20:57'),(50,70,'RFD-70-A5',NULL,'9b1ff32d-2b95-4d8f-80ed-1c9997be8a2d',NULL,NULL,NULL,'LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','FAILED',NULL,'FAILED','403',NULL,'PayOS rejected credentials or IP whitelist.','{\"code\":\"403\",\"desc\":\"Địa chỉ IP không được phép truy cập hệ thống\",\"data\":null}',5,NULL,187,'2026-12-01 23:21:26','2026-12-01 23:21:26',NULL,'2026-12-01 23:21:26','2026-12-01 23:21:26'),(51,70,'RFD-70-A6',NULL,'e443d00b-7716-4560-9d64-4b1449053d47',NULL,NULL,NULL,'LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','FAILED',NULL,'FAILED','403',NULL,'PayOS rejected credentials or IP whitelist.','{\"code\":\"403\",\"desc\":\"Địa chỉ IP không được phép truy cập hệ thống\",\"data\":null}',6,NULL,187,'2026-12-01 23:24:03','2026-12-01 23:24:04',NULL,'2026-12-01 23:24:04','2026-12-01 23:24:04'),(52,70,'RFD-70-A7',NULL,'606dd109-7f41-464b-9d34-57251d4ed087','batch_07f3d34009a442d289652859e5f26ebd','batch_txn_fc2aa2b4c6e547ad8a55bd24127dac35','105574791','LIVE',39000,'BOX REFUND 70','970422','******3118','NGUYEN VAN DOANH','refund','SUCCEEDED','COMPLETED','SUCCEEDED','00','success',NULL,'{\"code\":\"00\",\"desc\":\"success\",\"data\":{\"id\":\"batch_07f3d34009a442d289652859e5f26ebd\",\"referenceId\":\"RFD-70-A7\",\"transactions\":[{\"id\":\"batch_txn_fc2aa2b4c6e547ad8a55bd24127dac35\",\"referenceId\":\"RFD-70-A7\",\"amount\":39000,\"description\":\"BOX REFUND 70\",\"toBin\":\"******\",\"toAccountNumber\":\"******\",\"toAccountName\":\"******\",\"reference\":\"******\",\"transactionDatetime\":\"2026-12-02T00:30:54+07:00\",\"errorMessage\":null,\"errorCode\":null,\"state\":\"SUCCEEDED\"}],\"category\":[\"refund\"],\"approvalState\":\"COMPLETED\",\"cr',7,70,187,'2026-12-02 00:30:45','2026-12-02 00:30:54','2026-12-02 00:30:54',NULL,'2026-12-02 00:30:54');
/*!40000 ALTER TABLE `payos_payout_transactions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payout_fee_assessments`
--

DROP TABLE IF EXISTS `payout_fee_assessments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payout_fee_assessments` (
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
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payout_fee_assessments`
--

LOCK TABLES `payout_fee_assessments` WRITE;
/*!40000 ALTER TABLE `payout_fee_assessments` DISABLE KEYS */;
INSERT INTO `payout_fee_assessments` VALUES (1,68,45,'PAYOS','SENDER_PAYS',8000,0,8000,8000,1,0,NULL,187,'2026-11-28 19:33:41'),(2,70,46,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-01 23:17:32'),(3,70,47,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-01 23:19:22'),(4,70,48,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-01 23:19:46'),(5,70,49,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-01 23:20:57'),(6,70,50,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-01 23:21:26'),(7,70,51,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-01 23:24:03'),(8,70,52,'PAYOS','SENDER_PAYS',39000,0,39000,39000,1,0,NULL,187,'2026-12-02 00:30:45');
/*!40000 ALTER TABLE `payout_fee_assessments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payout_reconciliation_logs`
--

DROP TABLE IF EXISTS `payout_reconciliation_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payout_reconciliation_logs` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payout_reconciliation_logs`
--

LOCK TABLES `payout_reconciliation_logs` WRITE;
/*!40000 ALTER TABLE `payout_reconciliation_logs` DISABLE KEYS */;
/*!40000 ALTER TABLE `payout_reconciliation_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `products`
--

DROP TABLE IF EXISTS `products`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `product_id` bigint NOT NULL AUTO_INCREMENT,
  `product_name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `product_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `current_price` decimal(12,2) NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`product_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `products`
--

LOCK TABLES `products` WRITE;
/*!40000 ALTER TABLE `products` DISABLE KEYS */;
INSERT INTO `products` VALUES (1,'Solo Popcorn Combo','POPCORN','1 Bắp ngọt lớn + 1 Nước ngọt có ga (Pepsi / 7Up / Mirinda) cỡ lớn',89000.00,'ACTIVE'),(2,'Couple Movie Night Combo','COMBO','1 Bắp phô mai & caramel cỡ đại + 2 Nước ngọt cỡ lớn + 1 Snack khoai tây',139000.00,'ACTIVE'),(3,'VIP Blockbuster Party Combo','COMBO','2 Bắp lớn (tự chọn vị) + 4 Nước ngọt lớn + 2 Xúc xích nướng',249000.00,'ACTIVE'),(4,'Signature Caramel Popcorn','POPCORN','Bắp rang bơ phủ sốt Caramel thượng hạng giòn tan cỡ lớn',65000.00,'ACTIVE'),(5,'Refreshing Soft Drink (Large)','DRINK','Nước ngọt giải khát ướp lạnh cỡ lớn (32oz)',39000.00,'ACTIVE');
/*!40000 ALTER TABLE `products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `promotions`
--

DROP TABLE IF EXISTS `promotions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `promotions` (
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
) ENGINE=InnoDB AUTO_INCREMENT=68 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `promotions`
--

LOCK TABLES `promotions` WRITE;
/*!40000 ALTER TABLE `promotions` DISABLE KEYS */;
INSERT INTO `promotions` VALUES (1,'New Member Welcome 15%',NULL,'BOXWELCOME','PERCENT',15.00,50000.00,0.00,'ALL','2026-01-01 00:00:00','2026-12-31 23:59:59',10000,128,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(2,'Midweek Movie Duo -30K',NULL,'BOXDUO','FIXED',30000.00,NULL,0.00,'ALL','2026-01-01 00:00:00','2026-12-31 23:59:59',10000,342,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(3,'Student Special Pass -20K',NULL,'BOXSTUDENT','FIXED',20000.00,NULL,0.00,'ALL','2026-01-01 00:00:00','2026-12-31 23:59:59',10000,510,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(4,'Black Friday Cinema Fest 20%',NULL,'BOXFRIDAY','PERCENT',20.00,100000.00,0.00,'ALL','2026-01-01 00:00:00','2026-12-31 23:59:59',10000,89,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(5,'Special Test Voucher - 10K Off','Instant 10,000 VND discount for testing. Min order: 0 VND.','BOX10K','FIXED',10000.00,10000.00,0.00,'ALL','2026-01-01 00:00:00','2027-12-31 23:59:59',10000,0,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(6,'Mega 50% Discount Test','50% off total booking value, up to 50,000 VND. Min order: 0 VND.','BOX50','PERCENT',50.00,50000.00,0.00,'ALL','2026-01-01 00:00:00','2027-12-31 23:59:59',10000,0,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(7,'Quick Test 5K Off','5,000 VND discount for small orders. Min order: 0 VND.','BOX5K','FIXED',5000.00,5000.00,0.00,'ALL','2026-01-01 00:00:00','2027-12-31 23:59:59',10000,0,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL),(8,'100% Free Ticket Voucher','100% discount for testing full payment waiver. Min order: 0 VND.','BOXFREE','PERCENT',100.00,500000.00,0.00,'ALL','2026-01-01 00:00:00','2027-12-31 23:59:59',10000,0,100,'ACTIVE',1,'CAMPAIGN',NULL,NULL,NULL);
/*!40000 ALTER TABLE `promotions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_appeal_history`
--

DROP TABLE IF EXISTS `refund_appeal_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_appeal_history` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_appeal_history`
--

LOCK TABLES `refund_appeal_history` WRITE;
/*!40000 ALTER TABLE `refund_appeal_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_appeal_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_appeals`
--

DROP TABLE IF EXISTS `refund_appeals`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_appeals` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_appeals`
--

LOCK TABLES `refund_appeals` WRITE;
/*!40000 ALTER TABLE `refund_appeals` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_appeals` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_approval_history`
--

DROP TABLE IF EXISTS `refund_approval_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_approval_history` (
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
) ENGINE=InnoDB AUTO_INCREMENT=218 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_approval_history`
--

LOCK TABLES `refund_approval_history` WRITE;
/*!40000 ALTER TABLE `refund_approval_history` DISABLE KEYS */;
INSERT INTO `refund_approval_history` VALUES (158,55,NULL,11,'CUSTOMER','SUBMITTED',NULL,'PENDING_REVIEW','Submitted via /contact with masked payout account ******4567','2026-11-21 21:31:47'),(159,55,NULL,583,'MANAGER','REQUEST_MORE_INFO','PENDING_REVIEW','MORE_INFO_REQUIRED','Please confirm whether the popcorn box seal was damaged at pickup.','2026-11-21 21:36:31'),(160,55,NULL,NULL,'CUSTOMER','CUSTOMER_REPLIED','MORE_INFO_REQUIRED','PENDING_REVIEW','Customer submitted additional information.','2026-11-21 21:37:08'),(161,55,59,583,'MANAGER','ITEM_APPROVED','PENDING','APPROVED','Cash: 53868 VND, Voucher: 0 VND','2026-11-21 21:41:35'),(162,55,NULL,583,'MANAGER','REQUEST_APPROVED','PENDING_REVIEW','APPROVED','Verified INC-20261121-3923 defective popcorn batch and customer reply. Approving Solo Combo popcorn component refund (53,868 VND).','2026-11-21 21:41:35'),(203,68,NULL,625,'CUSTOMER','SUBMITTED',NULL,'PENDING_REVIEW','Submitted via /contact with masked payout account ******3118','2026-11-28 19:12:31'),(204,68,74,187,'ADMIN','ITEM_APPROVED','PENDING_REVIEW','APPROVED','Cash: 4000 VND, Voucher: 0 VND','2026-11-28 19:14:13'),(205,68,75,187,'ADMIN','ITEM_APPROVED','PENDING_REVIEW','APPROVED','Cash: 4000 VND, Voucher: 0 VND','2026-11-28 19:14:13'),(206,68,NULL,187,'ADMIN','BUSINESS_APPROVED_QUEUED_FOR_PAYOUT','PENDING_REVIEW','AWAITING_PAYOUT_APPROVAL','Full business approval — ','2026-11-28 19:14:13'),(207,68,NULL,187,'ADMIN','PAYOUT_APPROVED','AWAITING_PAYOUT_APPROVAL','PAYOUT_APPROVED','[Single-Admin: same user verified Stage 1 and approved Stage 2] Admin approved payout dispatch (8000 VND)','2026-11-28 19:33:41'),(208,69,NULL,625,'CUSTOMER','SUBMITTED',NULL,'PENDING_REVIEW','Submitted via /contact with masked payout account ******3118','2026-12-01 15:44:30'),(209,69,NULL,187,'ADMIN','REQUEST_CANCELLED','PENDING_REVIEW','CANCELLED','bbvvbvvbvvvbffbdbfdgdfgfdg','2026-12-01 15:45:46'),(210,69,NULL,NULL,'CUSTOMER','CUSTOMER_REPLIED','MORE_INFO_REQUIRED','CANCELLED','Customer submitted additional information.','2026-12-01 15:50:46'),(211,70,NULL,625,'CUSTOMER','SUBMITTED',NULL,'PENDING_REVIEW','Submitted via /contact with masked payout account ******3118','2026-12-01 15:55:04'),(212,70,NULL,187,'ADMIN','VERIFICATION_STARTED','PENDING_REVIEW','UNDER_VERIFICATION',NULL,'2026-12-01 15:56:13'),(213,70,NULL,187,'ADMIN','REQUEST_VERIFIED','UNDER_VERIFICATION','VERIFIED',NULL,'2026-12-01 15:56:20'),(214,70,78,187,'ADMIN','ITEM_APPROVED','VERIFIED','APPROVED','Cash: 19500 VND, Voucher: 0 VND','2026-12-01 23:17:06'),(215,70,79,187,'ADMIN','ITEM_APPROVED','VERIFIED','APPROVED','Cash: 19500 VND, Voucher: 0 VND','2026-12-01 23:17:06'),(216,70,NULL,187,'ADMIN','BUSINESS_APPROVED_QUEUED_FOR_PAYOUT','VERIFIED','AWAITING_PAYOUT_APPROVAL','Full business approval — ','2026-12-01 23:17:06'),(217,70,NULL,187,'ADMIN','PAYOUT_APPROVED','AWAITING_PAYOUT_APPROVAL','PAYOUT_APPROVED','[Single-Admin: same user verified Stage 1 and approved Stage 2] Admin approved payout dispatch (39000 VND)','2026-12-01 23:17:32');
/*!40000 ALTER TABLE `refund_approval_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_audit_logs`
--

DROP TABLE IF EXISTS `refund_audit_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_audit_logs` (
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
) ENGINE=InnoDB AUTO_INCREMENT=228 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_audit_logs`
--

LOCK TABLES `refund_audit_logs` WRITE;
/*!40000 ALTER TABLE `refund_audit_logs` DISABLE KEYS */;
INSERT INTO `refund_audit_logs` VALUES (147,55,'REFUND_REQUEST',55,'REFUND_SUBMITTED',NULL,'CUSTOMER',1,'0:0:0:0:0:0:0:1','{\"requestCode\":\"RFD-20261121-5170\",\"maskedAccount\":\"******4567\"}','2026-11-21 21:31:48'),(148,55,'REFUND_REQUEST',55,'REFUND_APPROVED',583,'MANAGER',1,NULL,'{\"cashApproved\":53868,\"voucherApproved\":0}','2026-11-21 21:41:35'),(149,55,'PAYOUT',36,'PAYOUT_SUCCEEDED',583,NULL,1,NULL,'{\"referenceId\":\"RFD-55-A1\",\"status\":\"SUCCEEDED\",\"amount\":53868}','2026-11-21 21:41:35'),(186,NULL,'LIVE_PAYOUT_CONTROL',0,'LIVE_PAYOUT_MODE_ENABLED',187,'ADMIN',NULL,'0:0:0:0:0:0:0:1','{\"from\":\"DISABLED\",\"to\":\"LIVE\",\"note\":\"\"}','2026-11-28 18:48:24'),(187,68,'REFUND_REQUEST',68,'REFUND_SUBMITTED',625,'CUSTOMER',1,'0:0:0:0:0:0:0:1','{\"requestCode\":\"RFD-20261128-3896\",\"maskedAccount\":\"******3118\"}','2026-11-28 19:12:31'),(188,68,'REFUND_REQUEST',68,'REFUND_METHOD_FALLBACK_SELECTED',187,'ADMIN',1,NULL,'{\"refundMethod\":\"BANK_PAYOUT\",\"originalPaymentId\":19,\"originalPaymentRef\":\"FT26332079349720\",\"reason\":\"Original payment channel (PAYOS/PAYOS_QR) does not support automated direct reversal; fell back to BANK_PAYOUT via PayOS Payout v1.\"}','2026-11-28 19:14:13'),(189,68,'REFUND_REQUEST',68,'REFUND_QUEUED_FOR_PAYOUT',187,'ADMIN',1,NULL,'{\"voucherApproved\":0,\"cashApproved\":8000}','2026-11-28 19:14:13'),(190,NULL,'LIVE_PAYOUT_CONTROL',0,'LIVE_PAYOUT_MODE_ENABLED',187,'ADMIN',NULL,'0:0:0:0:0:0:0:1','{\"from\":\"DISABLED\",\"to\":\"LIVE\",\"note\":\"\"}','2026-11-28 19:31:41'),(191,NULL,'LIVE_PAYOUT_CONTROL',0,'LIVE_PAYOUT_MAX_AMOUNT_SET',187,'ADMIN',NULL,'0:0:0:0:0:0:0:1','{\"previousMaxVnd\":null,\"newMaxVnd\":10000,\"note\":\"\"}','2026-11-28 19:31:47'),(192,68,'REFUND_REQUEST',68,'LIVE_PAYOUT_CONFIRMATION_ISSUED',187,'ADMIN',NULL,'0:0:0:0:0:0:0:1','{\"amountVnd\":8000,\"referenceId\":\"RFD-68-A1\"}','2026-11-28 19:32:04'),(193,68,'REFUND_REQUEST',68,'LIVE_PAYOUT_EXECUTE_REQUESTED',187,'ADMIN',NULL,'0:0:0:0:0:0:0:1','{\"amountVnd\":8000,\"referenceId\":\"RFD-68-A1\",\"note\":\"\"}','2026-11-28 19:33:41'),(194,68,'REFUND_REQUEST',68,'REFUND_METHOD_FALLBACK_SELECTED',187,'ADMIN',1,NULL,'{\"refundMethod\":\"BANK_PAYOUT\",\"originalPaymentId\":19,\"originalPaymentRef\":\"FT26332079349720\",\"reason\":\"Original payment channel (PAYOS/PAYOS_QR) does not support automated direct reversal; fell back to BANK_PAYOUT via PayOS Payout v1.\"}','2026-11-28 19:33:41'),(195,68,'REFUND_REQUEST',68,'PAYOUT_APPROVED',187,'ADMIN',1,NULL,'{\"cashVnd\":8000,\"singleAdminSelfApproved\":true,\"stage1VerifierUserId\":187}','2026-11-28 19:33:41'),(196,68,'REFUND_REQUEST',68,'SINGLE_ADMIN_PAYOUT_SELF_APPROVED',187,'ADMIN',1,NULL,'{\"stage1VerifierUserId\":187,\"cashVnd\":8000,\"stage2ApproverUserId\":187}','2026-11-28 19:33:41'),(197,68,'PAYOUT',45,'PAYOUT_SUCCEEDED',187,NULL,1,NULL,'{\"referenceId\":\"RFD-68-A1\",\"status\":\"SUCCEEDED\",\"amount\":8000}','2026-11-28 19:33:46'),(198,68,'REFUND_REQUEST',68,'LIVE_PAYOUT_EXECUTE_RETURNED',187,'ADMIN',NULL,'0:0:0:0:0:0:0:1','{\"referenceId\":\"RFD-68-A1\"}','2026-11-28 19:33:46'),(199,69,'REFUND_REQUEST',69,'REFUND_SUBMITTED',625,'CUSTOMER',2,'127.0.0.1','{\"requestCode\":\"RFD-20261201-1554\",\"maskedAccount\":\"******3118\"}','2026-12-01 15:44:30'),(200,69,'REFUND_REQUEST',69,'REFUND_CANCELLED',187,'ADMIN',2,NULL,'{\"voucherApproved\":0,\"cashApproved\":0}','2026-12-01 15:45:46'),(201,70,'REFUND_REQUEST',70,'REFUND_SUBMITTED',625,'CUSTOMER',2,'127.0.0.1','{\"requestCode\":\"RFD-20261201-7208\",\"maskedAccount\":\"******3118\"}','2026-12-01 15:55:04'),(202,70,'REFUND_REQUEST',70,'REFUND_VERIFICATION_STARTED',187,'ADMIN',2,NULL,'{\"voucherApproved\":0,\"cashApproved\":0}','2026-12-01 15:56:13'),(203,70,'REFUND_REQUEST',70,'REFUND_VERIFIED',187,'ADMIN',2,NULL,'{\"voucherApproved\":0,\"cashApproved\":0}','2026-12-01 15:56:20'),(204,NULL,'INCIDENT_REPORT',17,'INCIDENT_CUSTOMER_NOTIFIED_UPDATED',187,'ADMIN',1,NULL,'{\"incidentCode\":\"INC-20261121-4765\",\"note\":\"Updated customer_notified_at to null\"}','2026-12-01 23:11:08'),(205,NULL,'INCIDENT_REPORT',17,'INCIDENT_CUSTOMER_NOTIFIED_UPDATED',187,'ADMIN',1,NULL,'{\"incidentCode\":\"INC-20261121-4765\",\"note\":\"Updated customer_notified_at to 2026-12-01T23:11\"}','2026-12-01 23:11:12'),(206,70,'ADMIN_OPERATIONAL_TAKEOVER',2,'ADMIN_TAKEOVER_CONFIRMED',187,'ADMIN',2,NULL,'{\"cinemaId\":2,\"refundRequestId\":70,\"reason\":\"nnvbnv\",\"actorName\":\"BOX Cinema Administrator\",\"actorEmail\":\"admin@gmail.com\",\"activeAssignedManagerCount\":0,\"assignedManagerSnapshot\":[]}','2026-12-01 23:16:11'),(207,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"REFUND_REVIEW_DECIDE_ITEMS\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:17:06'),(208,70,'REFUND_REQUEST',70,'REFUND_METHOD_FALLBACK_SELECTED',187,'ADMIN',2,NULL,'{\"refundMethod\":\"BANK_PAYOUT\",\"originalPaymentId\":21,\"originalPaymentRef\":\"FT26335718641210\",\"reason\":\"Original payment channel (PAYOS/PAYOS_QR) does not support automated direct reversal; fell back to BANK_PAYOUT via PayOS Payout v1.\"}','2026-12-01 23:17:06'),(209,70,'REFUND_REQUEST',70,'REFUND_QUEUED_FOR_PAYOUT',187,'ADMIN',2,NULL,'{\"cashApproved\":39000,\"voucherApproved\":0}','2026-12-01 23:17:06'),(210,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"APPROVE_AND_DISPATCH_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:17:31'),(211,70,'REFUND_REQUEST',70,'REFUND_METHOD_FALLBACK_SELECTED',187,'ADMIN',2,NULL,'{\"refundMethod\":\"BANK_PAYOUT\",\"originalPaymentId\":21,\"originalPaymentRef\":\"FT26335718641210\",\"reason\":\"Original payment channel (PAYOS/PAYOS_QR) does not support automated direct reversal; fell back to BANK_PAYOUT via PayOS Payout v1.\"}','2026-12-01 23:17:32'),(212,70,'REFUND_REQUEST',70,'PAYOUT_APPROVED',187,'ADMIN',2,NULL,'{\"cashVnd\":39000,\"singleAdminSelfApproved\":true,\"stage1VerifierUserId\":187}','2026-12-01 23:17:32'),(213,70,'REFUND_REQUEST',70,'SINGLE_ADMIN_PAYOUT_SELF_APPROVED',187,'ADMIN',2,NULL,'{\"cashVnd\":39000,\"stage1VerifierUserId\":187,\"stage2ApproverUserId\":187}','2026-12-01 23:17:32'),(214,70,'PAYOUT',46,'PAYOUT_FAILED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A1\",\"status\":\"FAILED\",\"amount\":39000}','2026-12-01 23:17:32'),(215,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:19:22'),(216,70,'PAYOUT',47,'PAYOUT_FAILED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A2\",\"status\":\"FAILED\",\"amount\":39000}','2026-12-01 23:19:22'),(217,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:19:45'),(218,70,'PAYOUT',48,'PAYOUT_FAILED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A3\",\"status\":\"FAILED\",\"amount\":39000}','2026-12-01 23:19:46'),(219,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:20:57'),(220,70,'PAYOUT',49,'PAYOUT_FAILED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A4\",\"status\":\"FAILED\",\"amount\":39000}','2026-12-01 23:20:57'),(221,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:21:25'),(222,70,'PAYOUT',50,'PAYOUT_FAILED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A5\",\"status\":\"FAILED\",\"amount\":39000}','2026-12-01 23:21:26'),(223,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-01 23:24:03'),(224,70,'PAYOUT',51,'PAYOUT_FAILED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A6\",\"status\":\"FAILED\",\"amount\":39000}','2026-12-01 23:24:04'),(225,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-02 00:30:40'),(226,70,'PAYOUT',52,'PAYOUT_SUCCEEDED',187,NULL,2,NULL,'{\"referenceId\":\"RFD-70-A7\",\"status\":\"SUCCEEDED\",\"amount\":39000}','2026-12-02 00:30:54'),(227,70,'CINEMA_AUTHORITY',2,'ADMIN_REPLACEMENT_OPERATOR_ACTION',187,'ADMIN',2,NULL,'{\"operation\":\"RETRY_PAYOUT\",\"cinemaId\":2,\"reason\":\"NO_ACTIVE_ASSIGNED_MANAGER\",\"actorEmail\":\"admin@gmail.com\",\"refundRequestId\":70}','2026-12-02 00:31:01');
/*!40000 ALTER TABLE `refund_audit_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_communications`
--

DROP TABLE IF EXISTS `refund_communications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_communications` (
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
) ENGINE=InnoDB AUTO_INCREMENT=82 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_communications`
--

LOCK TABLES `refund_communications` WRITE;
/*!40000 ALTER TABLE `refund_communications` DISABLE KEYS */;
INSERT INTO `refund_communications` VALUES (61,55,'CUSTOMER',11,'Candy Customer','Popcorn in Solo Combo was cold and stale. Requesting refund for this combo component only.',NULL,0,'2026-11-21 21:31:47'),(62,55,'MANAGER',583,'QA Manager Branch 1','Please confirm whether the popcorn box seal was damaged at pickup.',NULL,1,'2026-11-21 21:36:31'),(63,55,'CUSTOMER',11,'Candy Customer','Yes, the popcorn box seal was torn and popcorn was cold.','https://example.com/evidence-popcorn.jpg',0,'2026-11-21 21:37:08'),(78,68,'CUSTOMER',625,'8 Đặng Ích Dũng','Lỗi không xem đc',NULL,0,'2026-11-28 19:12:31'),(79,69,'CUSTOMER',625,'8 Đặng Ích Dũng','gfgfgdfgfdgf',NULL,0,'2026-12-01 15:44:30'),(80,69,'CUSTOMER',625,'8 Đặng Ích Dũng','bsdfbdskfdsfds',NULL,0,'2026-12-01 15:50:46'),(81,70,'CUSTOMER',625,'8 Đặng Ích Dũng','dfgfdgfdgdfgdfgfdgfdvccxvcvxc',NULL,0,'2026-12-01 15:55:04');
/*!40000 ALTER TABLE `refund_communications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_evidence_files`
--

DROP TABLE IF EXISTS `refund_evidence_files`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_evidence_files` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_evidence_files`
--

LOCK TABLES `refund_evidence_files` WRITE;
/*!40000 ALTER TABLE `refund_evidence_files` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_evidence_files` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_financial_ledger`
--

DROP TABLE IF EXISTS `refund_financial_ledger`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_financial_ledger` (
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
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_financial_ledger`
--

LOCK TABLES `refund_financial_ledger` WRITE;
/*!40000 ALTER TABLE `refund_financial_ledger` DISABLE KEYS */;
INSERT INTO `refund_financial_ledger` VALUES (1,'LDG-20261201231705-AA99A8','RFD_APPROVAL:70','REFUND_RESERVATION',2,69,70,NULL,NULL,NULL,187,'ADMIN',39000,0,0,'VND','{\"hasCashPayout\":true,\"requestStatus\":\"AWAITING_PAYOUT_APPROVAL\"}','2026-12-01 23:17:06'),(2,'LDG-20261201231732-730D3A','PAYOUT_FAIL:46','PAYOUT_FAILED',2,69,70,NULL,46,NULL,NULL,NULL,39000,0,0,'VND','{\"reason\":\"PayOS rejected credentials or IP whitelist.\",\"code\":\"403\"}','2026-12-01 23:17:32'),(3,'LDG-20261201231922-8A0F33','PAYOUT_FAIL:47','PAYOUT_FAILED',2,69,70,NULL,47,NULL,NULL,NULL,39000,0,0,'VND','{\"reason\":\"PayOS rejected credentials or IP whitelist.\",\"code\":\"403\"}','2026-12-01 23:19:22'),(4,'LDG-20261201231945-848F6C','PAYOUT_FAIL:48','PAYOUT_FAILED',2,69,70,NULL,48,NULL,NULL,NULL,39000,0,0,'VND','{\"reason\":\"PayOS rejected credentials or IP whitelist.\",\"code\":\"403\"}','2026-12-01 23:19:46'),(5,'LDG-20261201232057-45FD65','PAYOUT_FAIL:49','PAYOUT_FAILED',2,69,70,NULL,49,NULL,NULL,NULL,39000,0,0,'VND','{\"reason\":\"PayOS rejected credentials or IP whitelist.\",\"code\":\"403\"}','2026-12-01 23:20:57'),(6,'LDG-20261201232125-49FAD7','PAYOUT_FAIL:50','PAYOUT_FAILED',2,69,70,NULL,50,NULL,NULL,NULL,39000,0,0,'VND','{\"reason\":\"PayOS rejected credentials or IP whitelist.\",\"code\":\"403\"}','2026-12-01 23:21:26'),(7,'LDG-20261201232403-FC4D7E','PAYOUT_FAIL:51','PAYOUT_FAILED',2,69,70,NULL,51,NULL,NULL,NULL,39000,0,0,'VND','{\"reason\":\"PayOS rejected credentials or IP whitelist.\",\"code\":\"403\"}','2026-12-01 23:24:04'),(8,'LDG-20261202003054-A469A3','PAYOUT_SUCC:52','PAYOUT_SUCCEEDED',2,69,70,NULL,52,NULL,NULL,NULL,39000,0,0,'VND','{\"referenceId\":\"RFD-70-A7\",\"payoutId\":\"batch_07f3d34009a442d289652859e5f26ebd\"}','2026-12-02 00:30:54');
/*!40000 ALTER TABLE `refund_financial_ledger` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_limit_buckets`
--

DROP TABLE IF EXISTS `refund_limit_buckets`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_limit_buckets` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_limit_buckets`
--

LOCK TABLES `refund_limit_buckets` WRITE;
/*!40000 ALTER TABLE `refund_limit_buckets` DISABLE KEYS */;
INSERT INTO `refund_limit_buckets` VALUES ('CIN:1:2026-11-28','CINEMA_DAILY',1,'2026-11-28',0,8000,'2026-11-28 19:33:46');
/*!40000 ALTER TABLE `refund_limit_buckets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_limit_config_history`
--

DROP TABLE IF EXISTS `refund_limit_config_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_limit_config_history` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_limit_config_history`
--

LOCK TABLES `refund_limit_config_history` WRITE;
/*!40000 ALTER TABLE `refund_limit_config_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_limit_config_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_limit_configs`
--

DROP TABLE IF EXISTS `refund_limit_configs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_limit_configs` (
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
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_limit_configs`
--

LOCK TABLES `refund_limit_configs` WRITE;
/*!40000 ALTER TABLE `refund_limit_configs` DISABLE KEYS */;
INSERT INTO `refund_limit_configs` VALUES (1,'MANAGER_PER_REQUEST',500000,'Max VND a Manager can approve for a single refund request without Admin override',1,NULL,'2026-11-26 16:13:34','2026-11-26 16:13:34'),(2,'MANAGER_DAILY',2000000,'Max cumulative VND a single Manager can approve per Asia/Ho_Chi_Minh calendar day',1,NULL,'2026-11-26 16:13:34','2026-11-26 16:13:34'),(3,'CINEMA_DAILY',5000000,'Max cumulative VND a Cinema branch can approve per Asia/Ho_Chi_Minh calendar day',1,NULL,'2026-11-26 16:13:34','2026-11-26 16:13:34'),(4,'INCIDENT_CUMULATIVE',10000000,'Max cumulative VND approved across all refund requests linked to a single incident',1,NULL,'2026-11-26 16:13:34','2026-11-26 16:13:34');
/*!40000 ALTER TABLE `refund_limit_configs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_limit_overrides`
--

DROP TABLE IF EXISTS `refund_limit_overrides`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_limit_overrides` (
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
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_limit_overrides`
--

LOCK TABLES `refund_limit_overrides` WRITE;
/*!40000 ALTER TABLE `refund_limit_overrides` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_limit_overrides` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_limit_reservations`
--

DROP TABLE IF EXISTS `refund_limit_reservations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_limit_reservations` (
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
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_limit_reservations`
--

LOCK TABLES `refund_limit_reservations` WRITE;
/*!40000 ALTER TABLE `refund_limit_reservations` DISABLE KEYS */;
INSERT INTO `refund_limit_reservations` VALUES (1,68,NULL,1,NULL,'2026-11-28',8000,'COMMITTED','REQ:68',0,'2026-11-28 19:14:13','2026-11-28 19:33:46',NULL,NULL,'2026-11-28 19:33:46');
/*!40000 ALTER TABLE `refund_limit_reservations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_request_items`
--

DROP TABLE IF EXISTS `refund_request_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_request_items` (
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
) ENGINE=InnoDB AUTO_INCREMENT=80 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_request_items`
--

LOCK TABLES `refund_request_items` WRITE;
/*!40000 ALTER TABLE `refund_request_items` DISABLE KEYS */;
INSERT INTO `refund_request_items` VALUES (59,55,'COMBO_COMPONENT',NULL,NULL,7,38,'Bắp Rang Bơ Truyền Thống (Size Lớn (L)) — Solo Combo',1,1,1,53868.42,0.00,53868.00,53868.00,0.00,'APPROVED','',583,'2026-11-21 21:41:35',NULL,'2026-11-21 21:31:47','2026-11-21 21:41:35'),(74,68,'TICKET',45,71,NULL,NULL,'Ticket E9 (TCK-20261128-8650-E9)',1,1,1,4000.00,0.00,4000.00,4000.00,0.00,'APPROVED','',187,'2026-11-28 19:14:13','TICKET:45','2026-11-28 19:12:31','2026-11-28 19:14:13'),(75,68,'TICKET',46,72,NULL,NULL,'Ticket E10 (TCK-20261128-8650-E10)',1,1,1,4000.00,0.00,4000.00,4000.00,0.00,'APPROVED','',187,'2026-11-28 19:14:13','TICKET:46','2026-11-28 19:12:31','2026-11-28 19:14:13'),(76,69,'TICKET',103,75,NULL,NULL,'Ticket F9 (TCK-20261201-3926-F9)',1,1,0,19500.00,0.00,19500.00,0.00,0.00,'CANCELLED',NULL,NULL,NULL,NULL,'2026-12-01 15:44:30','2026-12-01 15:45:46'),(77,69,'TICKET',104,76,NULL,NULL,'Ticket F10 (TCK-20261201-3926-F10)',1,1,0,19500.00,0.00,19500.00,0.00,0.00,'CANCELLED',NULL,NULL,NULL,NULL,'2026-12-01 15:44:30','2026-12-01 15:45:46'),(78,70,'TICKET',103,75,NULL,NULL,'Ticket F9 (TCK-20261201-3926-F9)',1,1,1,19500.00,0.00,19500.00,19500.00,0.00,'APPROVED','',187,'2026-12-01 23:17:06','TICKET:103','2026-12-01 15:55:04','2026-12-01 23:17:06'),(79,70,'TICKET',104,76,NULL,NULL,'Ticket F10 (TCK-20261201-3926-F10)',1,1,1,19500.00,0.00,19500.00,19500.00,0.00,'APPROVED','',187,'2026-12-01 23:17:06','TICKET:104','2026-12-01 15:55:04','2026-12-01 23:17:06');
/*!40000 ALTER TABLE `refund_request_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_requests`
--

DROP TABLE IF EXISTS `refund_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_requests` (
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
) ENGINE=InnoDB AUTO_INCREMENT=71 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_requests`
--

LOCK TABLES `refund_requests` WRITE;
/*!40000 ALTER TABLE `refund_requests` DISABLE KEYS */;
INSERT INTO `refund_requests` VALUES (55,'RFD-20261121-5170',7,1,11,'Candy Customer','0901234567','candydark05@gmail.com','BOX-20261116-8735',NULL,'PRODUCT_INCIDENT','Popcorn in Solo Combo was cold and stale. Requesting refund for this combo component only.','https://example.com/evidence-popcorn.jpg','970422','MB Bank (MBBank)','GCM1:iby5v/UAPFvnjwrQ3PxAISdGRSSB0cu/jzeSRnaHoFIFud/9Zk8=','******4567','a7aa3fb0c56def2c22a67a7eafc2dc57b7238f21f445dde227afc2aa52592641','CANDY CUSTOMER',NULL,NULL,53868.00,53868.00,0.00,'COMPLETED','SUCCEEDED','NOT_REQUIRED','SUCCESS','BANK_PAYOUT',NULL,NULL,NULL,NULL,0,NULL,NULL,NULL,583,'2026-11-21 21:41:35',NULL,NULL,'Verified INC-20261121-3923 defective popcorn batch and customer reply. Approving Solo Combo popcorn component refund (53,868 VND).',NULL,583,'2026-11-21 21:41:35',NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL,NULL,'2026-11-21 21:31:47','2026-11-26 16:13:34'),(68,'RFD-20261128-3896',67,1,625,'8 Đặng Ích Dũng','+84967629021','doanhnguyenvan273@gmail.com','BOX-20261128-8650',NULL,'CINEMA_INCIDENT','Lỗi không xem đc',NULL,'970422','MB Bank (MBBank)','GCM1:3+5EYfQNjn+7H5EZUDyaYiNCf8ro0X6jkkvfCfjRUl5yFcgUC0o=','******3118','059a937b3fba22fe9c0048a52e3e42beab905a3530fe1f0e62ca56feb2d741f9','NGUYEN VAN DOANH',NULL,1,8000.00,8000.00,0.00,'COMPLETED','SUCCEEDED','NOT_REQUIRED','SUCCESS','BANK_PAYOUT',19,'FT26332079349720','2026-12-03 21:10:00','NORMAL_72H',0,NULL,NULL,NULL,187,'2026-11-28 19:14:13',NULL,NULL,'',NULL,187,'2026-11-28 19:33:41',NULL,'SENDER_PAYS',0,NULL,'{\"accountHolderName\":\"NGUYEN VAN DOANH\",\"approvedAmountVnd\":8000,\"bankBin\":\"970422\",\"bankName\":\"MB Bank (MBBank)\",\"refundRequestId\":68,\"requestCode\":\"RFD-20261128-3896\",\"toAccountNumberHash\":\"059a937b3fba22fe9c0048a52e3e42beab905a3530fe1f0e62ca56feb2d741f9\",\"toAccountNumberMasked\":\"******3118\"}','6e3e84afd3afb7c7cc39998722f032aac4491f23b455532f60e1f0a292114841',0,NULL,NULL,NULL,'2026-11-28 19:12:31','2026-11-28 19:33:46'),(69,'RFD-20261201-1554',69,2,625,'8 Đặng Ích Dũng','+84967629021','doanhnguyenvan273@gmail.com','BOX-20261201-3926',NULL,'PRODUCT_INCIDENT','gfgfgdfgfdgf',NULL,'970422','MB Bank (MBBank)','GCM1:ucE9oRnKby9BgKd3F400X6i1BbFzHqZ2X6Mu0ElmpqwqM3PK5jM=','******3118','059a937b3fba22fe9c0048a52e3e42beab905a3530fe1f0e62ca56feb2d741f9','NGUYEN VAN DOANH',NULL,1,39000.00,0.00,0.00,'CANCELLED','CANCELLED','NOT_REQUIRED','CANCELLED','BANK_PAYOUT',21,'FT26335718641210','2026-12-04 22:44:00','NORMAL_72H',0,NULL,NULL,NULL,187,'2026-12-01 15:45:46',NULL,NULL,'bbvvbvvbvvvbffbdbfdgdfgfdg',NULL,NULL,NULL,NULL,NULL,0,NULL,NULL,NULL,0,NULL,NULL,NULL,'2026-12-01 15:44:30','2026-12-01 15:45:46'),(70,'RFD-20261201-7208',69,2,625,'8 Đặng Ích Dũng','+84967629021','doanhnguyenvan273@gmail.com','BOX-20261201-3926',NULL,'CINEMA_INCIDENT','dfgfdgfdgdfgdfgfdgfdvccxvcvxc',NULL,'970422','MB Bank (MBBank)','GCM1:By7uuegWA+Hy/jLCOSkw32v/snUhrULh/9QnYyD7V8lOb0MzUig=','******3118','059a937b3fba22fe9c0048a52e3e42beab905a3530fe1f0e62ca56feb2d741f9','NGUYEN VAN DOANH',NULL,1,39000.00,39000.00,0.00,'COMPLETED','SUCCEEDED','NOT_REQUIRED','SUCCESS','BANK_PAYOUT',21,'FT26335718641210','2026-12-04 22:44:00','NORMAL_72H',0,NULL,NULL,NULL,187,'2026-12-01 23:17:06',NULL,NULL,'',NULL,187,'2026-12-01 23:17:32',NULL,'SENDER_PAYS',0,NULL,'{\"accountHolderName\":\"NGUYEN VAN DOANH\",\"approvedAmountVnd\":39000,\"bankBin\":\"970422\",\"bankName\":\"MB Bank (MBBank)\",\"refundRequestId\":70,\"requestCode\":\"RFD-20261201-7208\",\"toAccountNumberHash\":\"059a937b3fba22fe9c0048a52e3e42beab905a3530fe1f0e62ca56feb2d741f9\",\"toAccountNumberMasked\":\"******3118\"}','e6eb544deadad3df1b314de1435b70507f46dd0c8adc43aa0044777c35b2650d',0,NULL,NULL,NULL,'2026-12-01 15:55:04','2026-12-02 00:30:54');
/*!40000 ALTER TABLE `refund_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rooms`
--

DROP TABLE IF EXISTS `rooms`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rooms` (
  `room_id` bigint NOT NULL AUTO_INCREMENT,
  `cinema_id` bigint NOT NULL,
  `room_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `room_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`room_id`),
  KEY `fk_rooms_cinema` (`cinema_id`),
  CONSTRAINT `fk_rooms_cinema` FOREIGN KEY (`cinema_id`) REFERENCES `cinemas` (`cinema_id`) ON DELETE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rooms`
--

LOCK TABLES `rooms` WRITE;
/*!40000 ALTER TABLE `rooms` DISABLE KEYS */;
INSERT INTO `rooms` VALUES (1,1,'Screen 01 - Standard Luxe','2D Standard','ACTIVE'),(2,1,'Screen 02 - IMAX Laser','IMAX Laser','ACTIVE'),(3,1,'Screen 03 - 4DX Motion','4DX Motion','ACTIVE'),(4,1,'Screen 04 - Gold Class','Gold Class','ACTIVE'),(5,2,'Screen 01 - Premier 2D','2D Standard','ACTIVE'),(6,2,'Screen 02 - IMAX Grand','IMAX Laser','ACTIVE'),(7,2,'Screen 03 - 4DX Motion','4DX Motion','ACTIVE'),(8,2,'Screen 04 - Gold Class','Gold Class','ACTIVE'),(9,3,'Screen 01 - Standard Luxe','2D Standard','ACTIVE'),(10,3,'Screen 02 - IMAX Laser','IMAX Laser','ACTIVE'),(11,3,'Screen 03 - 4DX Motion','4DX Motion','ACTIVE'),(12,3,'Screen 04 - Gold Class','Gold Class','ACTIVE');
/*!40000 ALTER TABLE `rooms` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `seat_types`
--

DROP TABLE IF EXISTS `seat_types`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seat_types` (
  `seat_type_id` bigint NOT NULL AUTO_INCREMENT,
  `type_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `price_surcharge` decimal(12,2) NOT NULL DEFAULT '0.00',
  `shape_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'standard',
  PRIMARY KEY (`seat_type_id`),
  UNIQUE KEY `type_name` (`type_name`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seat_types`
--

LOCK TABLES `seat_types` WRITE;
/*!40000 ALTER TABLE `seat_types` DISABLE KEYS */;
INSERT INTO `seat_types` VALUES (1,'STANDARD','Ghế tiêu chuẩn với tầm nhìn tối ưu và đệm êm ái.',0.00,'standard'),(2,'VIP','Ghế VIP hàng giữa trung tâm, góc nhìn và âm thanh chuẩn nhất rạp.',3000.00,'vip'),(3,'SWEETBOX','Ghế sofa đôi Sweetbox rộng rãi ở hàng cuối dành cho 2 người.',5000.00,'sweetbox'),(4,'IMAX_SEAT','Ghế công thái học tối ưu tầm nhìn màn hình cực đại IMAX Laser.',6000.00,'imax'),(5,'SEAT_4DX','Ghế chuyển động đa chiều kèm hiệu ứng gió, nước, ánh sáng 4DX.',7000.00,'4dx'),(6,'RECLINER','Ghế ngả lưng bọc da cao cấp 180 độ tại phòng chiếu Gold Class.',10000.00,'recliner'),(7,'WHEELCHAIR','Vị trí ưu tiên không gian phẳng dành cho khách hàng sử dụng xe lăn.',0.00,'wheelchair');
/*!40000 ALTER TABLE `seat_types` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `seats`
--

DROP TABLE IF EXISTS `seats`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seats` (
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
) ENGINE=InnoDB AUTO_INCREMENT=963 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seats`
--

LOCK TABLES `seats` WRITE;
/*!40000 ALTER TABLE `seats` DISABLE KEYS */;
INSERT INTO `seats` VALUES (1,1,7,'A',1,NULL,'ACTIVE'),(2,1,1,'A',2,NULL,'ACTIVE'),(3,1,1,'A',3,NULL,'ACTIVE'),(4,1,1,'A',4,NULL,'ACTIVE'),(5,1,1,'A',5,NULL,'ACTIVE'),(6,1,1,'A',6,NULL,'ACTIVE'),(7,1,1,'A',7,NULL,'ACTIVE'),(8,1,1,'A',8,NULL,'ACTIVE'),(9,1,1,'A',9,NULL,'ACTIVE'),(10,1,7,'A',10,NULL,'ACTIVE'),(11,1,1,'B',1,NULL,'ACTIVE'),(12,1,1,'B',2,NULL,'ACTIVE'),(13,1,1,'B',3,NULL,'ACTIVE'),(14,1,1,'B',4,NULL,'ACTIVE'),(15,1,1,'B',5,NULL,'ACTIVE'),(16,1,1,'B',6,NULL,'ACTIVE'),(17,1,1,'B',7,NULL,'ACTIVE'),(18,1,1,'B',8,NULL,'ACTIVE'),(19,1,1,'B',9,NULL,'ACTIVE'),(20,1,1,'B',10,NULL,'ACTIVE'),(21,1,2,'C',1,NULL,'ACTIVE'),(22,1,2,'C',2,NULL,'ACTIVE'),(23,1,2,'C',3,NULL,'ACTIVE'),(24,1,2,'C',4,NULL,'ACTIVE'),(25,1,2,'C',5,NULL,'ACTIVE'),(26,1,2,'C',6,NULL,'ACTIVE'),(27,1,2,'C',7,NULL,'ACTIVE'),(28,1,2,'C',8,NULL,'ACTIVE'),(29,1,2,'C',9,NULL,'ACTIVE'),(30,1,2,'C',10,NULL,'ACTIVE'),(31,1,2,'D',1,NULL,'ACTIVE'),(32,1,2,'D',2,NULL,'ACTIVE'),(33,1,2,'D',3,NULL,'ACTIVE'),(34,1,2,'D',4,NULL,'ACTIVE'),(35,1,2,'D',5,NULL,'ACTIVE'),(36,1,2,'D',6,NULL,'ACTIVE'),(37,1,2,'D',7,NULL,'ACTIVE'),(38,1,2,'D',8,NULL,'ACTIVE'),(39,1,2,'D',9,NULL,'ACTIVE'),(40,1,2,'D',10,NULL,'ACTIVE'),(41,1,2,'E',1,NULL,'ACTIVE'),(42,1,2,'E',2,NULL,'ACTIVE'),(43,1,2,'E',3,NULL,'ACTIVE'),(44,1,2,'E',4,NULL,'ACTIVE'),(45,1,2,'E',5,NULL,'ACTIVE'),(46,1,2,'E',6,NULL,'ACTIVE'),(47,1,2,'E',7,NULL,'ACTIVE'),(48,1,2,'E',8,NULL,'ACTIVE'),(49,1,2,'E',9,NULL,'ACTIVE'),(50,1,2,'E',10,NULL,'ACTIVE'),(51,1,3,'F',1,'F1-F2','ACTIVE'),(52,1,3,'F',2,'F1-F2','ACTIVE'),(53,1,3,'F',3,'F3-F4','ACTIVE'),(54,1,3,'F',4,'F3-F4','ACTIVE'),(55,1,3,'F',5,'F5-F6','ACTIVE'),(56,1,3,'F',6,'F5-F6','ACTIVE'),(57,1,3,'F',7,'F7-F8','ACTIVE'),(58,1,3,'F',8,'F7-F8','ACTIVE'),(59,1,3,'F',9,'F9-F10','ACTIVE'),(60,1,3,'F',10,'F9-F10','ACTIVE'),(61,2,7,'A',1,NULL,'ACTIVE'),(62,2,4,'A',2,NULL,'ACTIVE'),(63,2,4,'A',3,NULL,'ACTIVE'),(64,2,4,'A',4,NULL,'ACTIVE'),(65,2,4,'A',5,NULL,'ACTIVE'),(66,2,4,'A',6,NULL,'ACTIVE'),(67,2,4,'A',7,NULL,'ACTIVE'),(68,2,4,'A',8,NULL,'ACTIVE'),(69,2,4,'A',9,NULL,'ACTIVE'),(70,2,7,'A',10,NULL,'ACTIVE'),(71,2,4,'B',1,NULL,'ACTIVE'),(72,2,4,'B',2,NULL,'ACTIVE'),(73,2,4,'B',3,NULL,'ACTIVE'),(74,2,4,'B',4,NULL,'ACTIVE'),(75,2,4,'B',5,NULL,'ACTIVE'),(76,2,4,'B',6,NULL,'ACTIVE'),(77,2,4,'B',7,NULL,'ACTIVE'),(78,2,4,'B',8,NULL,'ACTIVE'),(79,2,4,'B',9,NULL,'ACTIVE'),(80,2,4,'B',10,NULL,'ACTIVE'),(81,2,4,'C',1,NULL,'ACTIVE'),(82,2,4,'C',2,NULL,'ACTIVE'),(83,2,4,'C',3,NULL,'ACTIVE'),(84,2,4,'C',4,NULL,'ACTIVE'),(85,2,4,'C',5,NULL,'ACTIVE'),(86,2,4,'C',6,NULL,'ACTIVE'),(87,2,4,'C',7,NULL,'ACTIVE'),(88,2,4,'C',8,NULL,'ACTIVE'),(89,2,4,'C',9,NULL,'ACTIVE'),(90,2,4,'C',10,NULL,'ACTIVE'),(91,2,4,'D',1,NULL,'ACTIVE'),(92,2,4,'D',2,NULL,'ACTIVE'),(93,2,4,'D',3,NULL,'ACTIVE'),(94,2,4,'D',4,NULL,'ACTIVE'),(95,2,4,'D',5,NULL,'ACTIVE'),(96,2,4,'D',6,NULL,'ACTIVE'),(97,2,4,'D',7,NULL,'ACTIVE'),(98,2,4,'D',8,NULL,'ACTIVE'),(99,2,4,'D',9,NULL,'ACTIVE'),(100,2,4,'D',10,NULL,'ACTIVE'),(101,2,4,'E',1,NULL,'ACTIVE'),(102,2,4,'E',2,NULL,'ACTIVE'),(103,2,4,'E',3,NULL,'ACTIVE'),(104,2,4,'E',4,NULL,'ACTIVE'),(105,2,4,'E',5,NULL,'ACTIVE'),(106,2,4,'E',6,NULL,'ACTIVE'),(107,2,4,'E',7,NULL,'ACTIVE'),(108,2,4,'E',8,NULL,'ACTIVE'),(109,2,4,'E',9,NULL,'ACTIVE'),(110,2,4,'E',10,NULL,'ACTIVE'),(111,2,4,'F',1,NULL,'ACTIVE'),(112,2,4,'F',2,NULL,'ACTIVE'),(113,2,4,'F',3,NULL,'ACTIVE'),(114,2,4,'F',4,NULL,'ACTIVE'),(115,2,4,'F',5,NULL,'ACTIVE'),(116,2,4,'F',6,NULL,'ACTIVE'),(117,2,4,'F',7,NULL,'ACTIVE'),(118,2,4,'F',8,NULL,'ACTIVE'),(119,2,4,'F',9,NULL,'ACTIVE'),(120,2,4,'F',10,NULL,'ACTIVE'),(121,3,5,'A',1,NULL,'ACTIVE'),(122,3,5,'A',2,NULL,'ACTIVE'),(123,3,5,'A',3,NULL,'ACTIVE'),(124,3,5,'A',4,NULL,'ACTIVE'),(125,3,5,'A',5,NULL,'ACTIVE'),(126,3,5,'A',6,NULL,'ACTIVE'),(127,3,5,'A',7,NULL,'ACTIVE'),(128,3,5,'A',8,NULL,'ACTIVE'),(129,3,5,'A',9,NULL,'ACTIVE'),(130,3,5,'A',10,NULL,'ACTIVE'),(131,3,5,'B',1,NULL,'ACTIVE'),(132,3,5,'B',2,NULL,'ACTIVE'),(133,3,5,'B',3,NULL,'ACTIVE'),(134,3,5,'B',4,NULL,'ACTIVE'),(135,3,5,'B',5,NULL,'ACTIVE'),(136,3,5,'B',6,NULL,'ACTIVE'),(137,3,5,'B',7,NULL,'ACTIVE'),(138,3,5,'B',8,NULL,'ACTIVE'),(139,3,5,'B',9,NULL,'ACTIVE'),(140,3,5,'B',10,NULL,'ACTIVE'),(141,3,5,'C',1,NULL,'ACTIVE'),(142,3,5,'C',2,NULL,'ACTIVE'),(143,3,5,'C',3,NULL,'ACTIVE'),(144,3,5,'C',4,NULL,'ACTIVE'),(145,3,5,'C',5,NULL,'ACTIVE'),(146,3,5,'C',6,NULL,'ACTIVE'),(147,3,5,'C',7,NULL,'ACTIVE'),(148,3,5,'C',8,NULL,'ACTIVE'),(149,3,5,'C',9,NULL,'ACTIVE'),(150,3,5,'C',10,NULL,'ACTIVE'),(151,3,5,'D',1,NULL,'ACTIVE'),(152,3,5,'D',2,NULL,'ACTIVE'),(153,3,5,'D',3,NULL,'ACTIVE'),(154,3,5,'D',4,NULL,'ACTIVE'),(155,3,5,'D',5,NULL,'ACTIVE'),(156,3,5,'D',6,NULL,'ACTIVE'),(157,3,5,'D',7,NULL,'ACTIVE'),(158,3,5,'D',8,NULL,'ACTIVE'),(159,3,5,'D',9,NULL,'ACTIVE'),(160,3,5,'D',10,NULL,'ACTIVE'),(161,3,5,'E',1,NULL,'ACTIVE'),(162,3,5,'E',2,NULL,'ACTIVE'),(163,3,5,'E',3,NULL,'ACTIVE'),(164,3,5,'E',4,NULL,'ACTIVE'),(165,3,5,'E',5,NULL,'ACTIVE'),(166,3,5,'E',6,NULL,'ACTIVE'),(167,3,5,'E',7,NULL,'ACTIVE'),(168,3,5,'E',8,NULL,'ACTIVE'),(169,3,5,'E',9,NULL,'ACTIVE'),(170,3,5,'E',10,NULL,'ACTIVE'),(171,3,5,'F',1,NULL,'ACTIVE'),(172,3,5,'F',2,NULL,'ACTIVE'),(173,3,5,'F',3,NULL,'ACTIVE'),(174,3,5,'F',4,NULL,'ACTIVE'),(175,3,5,'F',5,NULL,'ACTIVE'),(176,3,5,'F',6,NULL,'ACTIVE'),(177,3,5,'F',7,NULL,'ACTIVE'),(178,3,5,'F',8,NULL,'ACTIVE'),(179,3,5,'F',9,NULL,'ACTIVE'),(180,3,5,'F',10,NULL,'ACTIVE'),(181,4,7,'A',1,NULL,'ACTIVE'),(182,4,7,'A',2,NULL,'ACTIVE'),(183,4,6,'A',3,NULL,'ACTIVE'),(184,4,6,'A',4,NULL,'ACTIVE'),(185,4,6,'A',5,NULL,'ACTIVE'),(186,4,6,'A',6,NULL,'ACTIVE'),(187,4,6,'A',7,NULL,'ACTIVE'),(188,4,6,'A',8,NULL,'ACTIVE'),(189,4,6,'A',9,NULL,'ACTIVE'),(190,4,6,'A',10,NULL,'ACTIVE'),(191,4,6,'B',1,NULL,'ACTIVE'),(192,4,6,'B',2,NULL,'ACTIVE'),(193,4,6,'B',3,NULL,'ACTIVE'),(194,4,6,'B',4,NULL,'ACTIVE'),(195,4,6,'B',5,NULL,'ACTIVE'),(196,4,6,'B',6,NULL,'ACTIVE'),(197,4,6,'B',7,NULL,'ACTIVE'),(198,4,6,'B',8,NULL,'ACTIVE'),(199,4,6,'B',9,NULL,'ACTIVE'),(200,4,6,'B',10,NULL,'ACTIVE'),(201,4,6,'C',1,NULL,'ACTIVE'),(202,4,6,'C',2,NULL,'ACTIVE'),(203,4,6,'C',3,NULL,'ACTIVE'),(204,4,6,'C',4,NULL,'ACTIVE'),(205,4,6,'C',5,NULL,'ACTIVE'),(206,4,6,'C',6,NULL,'ACTIVE'),(207,4,6,'C',7,NULL,'ACTIVE'),(208,4,6,'C',8,NULL,'ACTIVE'),(209,4,6,'C',9,NULL,'ACTIVE'),(210,4,6,'C',10,NULL,'ACTIVE'),(211,4,6,'D',1,NULL,'ACTIVE'),(212,4,6,'D',2,NULL,'ACTIVE'),(213,4,6,'D',3,NULL,'ACTIVE'),(214,4,6,'D',4,NULL,'ACTIVE'),(215,4,6,'D',5,NULL,'ACTIVE'),(216,4,6,'D',6,NULL,'ACTIVE'),(217,4,6,'D',7,NULL,'ACTIVE'),(218,4,6,'D',8,NULL,'ACTIVE'),(219,4,6,'D',9,NULL,'ACTIVE'),(220,4,6,'D',10,NULL,'ACTIVE'),(221,4,6,'E',1,NULL,'ACTIVE'),(222,4,6,'E',2,NULL,'ACTIVE'),(223,4,6,'E',3,NULL,'ACTIVE'),(224,4,6,'E',4,NULL,'ACTIVE'),(225,4,6,'E',5,NULL,'ACTIVE'),(226,4,6,'E',6,NULL,'ACTIVE'),(227,4,6,'E',7,NULL,'ACTIVE'),(228,4,6,'E',8,NULL,'ACTIVE'),(229,4,6,'E',9,NULL,'ACTIVE'),(230,4,6,'E',10,NULL,'ACTIVE'),(231,4,6,'F',1,NULL,'ACTIVE'),(232,4,6,'F',2,NULL,'ACTIVE'),(233,4,6,'F',3,NULL,'ACTIVE'),(234,4,6,'F',4,NULL,'ACTIVE'),(235,4,6,'F',5,NULL,'ACTIVE'),(236,4,6,'F',6,NULL,'ACTIVE'),(237,4,6,'F',7,NULL,'ACTIVE'),(238,4,6,'F',8,NULL,'ACTIVE'),(239,4,6,'F',9,NULL,'ACTIVE'),(240,4,6,'F',10,NULL,'ACTIVE'),(241,5,7,'A',1,NULL,'ACTIVE'),(242,5,7,'A',2,NULL,'ACTIVE'),(243,5,1,'A',3,NULL,'ACTIVE'),(244,5,1,'A',4,NULL,'ACTIVE'),(245,5,1,'A',5,NULL,'ACTIVE'),(246,5,1,'A',6,NULL,'ACTIVE'),(247,5,1,'A',7,NULL,'ACTIVE'),(248,5,1,'A',8,NULL,'ACTIVE'),(249,5,1,'A',9,NULL,'ACTIVE'),(250,5,1,'A',10,NULL,'ACTIVE'),(251,5,1,'B',1,NULL,'ACTIVE'),(252,5,1,'B',2,NULL,'ACTIVE'),(253,5,1,'B',3,NULL,'ACTIVE'),(254,5,1,'B',4,NULL,'ACTIVE'),(255,5,1,'B',5,NULL,'ACTIVE'),(256,5,1,'B',6,NULL,'ACTIVE'),(257,5,1,'B',7,NULL,'ACTIVE'),(258,5,1,'B',8,NULL,'ACTIVE'),(259,5,1,'B',9,NULL,'ACTIVE'),(260,5,1,'B',10,NULL,'ACTIVE'),(261,5,2,'C',1,NULL,'ACTIVE'),(262,5,2,'C',2,NULL,'ACTIVE'),(263,5,2,'C',3,NULL,'ACTIVE'),(264,5,2,'C',4,NULL,'ACTIVE'),(265,5,2,'C',5,NULL,'ACTIVE'),(266,5,2,'C',6,NULL,'ACTIVE'),(267,5,2,'C',7,NULL,'ACTIVE'),(268,5,2,'C',8,NULL,'ACTIVE'),(269,5,2,'C',9,NULL,'ACTIVE'),(270,5,2,'C',10,NULL,'ACTIVE'),(271,5,2,'D',1,NULL,'ACTIVE'),(272,5,2,'D',2,NULL,'ACTIVE'),(273,5,2,'D',3,NULL,'ACTIVE'),(274,5,2,'D',4,NULL,'ACTIVE'),(275,5,2,'D',5,NULL,'ACTIVE'),(276,5,2,'D',6,NULL,'ACTIVE'),(277,5,2,'D',7,NULL,'ACTIVE'),(278,5,2,'D',8,NULL,'ACTIVE'),(279,5,2,'D',9,NULL,'ACTIVE'),(280,5,2,'D',10,NULL,'ACTIVE'),(281,5,2,'E',1,NULL,'ACTIVE'),(282,5,2,'E',2,NULL,'ACTIVE'),(283,5,2,'E',3,NULL,'ACTIVE'),(284,5,2,'E',4,NULL,'ACTIVE'),(285,5,2,'E',5,NULL,'ACTIVE'),(286,5,2,'E',6,NULL,'ACTIVE'),(287,5,2,'E',7,NULL,'ACTIVE'),(288,5,2,'E',8,NULL,'ACTIVE'),(289,5,2,'E',9,NULL,'ACTIVE'),(290,5,2,'E',10,NULL,'ACTIVE'),(291,5,3,'F',1,'F1-F2','ACTIVE'),(292,5,3,'F',2,'F1-F2','ACTIVE'),(293,5,3,'F',3,'F3-F4','ACTIVE'),(294,5,3,'F',4,'F3-F4','ACTIVE'),(295,5,3,'F',5,'F5-F6','ACTIVE'),(296,5,3,'F',6,'F5-F6','ACTIVE'),(297,5,3,'F',7,'F7-F8','ACTIVE'),(298,5,3,'F',8,'F7-F8','ACTIVE'),(299,5,3,'F',9,'F9-F10','ACTIVE'),(300,5,3,'F',10,'F9-F10','ACTIVE'),(301,6,7,'A',1,NULL,'ACTIVE'),(302,6,4,'A',2,NULL,'ACTIVE'),(303,6,4,'A',3,NULL,'ACTIVE'),(304,6,4,'A',4,NULL,'ACTIVE'),(305,6,4,'A',5,NULL,'ACTIVE'),(306,6,4,'A',6,NULL,'ACTIVE'),(307,6,4,'A',7,NULL,'ACTIVE'),(308,6,4,'A',8,NULL,'ACTIVE'),(309,6,4,'A',9,NULL,'ACTIVE'),(310,6,7,'A',10,NULL,'ACTIVE'),(311,6,4,'B',1,NULL,'ACTIVE'),(312,6,4,'B',2,NULL,'ACTIVE'),(313,6,4,'B',3,NULL,'ACTIVE'),(314,6,4,'B',4,NULL,'ACTIVE'),(315,6,4,'B',5,NULL,'ACTIVE'),(316,6,4,'B',6,NULL,'ACTIVE'),(317,6,4,'B',7,NULL,'ACTIVE'),(318,6,4,'B',8,NULL,'ACTIVE'),(319,6,4,'B',9,NULL,'ACTIVE'),(320,6,4,'B',10,NULL,'ACTIVE'),(321,6,4,'C',1,NULL,'ACTIVE'),(322,6,4,'C',2,NULL,'ACTIVE'),(323,6,4,'C',3,NULL,'ACTIVE'),(324,6,4,'C',4,NULL,'ACTIVE'),(325,6,4,'C',5,NULL,'ACTIVE'),(326,6,4,'C',6,NULL,'ACTIVE'),(327,6,4,'C',7,NULL,'ACTIVE'),(328,6,4,'C',8,NULL,'ACTIVE'),(329,6,4,'C',9,NULL,'ACTIVE'),(330,6,4,'C',10,NULL,'ACTIVE'),(331,6,4,'D',1,NULL,'ACTIVE'),(332,6,4,'D',2,NULL,'ACTIVE'),(333,6,4,'D',3,NULL,'ACTIVE'),(334,6,4,'D',4,NULL,'ACTIVE'),(335,6,4,'D',5,NULL,'ACTIVE'),(336,6,4,'D',6,NULL,'ACTIVE'),(337,6,4,'D',7,NULL,'ACTIVE'),(338,6,4,'D',8,NULL,'ACTIVE'),(339,6,4,'D',9,NULL,'ACTIVE'),(340,6,4,'D',10,NULL,'ACTIVE'),(341,6,4,'E',1,NULL,'ACTIVE'),(342,6,4,'E',2,NULL,'ACTIVE'),(343,6,4,'E',3,NULL,'ACTIVE'),(344,6,4,'E',4,NULL,'ACTIVE'),(345,6,4,'E',5,NULL,'ACTIVE'),(346,6,4,'E',6,NULL,'ACTIVE'),(347,6,4,'E',7,NULL,'ACTIVE'),(348,6,4,'E',8,NULL,'ACTIVE'),(349,6,4,'E',9,NULL,'ACTIVE'),(350,6,4,'E',10,NULL,'ACTIVE'),(351,6,4,'F',1,NULL,'ACTIVE'),(352,6,4,'F',2,NULL,'ACTIVE'),(353,6,4,'F',3,NULL,'ACTIVE'),(354,6,4,'F',4,NULL,'ACTIVE'),(355,6,4,'F',5,NULL,'ACTIVE'),(356,6,4,'F',6,NULL,'ACTIVE'),(357,6,4,'F',7,NULL,'ACTIVE'),(358,6,4,'F',8,NULL,'ACTIVE'),(359,6,4,'F',9,NULL,'ACTIVE'),(360,6,4,'F',10,NULL,'ACTIVE'),(512,6,3,'G',1,'G1-G2','ACTIVE'),(513,2,3,'G',1,'G1-G2','ACTIVE'),(514,6,3,'G',2,'G1-G2','ACTIVE'),(515,2,3,'G',2,'G1-G2','ACTIVE'),(516,6,3,'G',3,'G3-G4','ACTIVE'),(517,2,3,'G',3,'G3-G4','ACTIVE'),(518,6,3,'G',4,'G3-G4','ACTIVE'),(519,2,3,'G',4,'G3-G4','ACTIVE'),(520,6,3,'G',5,'G5-G6','ACTIVE'),(521,2,3,'G',5,'G5-G6','ACTIVE'),(522,6,3,'G',6,'G5-G6','ACTIVE'),(523,2,3,'G',6,'G5-G6','ACTIVE'),(524,6,3,'G',7,'G7-G8','ACTIVE'),(525,2,3,'G',7,'G7-G8','ACTIVE'),(526,6,3,'G',8,'G7-G8','ACTIVE'),(527,2,3,'G',8,'G7-G8','ACTIVE'),(528,6,3,'G',9,'G9-G10','ACTIVE'),(529,2,3,'G',9,'G9-G10','ACTIVE'),(530,6,3,'G',10,'G9-G10','ACTIVE'),(531,2,3,'G',10,'G9-G10','ACTIVE'),(543,7,1,'A',10,NULL,'ACTIVE'),(544,7,1,'B',10,NULL,'ACTIVE'),(545,7,2,'C',10,NULL,'ACTIVE'),(546,7,2,'D',10,NULL,'ACTIVE'),(547,7,2,'E',10,NULL,'ACTIVE'),(548,7,3,'F',10,'F9-F10','ACTIVE'),(549,7,1,'A',9,NULL,'ACTIVE'),(550,7,1,'B',9,NULL,'ACTIVE'),(551,7,2,'C',9,NULL,'ACTIVE'),(552,7,2,'D',9,NULL,'ACTIVE'),(553,7,2,'E',9,NULL,'ACTIVE'),(554,7,3,'F',9,'F9-F10','ACTIVE'),(555,7,1,'A',8,NULL,'ACTIVE'),(556,7,1,'B',8,NULL,'ACTIVE'),(557,7,2,'C',8,NULL,'ACTIVE'),(558,7,2,'D',8,NULL,'ACTIVE'),(559,7,2,'E',8,NULL,'ACTIVE'),(560,7,3,'F',8,'F7-F8','ACTIVE'),(561,7,1,'A',7,NULL,'ACTIVE'),(562,7,1,'B',7,NULL,'ACTIVE'),(563,7,2,'C',7,NULL,'ACTIVE'),(564,7,2,'D',7,NULL,'ACTIVE'),(565,7,2,'E',7,NULL,'ACTIVE'),(566,7,3,'F',7,'F7-F8','ACTIVE'),(567,7,1,'A',6,NULL,'ACTIVE'),(568,7,1,'B',6,NULL,'ACTIVE'),(569,7,2,'C',6,NULL,'ACTIVE'),(570,7,2,'D',6,NULL,'ACTIVE'),(571,7,2,'E',6,NULL,'ACTIVE'),(572,7,3,'F',6,'F5-F6','ACTIVE'),(573,7,1,'A',5,NULL,'ACTIVE'),(574,7,1,'B',5,NULL,'ACTIVE'),(575,7,2,'C',5,NULL,'ACTIVE'),(576,7,2,'D',5,NULL,'ACTIVE'),(577,7,2,'E',5,NULL,'ACTIVE'),(578,7,3,'F',5,'F5-F6','ACTIVE'),(579,7,1,'A',4,NULL,'ACTIVE'),(580,7,1,'B',4,NULL,'ACTIVE'),(581,7,2,'C',4,NULL,'ACTIVE'),(582,7,2,'D',4,NULL,'ACTIVE'),(583,7,2,'E',4,NULL,'ACTIVE'),(584,7,3,'F',4,'F3-F4','ACTIVE'),(585,7,1,'A',3,NULL,'ACTIVE'),(586,7,1,'B',3,NULL,'ACTIVE'),(587,7,2,'C',3,NULL,'ACTIVE'),(588,7,2,'D',3,NULL,'ACTIVE'),(589,7,2,'E',3,NULL,'ACTIVE'),(590,7,3,'F',3,'F3-F4','ACTIVE'),(591,7,7,'A',2,NULL,'ACTIVE'),(592,7,1,'B',2,NULL,'ACTIVE'),(593,7,2,'C',2,NULL,'ACTIVE'),(594,7,2,'D',2,NULL,'ACTIVE'),(595,7,2,'E',2,NULL,'ACTIVE'),(596,7,3,'F',2,'F1-F2','ACTIVE'),(597,7,7,'A',1,NULL,'ACTIVE'),(598,7,1,'B',1,NULL,'ACTIVE'),(599,7,2,'C',1,NULL,'ACTIVE'),(600,7,2,'D',1,NULL,'ACTIVE'),(601,7,2,'E',1,NULL,'ACTIVE'),(602,7,3,'F',1,'F1-F2','ACTIVE'),(603,8,1,'A',10,NULL,'ACTIVE'),(604,8,1,'B',10,NULL,'ACTIVE'),(605,8,2,'C',10,NULL,'ACTIVE'),(606,8,2,'D',10,NULL,'ACTIVE'),(607,8,2,'E',10,NULL,'ACTIVE'),(608,8,3,'F',10,'F9-F10','ACTIVE'),(609,8,1,'A',9,NULL,'ACTIVE'),(610,8,1,'B',9,NULL,'ACTIVE'),(611,8,2,'C',9,NULL,'ACTIVE'),(612,8,2,'D',9,NULL,'ACTIVE'),(613,8,2,'E',9,NULL,'ACTIVE'),(614,8,3,'F',9,'F9-F10','ACTIVE'),(615,8,1,'A',8,NULL,'ACTIVE'),(616,8,1,'B',8,NULL,'ACTIVE'),(617,8,2,'C',8,NULL,'ACTIVE'),(618,8,2,'D',8,NULL,'ACTIVE'),(619,8,2,'E',8,NULL,'ACTIVE'),(620,8,3,'F',8,'F7-F8','ACTIVE'),(621,8,1,'A',7,NULL,'ACTIVE'),(622,8,1,'B',7,NULL,'ACTIVE'),(623,8,2,'C',7,NULL,'ACTIVE'),(624,8,2,'D',7,NULL,'ACTIVE'),(625,8,2,'E',7,NULL,'ACTIVE'),(626,8,3,'F',7,'F7-F8','ACTIVE'),(627,8,1,'A',6,NULL,'ACTIVE'),(628,8,1,'B',6,NULL,'ACTIVE'),(629,8,2,'C',6,NULL,'ACTIVE'),(630,8,2,'D',6,NULL,'ACTIVE'),(631,8,2,'E',6,NULL,'ACTIVE'),(632,8,3,'F',6,'F5-F6','ACTIVE'),(633,8,1,'A',5,NULL,'ACTIVE'),(634,8,1,'B',5,NULL,'ACTIVE'),(635,8,2,'C',5,NULL,'ACTIVE'),(636,8,2,'D',5,NULL,'ACTIVE'),(637,8,2,'E',5,NULL,'ACTIVE'),(638,8,3,'F',5,'F5-F6','ACTIVE'),(639,8,1,'A',4,NULL,'ACTIVE'),(640,8,1,'B',4,NULL,'ACTIVE'),(641,8,2,'C',4,NULL,'ACTIVE'),(642,8,2,'D',4,NULL,'ACTIVE'),(643,8,2,'E',4,NULL,'ACTIVE'),(644,8,3,'F',4,'F3-F4','ACTIVE'),(645,8,1,'A',3,NULL,'ACTIVE'),(646,8,1,'B',3,NULL,'ACTIVE'),(647,8,2,'C',3,NULL,'ACTIVE'),(648,8,2,'D',3,NULL,'ACTIVE'),(649,8,2,'E',3,NULL,'ACTIVE'),(650,8,3,'F',3,'F3-F4','ACTIVE'),(651,8,7,'A',2,NULL,'ACTIVE'),(652,8,1,'B',2,NULL,'ACTIVE'),(653,8,2,'C',2,NULL,'ACTIVE'),(654,8,2,'D',2,NULL,'ACTIVE'),(655,8,2,'E',2,NULL,'ACTIVE'),(656,8,3,'F',2,'F1-F2','ACTIVE'),(657,8,7,'A',1,NULL,'ACTIVE'),(658,8,1,'B',1,NULL,'ACTIVE'),(659,8,2,'C',1,NULL,'ACTIVE'),(660,8,2,'D',1,NULL,'ACTIVE'),(661,8,2,'E',1,NULL,'ACTIVE'),(662,8,3,'F',1,'F1-F2','ACTIVE'),(663,9,1,'A',10,NULL,'ACTIVE'),(664,9,1,'B',10,NULL,'ACTIVE'),(665,9,2,'C',10,NULL,'ACTIVE'),(666,9,2,'D',10,NULL,'ACTIVE'),(667,9,2,'E',10,NULL,'ACTIVE'),(668,9,3,'F',10,'F9-F10','ACTIVE'),(669,9,1,'A',9,NULL,'ACTIVE'),(670,9,1,'B',9,NULL,'ACTIVE'),(671,9,2,'C',9,NULL,'ACTIVE'),(672,9,2,'D',9,NULL,'ACTIVE'),(673,9,2,'E',9,NULL,'ACTIVE'),(674,9,3,'F',9,'F9-F10','ACTIVE'),(675,9,1,'A',8,NULL,'ACTIVE'),(676,9,1,'B',8,NULL,'ACTIVE'),(677,9,2,'C',8,NULL,'ACTIVE'),(678,9,2,'D',8,NULL,'ACTIVE'),(679,9,2,'E',8,NULL,'ACTIVE'),(680,9,3,'F',8,'F7-F8','ACTIVE'),(681,9,1,'A',7,NULL,'ACTIVE'),(682,9,1,'B',7,NULL,'ACTIVE'),(683,9,2,'C',7,NULL,'ACTIVE'),(684,9,2,'D',7,NULL,'ACTIVE'),(685,9,2,'E',7,NULL,'ACTIVE'),(686,9,3,'F',7,'F7-F8','ACTIVE'),(687,9,1,'A',6,NULL,'ACTIVE'),(688,9,1,'B',6,NULL,'ACTIVE'),(689,9,2,'C',6,NULL,'ACTIVE'),(690,9,2,'D',6,NULL,'ACTIVE'),(691,9,2,'E',6,NULL,'ACTIVE'),(692,9,3,'F',6,'F5-F6','ACTIVE'),(693,9,1,'A',5,NULL,'ACTIVE'),(694,9,1,'B',5,NULL,'ACTIVE'),(695,9,2,'C',5,NULL,'ACTIVE'),(696,9,2,'D',5,NULL,'ACTIVE'),(697,9,2,'E',5,NULL,'ACTIVE'),(698,9,3,'F',5,'F5-F6','ACTIVE'),(699,9,1,'A',4,NULL,'ACTIVE'),(700,9,1,'B',4,NULL,'ACTIVE'),(701,9,2,'C',4,NULL,'ACTIVE'),(702,9,2,'D',4,NULL,'ACTIVE'),(703,9,2,'E',4,NULL,'ACTIVE'),(704,9,3,'F',4,'F3-F4','ACTIVE'),(705,9,1,'A',3,NULL,'ACTIVE'),(706,9,1,'B',3,NULL,'ACTIVE'),(707,9,2,'C',3,NULL,'ACTIVE'),(708,9,2,'D',3,NULL,'ACTIVE'),(709,9,2,'E',3,NULL,'ACTIVE'),(710,9,3,'F',3,'F3-F4','ACTIVE'),(711,9,7,'A',2,NULL,'ACTIVE'),(712,9,1,'B',2,NULL,'ACTIVE'),(713,9,2,'C',2,NULL,'ACTIVE'),(714,9,2,'D',2,NULL,'ACTIVE'),(715,9,2,'E',2,NULL,'ACTIVE'),(716,9,3,'F',2,'F1-F2','ACTIVE'),(717,9,7,'A',1,NULL,'ACTIVE'),(718,9,1,'B',1,NULL,'ACTIVE'),(719,9,2,'C',1,NULL,'ACTIVE'),(720,9,2,'D',1,NULL,'ACTIVE'),(721,9,2,'E',1,NULL,'ACTIVE'),(722,9,3,'F',1,'F1-F2','ACTIVE'),(723,10,1,'A',10,NULL,'ACTIVE'),(724,10,1,'B',10,NULL,'ACTIVE'),(725,10,2,'C',10,NULL,'ACTIVE'),(726,10,2,'D',10,NULL,'ACTIVE'),(727,10,2,'E',10,NULL,'ACTIVE'),(728,10,3,'F',10,'F9-F10','ACTIVE'),(729,10,1,'A',9,NULL,'ACTIVE'),(730,10,1,'B',9,NULL,'ACTIVE'),(731,10,2,'C',9,NULL,'ACTIVE'),(732,10,2,'D',9,NULL,'ACTIVE'),(733,10,2,'E',9,NULL,'ACTIVE'),(734,10,3,'F',9,'F9-F10','ACTIVE'),(735,10,1,'A',8,NULL,'ACTIVE'),(736,10,1,'B',8,NULL,'ACTIVE'),(737,10,2,'C',8,NULL,'ACTIVE'),(738,10,2,'D',8,NULL,'ACTIVE'),(739,10,2,'E',8,NULL,'ACTIVE'),(740,10,3,'F',8,'F7-F8','ACTIVE'),(741,10,1,'A',7,NULL,'ACTIVE'),(742,10,1,'B',7,NULL,'ACTIVE'),(743,10,2,'C',7,NULL,'ACTIVE'),(744,10,2,'D',7,NULL,'ACTIVE'),(745,10,2,'E',7,NULL,'ACTIVE'),(746,10,3,'F',7,'F7-F8','ACTIVE'),(747,10,1,'A',6,NULL,'ACTIVE'),(748,10,1,'B',6,NULL,'ACTIVE'),(749,10,2,'C',6,NULL,'ACTIVE'),(750,10,2,'D',6,NULL,'ACTIVE'),(751,10,2,'E',6,NULL,'ACTIVE'),(752,10,3,'F',6,'F5-F6','ACTIVE'),(753,10,1,'A',5,NULL,'ACTIVE'),(754,10,1,'B',5,NULL,'ACTIVE'),(755,10,2,'C',5,NULL,'ACTIVE'),(756,10,2,'D',5,NULL,'ACTIVE'),(757,10,2,'E',5,NULL,'ACTIVE'),(758,10,3,'F',5,'F5-F6','ACTIVE'),(759,10,1,'A',4,NULL,'ACTIVE'),(760,10,1,'B',4,NULL,'ACTIVE'),(761,10,2,'C',4,NULL,'ACTIVE'),(762,10,2,'D',4,NULL,'ACTIVE'),(763,10,2,'E',4,NULL,'ACTIVE'),(764,10,3,'F',4,'F3-F4','ACTIVE'),(765,10,1,'A',3,NULL,'ACTIVE'),(766,10,1,'B',3,NULL,'ACTIVE'),(767,10,2,'C',3,NULL,'ACTIVE'),(768,10,2,'D',3,NULL,'ACTIVE'),(769,10,2,'E',3,NULL,'ACTIVE'),(770,10,3,'F',3,'F3-F4','ACTIVE'),(771,10,7,'A',2,NULL,'ACTIVE'),(772,10,1,'B',2,NULL,'ACTIVE'),(773,10,2,'C',2,NULL,'ACTIVE'),(774,10,2,'D',2,NULL,'ACTIVE'),(775,10,2,'E',2,NULL,'ACTIVE'),(776,10,3,'F',2,'F1-F2','ACTIVE'),(777,10,7,'A',1,NULL,'ACTIVE'),(778,10,1,'B',1,NULL,'ACTIVE'),(779,10,2,'C',1,NULL,'ACTIVE'),(780,10,2,'D',1,NULL,'ACTIVE'),(781,10,2,'E',1,NULL,'ACTIVE'),(782,10,3,'F',1,'F1-F2','ACTIVE'),(783,11,1,'A',10,NULL,'ACTIVE'),(784,11,1,'B',10,NULL,'ACTIVE'),(785,11,2,'C',10,NULL,'ACTIVE'),(786,11,2,'D',10,NULL,'ACTIVE'),(787,11,2,'E',10,NULL,'ACTIVE'),(788,11,3,'F',10,'F9-F10','ACTIVE'),(789,11,1,'A',9,NULL,'ACTIVE'),(790,11,1,'B',9,NULL,'ACTIVE'),(791,11,2,'C',9,NULL,'ACTIVE'),(792,11,2,'D',9,NULL,'ACTIVE'),(793,11,2,'E',9,NULL,'ACTIVE'),(794,11,3,'F',9,'F9-F10','ACTIVE'),(795,11,1,'A',8,NULL,'ACTIVE'),(796,11,1,'B',8,NULL,'ACTIVE'),(797,11,2,'C',8,NULL,'ACTIVE'),(798,11,2,'D',8,NULL,'ACTIVE'),(799,11,2,'E',8,NULL,'ACTIVE'),(800,11,3,'F',8,'F7-F8','ACTIVE'),(801,11,1,'A',7,NULL,'ACTIVE'),(802,11,1,'B',7,NULL,'ACTIVE'),(803,11,2,'C',7,NULL,'ACTIVE'),(804,11,2,'D',7,NULL,'ACTIVE'),(805,11,2,'E',7,NULL,'ACTIVE'),(806,11,3,'F',7,'F7-F8','ACTIVE'),(807,11,1,'A',6,NULL,'ACTIVE'),(808,11,1,'B',6,NULL,'ACTIVE'),(809,11,2,'C',6,NULL,'ACTIVE'),(810,11,2,'D',6,NULL,'ACTIVE'),(811,11,2,'E',6,NULL,'ACTIVE'),(812,11,3,'F',6,'F5-F6','ACTIVE'),(813,11,1,'A',5,NULL,'ACTIVE'),(814,11,1,'B',5,NULL,'ACTIVE'),(815,11,2,'C',5,NULL,'ACTIVE'),(816,11,2,'D',5,NULL,'ACTIVE'),(817,11,2,'E',5,NULL,'ACTIVE'),(818,11,3,'F',5,'F5-F6','ACTIVE'),(819,11,1,'A',4,NULL,'ACTIVE'),(820,11,1,'B',4,NULL,'ACTIVE'),(821,11,2,'C',4,NULL,'ACTIVE'),(822,11,2,'D',4,NULL,'ACTIVE'),(823,11,2,'E',4,NULL,'ACTIVE'),(824,11,3,'F',4,'F3-F4','ACTIVE'),(825,11,1,'A',3,NULL,'ACTIVE'),(826,11,1,'B',3,NULL,'ACTIVE'),(827,11,2,'C',3,NULL,'ACTIVE'),(828,11,2,'D',3,NULL,'ACTIVE'),(829,11,2,'E',3,NULL,'ACTIVE'),(830,11,3,'F',3,'F3-F4','ACTIVE'),(831,11,7,'A',2,NULL,'ACTIVE'),(832,11,1,'B',2,NULL,'ACTIVE'),(833,11,2,'C',2,NULL,'ACTIVE'),(834,11,2,'D',2,NULL,'ACTIVE'),(835,11,2,'E',2,NULL,'ACTIVE'),(836,11,3,'F',2,'F1-F2','ACTIVE'),(837,11,7,'A',1,NULL,'ACTIVE'),(838,11,1,'B',1,NULL,'ACTIVE'),(839,11,2,'C',1,NULL,'ACTIVE'),(840,11,2,'D',1,NULL,'ACTIVE'),(841,11,2,'E',1,NULL,'ACTIVE'),(842,11,3,'F',1,'F1-F2','ACTIVE'),(843,12,1,'A',10,NULL,'ACTIVE'),(844,12,1,'B',10,NULL,'ACTIVE'),(845,12,2,'C',10,NULL,'ACTIVE'),(846,12,2,'D',10,NULL,'ACTIVE'),(847,12,2,'E',10,NULL,'ACTIVE'),(848,12,3,'F',10,'F9-F10','ACTIVE'),(849,12,1,'A',9,NULL,'ACTIVE'),(850,12,1,'B',9,NULL,'ACTIVE'),(851,12,2,'C',9,NULL,'ACTIVE'),(852,12,2,'D',9,NULL,'ACTIVE'),(853,12,2,'E',9,NULL,'ACTIVE'),(854,12,3,'F',9,'F9-F10','ACTIVE'),(855,12,1,'A',8,NULL,'ACTIVE'),(856,12,1,'B',8,NULL,'ACTIVE'),(857,12,2,'C',8,NULL,'ACTIVE'),(858,12,2,'D',8,NULL,'ACTIVE'),(859,12,2,'E',8,NULL,'ACTIVE'),(860,12,3,'F',8,'F7-F8','ACTIVE'),(861,12,1,'A',7,NULL,'ACTIVE'),(862,12,1,'B',7,NULL,'ACTIVE'),(863,12,2,'C',7,NULL,'ACTIVE'),(864,12,2,'D',7,NULL,'ACTIVE'),(865,12,2,'E',7,NULL,'ACTIVE'),(866,12,3,'F',7,'F7-F8','ACTIVE'),(867,12,1,'A',6,NULL,'ACTIVE'),(868,12,1,'B',6,NULL,'ACTIVE'),(869,12,2,'C',6,NULL,'ACTIVE'),(870,12,2,'D',6,NULL,'ACTIVE'),(871,12,2,'E',6,NULL,'ACTIVE'),(872,12,3,'F',6,'F5-F6','ACTIVE'),(873,12,1,'A',5,NULL,'ACTIVE'),(874,12,1,'B',5,NULL,'ACTIVE'),(875,12,2,'C',5,NULL,'ACTIVE'),(876,12,2,'D',5,NULL,'ACTIVE'),(877,12,2,'E',5,NULL,'ACTIVE'),(878,12,3,'F',5,'F5-F6','ACTIVE'),(879,12,1,'A',4,NULL,'ACTIVE'),(880,12,1,'B',4,NULL,'ACTIVE'),(881,12,2,'C',4,NULL,'ACTIVE'),(882,12,2,'D',4,NULL,'ACTIVE'),(883,12,2,'E',4,NULL,'ACTIVE'),(884,12,3,'F',4,'F3-F4','ACTIVE'),(885,12,1,'A',3,NULL,'ACTIVE'),(886,12,1,'B',3,NULL,'ACTIVE'),(887,12,2,'C',3,NULL,'ACTIVE'),(888,12,2,'D',3,NULL,'ACTIVE'),(889,12,2,'E',3,NULL,'ACTIVE'),(890,12,3,'F',3,'F3-F4','ACTIVE'),(891,12,7,'A',2,NULL,'ACTIVE'),(892,12,1,'B',2,NULL,'ACTIVE'),(893,12,2,'C',2,NULL,'ACTIVE'),(894,12,2,'D',2,NULL,'ACTIVE'),(895,12,2,'E',2,NULL,'ACTIVE'),(896,12,3,'F',2,'F1-F2','ACTIVE'),(897,12,7,'A',1,NULL,'ACTIVE'),(898,12,1,'B',1,NULL,'ACTIVE'),(899,12,2,'C',1,NULL,'ACTIVE'),(900,12,2,'D',1,NULL,'ACTIVE'),(901,12,2,'E',1,NULL,'ACTIVE'),(902,12,3,'F',1,'F1-F2','ACTIVE');
/*!40000 ALTER TABLE `seats` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `showtime_seats`
--

DROP TABLE IF EXISTS `showtime_seats`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `showtime_seats` (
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
) ENGINE=InnoDB AUTO_INCREMENT=1564 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `showtime_seats`
--

LOCK TABLES `showtime_seats` WRITE;
/*!40000 ALTER TABLE `showtime_seats` DISABLE KEYS */;
INSERT INTO `showtime_seats` VALUES (1,50,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(2,49,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(3,1039,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(4,1038,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(5,1037,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(6,1036,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(7,34,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(8,33,25,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-16 20:16:37'),(9,1035,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(10,1034,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(11,1033,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(12,1032,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(13,1031,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(14,1030,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(15,18,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(16,17,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(17,1029,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(18,1028,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(19,1027,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(20,1026,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(21,1025,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(22,1024,25,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(23,50,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(24,49,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(25,1039,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(26,1038,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(27,1037,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(28,1036,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(29,34,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(30,33,26,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-16 20:16:37'),(31,1035,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(32,1034,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(33,1033,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(34,1032,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(35,1031,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(36,1030,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(37,18,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(38,17,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(39,1029,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(40,1028,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(41,1027,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(42,1026,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(43,1025,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(44,1024,26,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(45,50,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(46,49,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(47,1039,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(48,1038,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(49,1037,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(50,1036,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(51,34,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(52,33,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(53,1035,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(54,1034,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(55,1033,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(56,1032,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(57,1031,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(58,1030,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(59,18,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(60,17,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(61,1029,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(62,1028,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(63,1027,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(64,1026,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(65,1025,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(66,1024,35,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(67,50,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(68,49,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(69,1039,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(70,1038,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(71,1037,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(72,1036,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(73,34,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(74,33,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(75,1035,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(76,1034,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(77,1033,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(78,1032,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(79,1031,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(80,1030,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(81,18,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(82,17,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(83,1029,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(84,1028,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(85,1027,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(86,1026,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(87,1025,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(88,1024,36,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(89,159,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(90,1057,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(91,1056,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(92,1055,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(93,1054,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(94,1053,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(95,1052,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(96,151,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(97,1051,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(98,1050,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(99,1049,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(100,1048,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(101,143,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(102,1047,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(103,1046,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(104,1045,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(105,1044,85,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(106,159,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(107,1057,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(108,1056,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(109,1055,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(110,1054,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(111,1053,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(112,1052,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(113,151,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(114,1051,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(115,1050,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(116,1049,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(117,1048,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(118,143,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(119,1047,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(120,1046,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(121,1045,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(122,1044,86,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(123,159,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(124,1057,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(125,1056,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(126,1055,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(127,1054,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(128,1053,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(129,1052,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(130,151,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(131,1051,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(132,1050,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(133,1049,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(134,1048,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(135,143,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(136,1047,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(137,1046,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(138,1045,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(139,1044,95,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(140,159,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(141,1057,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(142,1056,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(143,1055,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(144,1054,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(145,1053,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(146,1052,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(147,151,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(148,1051,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(149,1050,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(150,1049,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(151,1048,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(152,143,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(153,1047,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(154,1046,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(155,1045,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(156,1044,96,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(157,226,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(158,1067,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(159,1066,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(160,218,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(161,1065,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(162,1064,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(163,1063,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(164,210,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(165,1062,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(166,1061,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(167,1060,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(168,202,145,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(169,226,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(170,1067,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(171,1066,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(172,218,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(173,1065,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(174,1064,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(175,1063,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(176,210,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(177,1062,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(178,1061,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(179,1060,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(180,202,146,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(181,226,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(182,1067,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(183,1066,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(184,218,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(185,1065,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(186,1064,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(187,1063,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(188,210,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(189,1062,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(190,1061,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(191,1060,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(192,202,155,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(193,226,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(194,1067,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(195,1066,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(196,218,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(197,1065,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(198,1064,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(199,1063,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(200,210,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(201,1062,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(202,1061,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(203,1060,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(204,202,156,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(205,293,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(206,1083,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(207,1084,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(208,1082,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(209,1081,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(210,1079,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(211,285,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(212,1080,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(213,1077,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(214,1078,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(215,1075,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(216,1076,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(217,277,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(218,1073,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(219,1074,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(220,1072,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(221,1071,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(222,1069,205,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(223,293,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(224,1083,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(225,1084,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(226,1082,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(227,1081,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(228,1079,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(229,285,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(230,1080,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(231,1077,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(232,1078,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(233,1075,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(234,1076,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(235,277,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(236,1073,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(237,1074,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(238,1072,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(239,1071,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(240,1069,206,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(241,293,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(242,1083,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(243,1084,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(244,1082,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(245,1081,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(246,1079,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(247,285,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(248,1080,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(249,1077,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(250,1078,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(251,1075,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(252,1076,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(253,277,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(254,1073,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(255,1074,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(256,1072,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(257,1071,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(258,1069,215,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(259,293,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(260,1083,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(261,1084,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(262,1082,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(263,1081,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(264,1079,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(265,285,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(266,1080,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(267,1077,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(268,1078,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(269,1075,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(270,1076,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(271,277,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(272,1073,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(273,1074,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(274,1072,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(275,1071,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(276,1069,216,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(277,384,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(278,385,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(279,1101,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(280,1102,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(281,1099,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(282,1100,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(283,1098,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(284,368,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(285,1097,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(286,369,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(287,1095,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(288,1096,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(289,1094,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(290,1093,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(291,352,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(292,353,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(293,1091,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(294,1092,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(295,1090,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(296,1089,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(297,337,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(298,336,265,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(299,384,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(300,385,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(301,1101,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(302,1102,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(303,1099,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(304,1100,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(305,1098,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(306,368,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(307,1097,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(308,369,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(309,1095,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(310,1096,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(311,1094,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(312,1093,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(313,352,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(314,353,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(315,1091,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(316,1092,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(317,1090,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(318,1089,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(319,337,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(320,336,266,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(321,384,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(322,385,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(323,1101,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(324,1102,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(325,1099,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(326,1100,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(327,1098,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(328,368,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(329,1097,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(330,369,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(331,1095,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(332,1096,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(333,1094,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(334,1093,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(335,352,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(336,353,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(337,1091,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(338,1092,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(339,1090,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(340,1089,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(341,337,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(342,336,275,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(343,384,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(344,385,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(345,1101,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(346,1102,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(347,1099,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(348,1100,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(349,1098,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(350,368,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(351,1097,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(352,369,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(353,1095,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(354,1096,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(355,1094,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(356,1093,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(357,352,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(358,353,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(359,1091,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(360,1092,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(361,1090,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(362,1089,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(363,337,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(364,336,276,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(365,494,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(366,1112,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(367,1111,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(368,1110,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(369,486,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(370,1109,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(371,1108,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(372,478,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(373,1107,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(374,1106,325,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(375,494,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(376,1112,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(377,1111,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(378,1110,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(379,486,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(380,1109,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(381,1108,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(382,478,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(383,1107,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(384,1106,326,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(385,494,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(386,1112,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(387,1111,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(388,1110,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(389,486,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(390,1109,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(391,1108,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(392,478,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(393,1107,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(394,1106,335,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(395,494,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(396,1112,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(397,1111,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(398,1110,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(399,486,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(400,1109,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(401,1108,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(402,478,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(403,1107,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(404,1106,336,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(405,561,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(406,1128,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(407,1129,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(408,1127,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(409,1126,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(410,553,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(411,1124,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(412,1125,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(413,1122,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(414,1123,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(415,1120,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(416,1121,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(417,545,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(418,1119,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(419,1118,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(420,1117,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(421,1116,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(422,537,575,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(423,561,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(424,1128,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(425,1129,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(426,1127,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(427,1126,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(428,553,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(429,1124,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(430,1125,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(431,1122,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(432,1123,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(433,1120,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(434,1121,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(435,545,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(436,1119,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(437,1118,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(438,1117,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(439,1116,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(440,537,569,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(441,561,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(442,1128,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(443,1129,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(444,1127,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(445,1126,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(446,553,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(447,1124,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(448,1125,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(449,1122,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(450,1123,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(451,1120,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(452,1121,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(453,545,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(454,1119,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(455,1118,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(456,1117,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(457,1116,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(458,537,576,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(459,561,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(460,1128,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(461,1129,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(462,1127,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(463,1126,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(464,553,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(465,1124,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(466,1125,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(467,1122,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(468,1123,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(469,1120,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(470,1121,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(471,545,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(472,1119,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(473,1118,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(474,1117,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(475,1116,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(476,537,570,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(477,628,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(478,1147,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(479,1146,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(480,1144,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(481,1145,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(482,1143,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(483,620,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(484,1142,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(485,1140,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(486,1141,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(487,1138,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(488,1139,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(489,612,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(490,1137,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(491,1136,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(492,1134,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(493,1135,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(494,1133,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(495,604,635,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(496,628,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(497,1147,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(498,1146,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(499,1144,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(500,1145,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(501,1143,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(502,620,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(503,1142,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(504,1140,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(505,1141,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(506,1138,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(507,1139,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(508,612,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(509,1137,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(510,1136,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(511,1134,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(512,1135,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(513,1133,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(514,604,629,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(515,628,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(516,1147,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(517,1146,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(518,1144,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(519,1145,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(520,1143,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(521,620,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(522,1142,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(523,1140,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(524,1141,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(525,1138,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(526,1139,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(527,612,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(528,1137,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(529,1136,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(530,1134,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(531,1135,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(532,1133,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(533,604,636,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(534,628,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(535,1147,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(536,1146,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(537,1144,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(538,1145,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(539,1143,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(540,620,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(541,1142,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(542,1140,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(543,1141,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(544,1138,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(545,1139,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(546,612,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(547,1137,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(548,1136,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(549,1134,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(550,1135,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(551,1133,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(552,604,630,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(553,719,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(554,720,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(555,1157,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(556,1156,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(557,703,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(558,704,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(559,1155,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(560,1154,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(561,1153,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(562,688,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(563,687,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(564,1152,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(565,1151,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(566,671,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(567,1150,695,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(568,719,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(569,720,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(570,1157,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(571,1156,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(572,703,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(573,704,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(574,1155,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(575,1154,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(576,1153,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(577,688,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(578,687,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(579,1152,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(580,1151,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(581,671,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(582,1150,689,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(583,719,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(584,720,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(585,1157,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(586,1156,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(587,703,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(588,704,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(589,1155,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(590,1154,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(591,1153,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(592,688,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(593,687,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(594,1152,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(595,1151,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(596,671,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(597,1150,696,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(598,719,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(599,720,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(600,1157,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(601,1156,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(602,703,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(603,704,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(604,1155,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(605,1154,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(606,1153,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(607,688,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(608,687,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(609,1152,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(610,1151,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(611,671,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(612,1150,690,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(613,829,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(614,1174,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(615,1173,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(616,1172,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(617,1171,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(618,821,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(619,1170,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(620,1169,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(621,1167,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(622,1168,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(623,1166,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(624,1165,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(625,813,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(626,1164,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(627,1163,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(628,1161,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(629,1162,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(630,1159,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(631,805,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(632,1160,755,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(633,829,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(634,1174,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(635,1173,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(636,1172,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(637,1171,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(638,821,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(639,1170,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(640,1169,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(641,1167,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(642,1168,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(643,1166,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(644,1165,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(645,813,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(646,1164,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(647,1163,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(648,1161,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(649,1162,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(650,1159,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(651,805,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(652,1160,749,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(653,829,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(654,1174,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(655,1173,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(656,1172,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(657,1171,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(658,821,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(659,1170,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(660,1169,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(661,1167,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(662,1168,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(663,1166,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(664,1165,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(665,813,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(666,1164,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(667,1163,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(668,1161,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(669,1162,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(670,1159,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(671,805,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(672,1160,756,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(673,829,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(674,1174,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(675,1173,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(676,1172,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(677,1171,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(678,821,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(679,1170,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(680,1169,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(681,1167,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(682,1168,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(683,1166,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(684,1165,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(685,813,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(686,1164,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(687,1163,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(688,1161,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(689,1162,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(690,1159,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(691,805,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(692,1160,750,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(693,896,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(694,1191,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(695,1192,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(696,1189,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(697,1190,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(698,888,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(699,1188,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(700,1187,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(701,1185,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(702,1186,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(703,1184,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(704,1183,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(705,880,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(706,1181,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(707,1182,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(708,1179,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(709,1180,815,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(710,896,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(711,1191,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(712,1192,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(713,1189,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(714,1190,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(715,888,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(716,1188,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(717,1187,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(718,1185,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(719,1186,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(720,1184,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(721,1183,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(722,880,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(723,1181,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(724,1182,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(725,1179,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(726,1180,809,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(727,896,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(728,1191,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(729,1192,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(730,1189,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(731,1190,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(732,888,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(733,1188,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(734,1187,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(735,1185,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(736,1186,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(737,1184,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(738,1183,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(739,880,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(740,1181,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(741,1182,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(742,1179,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(743,1180,816,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(744,896,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(745,1191,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(746,1192,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(747,1189,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(748,1190,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(749,888,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(750,1188,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(751,1187,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(752,1185,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(753,1186,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(754,1184,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(755,1183,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(756,880,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(757,1181,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(758,1182,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(759,1179,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(760,1180,810,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(761,963,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(762,1202,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(763,1201,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(764,1200,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(765,955,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(766,1199,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(767,1198,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(768,947,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(769,1197,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(770,1196,875,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(771,963,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(772,1202,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(773,1201,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(774,1200,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(775,955,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(776,1199,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(777,1198,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(778,947,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(779,1197,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(780,1196,869,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(781,963,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(782,1202,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(783,1201,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(784,1200,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(785,955,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(786,1199,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(787,1198,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(788,947,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(789,1197,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(790,1196,876,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(791,963,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(792,1202,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(793,1201,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(794,1200,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(795,955,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(796,1199,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(797,1198,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(798,947,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(799,1197,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(800,1196,870,'AVAILABLE',NULL,1,NULL,NULL,'2026-11-16 20:15:34'),(1024,122,23,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 19:03:47'),(1026,122,24,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 19:03:48'),(1028,122,48,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:10'),(1030,122,49,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:11'),(1033,1,1,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-16 19:55:39'),(1034,1,2,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-16 19:55:39'),(1035,122,55,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:28'),(1036,122,56,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:28'),(1037,122,28,'BOOKED','2968cd7433e159e8e5206017b825cc063575c13f81b01c8366db9db6e2b8b02a',NULL,NULL,NULL,'2026-11-16 20:48:17'),(1039,122,29,'BOOKED','d784d1d50851c363c74c7828a2a57c37e0aa775738f93dd3aa0af918695a773b',NULL,NULL,NULL,'2026-11-16 20:48:17'),(1040,33,3,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-16 20:39:36'),(1041,33,4,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-16 20:39:36'),(1044,122,38,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:33'),(1049,122,39,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:32'),(1052,122,40,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:31'),(1056,122,37,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:34'),(1061,122,36,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:35'),(1067,122,35,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:35'),(1074,122,34,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:36'),(1082,122,33,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:37'),(1182,122,50,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:12'),(1191,122,47,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:09'),(1196,122,46,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:08'),(1202,122,45,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:07'),(1209,122,44,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:07'),(1217,122,43,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:06'),(1254,122,59,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:30'),(1255,122,60,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:30'),(1258,122,57,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:29'),(1259,122,58,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:29'),(1272,122,53,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:27'),(1273,122,54,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:02:27'),(1322,1193,816,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:13:02'),(1324,1193,810,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:13:02'),(1327,1193,804,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:21:10'),(1331,1193,798,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:21:11'),(1336,1193,792,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:13:02'),(1342,1193,786,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:13:02'),(1349,1193,822,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:13:02'),(1357,1193,828,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:13:02'),(1358,1193,799,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:36:33'),(1360,1193,793,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 21:36:34'),(1375,672,673,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 22:10:26'),(1376,672,667,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-16 22:10:27'),(1393,778,673,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-17 10:50:02'),(1394,778,667,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-17 10:50:02'),(1395,778,672,'BOOKED','3617d7b43ac1cfb89fc86555eb90efe3ca5552e94ecffb1a452167dc64fb2bd0',NULL,NULL,NULL,'2026-11-17 10:58:03'),(1397,778,666,'BOOKED','d22953fcdfbbd13b9b4b59f70818f72f0cdc94b15d948b28cb72596191f21f12',NULL,NULL,NULL,'2026-11-17 10:58:03'),(1398,763,667,'BOOKED','4dad0c1aaa0f8e70dfd0d5132ffd588675924dbc16265786779baaa563a3dd3f',NULL,NULL,NULL,'2026-11-17 12:46:39'),(1399,764,667,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 13:07:53'),(1401,764,673,'BOOKED',NULL,NULL,NULL,NULL,'2026-11-17 12:51:19'),(1404,764,679,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 13:07:53'),(1405,750,698,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 13:58:20'),(1406,750,692,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 13:58:20'),(1409,750,691,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 13:48:00'),(1412,911,815,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 15:00:20'),(1414,911,809,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 15:00:20'),(1417,911,803,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:57:03'),(1421,911,797,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:56:26'),(1426,911,791,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:57:01'),(1432,911,785,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:56:58'),(1439,911,784,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:50:39'),(1447,911,790,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:50:39'),(1479,911,810,'BOOKED','a1c61e9a6757749086cf30605626cc34f6d95fff085f991b510a5e3c40c98ef9',NULL,NULL,NULL,'2026-11-17 14:59:40'),(1480,911,804,'BOOKED','1d2550485a8c93b0e0a904692ddf09a50da38fcba88e754792195a4ad8f504e7',NULL,NULL,NULL,'2026-11-17 14:59:40'),(1484,911,798,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:56:27'),(1499,911,792,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:57:01'),(1520,911,786,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-17 14:57:01'),(1553,752,673,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-19 10:55:09'),(1555,752,667,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-19 10:55:09'),(1556,1665,49,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-28 19:33:45'),(1557,1665,50,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-28 19:33:45'),(1558,1665,59,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-28 19:07:58'),(1559,1665,60,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-11-28 19:07:58'),(1560,1678,553,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-12-01 15:34:23'),(1561,1678,547,'AVAILABLE',NULL,NULL,NULL,NULL,'2026-12-01 15:34:23'),(1562,1677,359,'BOOKED','a34c77cf5657dd28383dc7e067aa41ffb062c1ecbc3ad06f677709a08b41c7f7',NULL,NULL,NULL,'2026-12-01 15:36:25'),(1563,1677,360,'BOOKED','528ee433c6ddbde912f70f770437bef1ef535d3ddbd2389d89f9ea2f4d131608',NULL,NULL,NULL,'2026-12-01 15:36:25');
/*!40000 ALTER TABLE `showtime_seats` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `showtimes`
--

DROP TABLE IF EXISTS `showtimes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `showtimes` (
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
) ENGINE=InnoDB AUTO_INCREMENT=2122 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `showtimes`
--

LOCK TABLES `showtimes` WRITE;
/*!40000 ALTER TABLE `showtimes` DISABLE KEYS */;
INSERT INTO `showtimes` VALUES (1,5,1,'2026-11-16 23:00:00','2026-11-17 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(2,1,1,'2026-11-16 23:00:00','2026-11-17 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(3,5,1,'2026-11-17 23:00:00','2026-11-18 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(4,1,1,'2026-11-17 23:00:00','2026-11-18 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(5,5,1,'2026-11-18 23:00:00','2026-11-19 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(6,1,1,'2026-11-18 23:00:00','2026-11-19 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(7,5,1,'2026-11-19 23:00:00','2026-11-20 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(8,1,1,'2026-11-19 23:00:00','2026-11-20 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(9,5,1,'2026-11-20 23:00:00','2026-11-21 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(10,1,1,'2026-11-20 23:00:00','2026-11-21 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(11,5,1,'2026-11-21 23:00:00','2026-11-22 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(12,1,1,'2026-11-21 23:00:00','2026-11-22 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(13,5,1,'2026-11-22 23:00:00','2026-11-23 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(14,1,1,'2026-11-22 23:00:00','2026-11-23 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(15,5,1,'2026-11-23 23:00:00','2026-11-24 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(16,1,1,'2026-11-23 23:00:00','2026-11-24 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(17,5,1,'2026-11-16 21:45:00','2026-11-17 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(18,1,1,'2026-11-16 21:45:00','2026-11-16 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(19,5,1,'2026-11-17 21:45:00','2026-11-18 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(20,1,1,'2026-11-17 21:45:00','2026-11-17 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(21,5,1,'2026-11-18 21:45:00','2026-11-19 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(22,1,1,'2026-11-18 21:45:00','2026-11-18 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(23,5,1,'2026-11-19 21:45:00','2026-11-20 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(24,1,1,'2026-11-19 21:45:00','2026-11-19 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(25,5,1,'2026-11-20 21:45:00','2026-11-21 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(26,1,1,'2026-11-20 21:45:00','2026-11-20 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(27,5,1,'2026-11-21 21:45:00','2026-11-22 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(28,1,1,'2026-11-21 21:45:00','2026-11-21 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(29,5,1,'2026-11-22 21:45:00','2026-11-23 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(30,1,1,'2026-11-22 21:45:00','2026-11-22 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(31,5,1,'2026-11-23 21:45:00','2026-11-24 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(32,1,1,'2026-11-23 21:45:00','2026-11-23 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(33,5,1,'2026-11-16 20:30:00','2026-11-16 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(34,1,1,'2026-11-16 20:30:00','2026-11-16 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(35,5,1,'2026-11-17 20:30:00','2026-11-17 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(36,1,1,'2026-11-17 20:30:00','2026-11-17 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(37,5,1,'2026-11-18 20:30:00','2026-11-18 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(38,1,1,'2026-11-18 20:30:00','2026-11-18 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(39,5,1,'2026-11-19 20:30:00','2026-11-19 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(40,1,1,'2026-11-19 20:30:00','2026-11-19 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(41,5,1,'2026-11-20 20:30:00','2026-11-20 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(42,1,1,'2026-11-20 20:30:00','2026-11-20 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(43,5,1,'2026-11-21 20:30:00','2026-11-21 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(44,1,1,'2026-11-21 20:30:00','2026-11-21 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(45,5,1,'2026-11-22 20:30:00','2026-11-22 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(46,1,1,'2026-11-22 20:30:00','2026-11-22 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(47,5,1,'2026-11-23 20:30:00','2026-11-23 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(48,1,1,'2026-11-23 20:30:00','2026-11-23 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(49,5,1,'2026-11-16 19:15:00','2026-11-16 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(50,1,1,'2026-11-16 19:15:00','2026-11-16 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(51,5,1,'2026-11-17 19:15:00','2026-11-17 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(52,1,1,'2026-11-17 19:15:00','2026-11-17 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(53,5,1,'2026-11-18 19:15:00','2026-11-18 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(54,1,1,'2026-11-18 19:15:00','2026-11-18 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(55,5,1,'2026-11-19 19:15:00','2026-11-19 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(56,1,1,'2026-11-19 19:15:00','2026-11-19 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(57,5,1,'2026-11-20 19:15:00','2026-11-20 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(58,1,1,'2026-11-20 19:15:00','2026-11-20 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(59,5,1,'2026-11-21 19:15:00','2026-11-21 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(60,1,1,'2026-11-21 19:15:00','2026-11-21 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(61,5,1,'2026-11-22 19:15:00','2026-11-22 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(62,1,1,'2026-11-22 19:15:00','2026-11-22 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(63,5,1,'2026-11-23 19:15:00','2026-11-23 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(64,1,1,'2026-11-23 19:15:00','2026-11-23 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(65,5,1,'2026-11-17 18:00:00','2026-11-17 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(66,1,1,'2026-11-17 18:00:00','2026-11-17 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(67,5,1,'2026-11-18 18:00:00','2026-11-18 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(68,1,1,'2026-11-18 18:00:00','2026-11-18 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(69,5,1,'2026-11-19 18:00:00','2026-11-19 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(70,1,1,'2026-11-19 18:00:00','2026-11-19 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(71,5,1,'2026-11-20 18:00:00','2026-11-20 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(72,1,1,'2026-11-20 18:00:00','2026-11-20 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(73,5,1,'2026-11-21 18:00:00','2026-11-21 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(74,1,1,'2026-11-21 18:00:00','2026-11-21 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(75,5,1,'2026-11-22 18:00:00','2026-11-22 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(76,1,1,'2026-11-22 18:00:00','2026-11-22 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(77,5,1,'2026-11-23 18:00:00','2026-11-23 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(78,1,1,'2026-11-23 18:00:00','2026-11-23 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(79,5,1,'2026-11-17 15:45:00','2026-11-17 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(80,1,1,'2026-11-17 15:45:00','2026-11-17 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(81,5,1,'2026-11-18 15:45:00','2026-11-18 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(82,1,1,'2026-11-18 15:45:00','2026-11-18 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(83,5,1,'2026-11-19 15:45:00','2026-11-19 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(84,1,1,'2026-11-19 15:45:00','2026-11-19 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(85,5,1,'2026-11-20 15:45:00','2026-11-20 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(86,1,1,'2026-11-20 15:45:00','2026-11-20 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(87,5,1,'2026-11-21 15:45:00','2026-11-21 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(88,1,1,'2026-11-21 15:45:00','2026-11-21 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(89,5,1,'2026-11-22 15:45:00','2026-11-22 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(90,1,1,'2026-11-22 15:45:00','2026-11-22 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(91,5,1,'2026-11-23 15:45:00','2026-11-23 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(92,1,1,'2026-11-23 15:45:00','2026-11-23 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(93,5,1,'2026-11-17 13:30:00','2026-11-17 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(94,1,1,'2026-11-17 13:30:00','2026-11-17 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(95,5,1,'2026-11-18 13:30:00','2026-11-18 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(96,1,1,'2026-11-18 13:30:00','2026-11-18 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(97,5,1,'2026-11-19 13:30:00','2026-11-19 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(98,1,1,'2026-11-19 13:30:00','2026-11-19 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(99,5,1,'2026-11-20 13:30:00','2026-11-20 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(100,1,1,'2026-11-20 13:30:00','2026-11-20 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(101,5,1,'2026-11-21 13:30:00','2026-11-21 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(102,1,1,'2026-11-21 13:30:00','2026-11-21 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(103,5,1,'2026-11-22 13:30:00','2026-11-22 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(104,1,1,'2026-11-22 13:30:00','2026-11-22 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(105,5,1,'2026-11-23 13:30:00','2026-11-23 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(106,1,1,'2026-11-23 13:30:00','2026-11-23 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(107,5,1,'2026-11-17 11:15:00','2026-11-17 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(108,1,1,'2026-11-17 11:15:00','2026-11-17 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(109,5,1,'2026-11-18 11:15:00','2026-11-18 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(110,1,1,'2026-11-18 11:15:00','2026-11-18 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(111,5,1,'2026-11-19 11:15:00','2026-11-19 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(112,1,1,'2026-11-19 11:15:00','2026-11-19 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(113,5,1,'2026-11-20 11:15:00','2026-11-20 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(114,1,1,'2026-11-20 11:15:00','2026-11-20 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(115,5,1,'2026-11-21 11:15:00','2026-11-21 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(116,1,1,'2026-11-21 11:15:00','2026-11-21 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(117,5,1,'2026-11-22 11:15:00','2026-11-22 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(118,1,1,'2026-11-22 11:15:00','2026-11-22 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(119,5,1,'2026-11-23 11:15:00','2026-11-23 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(120,1,1,'2026-11-23 11:15:00','2026-11-23 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(121,5,1,'2026-11-17 09:00:00','2026-11-17 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(122,1,1,'2026-11-17 09:00:00','2026-11-17 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(123,5,1,'2026-11-18 09:00:00','2026-11-18 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(124,1,1,'2026-11-18 09:00:00','2026-11-18 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(125,5,1,'2026-11-19 09:00:00','2026-11-19 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(126,1,1,'2026-11-19 09:00:00','2026-11-19 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(127,5,1,'2026-11-20 09:00:00','2026-11-20 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(128,1,1,'2026-11-20 09:00:00','2026-11-20 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(129,5,1,'2026-11-21 09:00:00','2026-11-21 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(130,1,1,'2026-11-21 09:00:00','2026-11-21 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(131,5,1,'2026-11-22 09:00:00','2026-11-22 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(132,1,1,'2026-11-22 09:00:00','2026-11-22 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(133,5,1,'2026-11-23 09:00:00','2026-11-23 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(134,1,1,'2026-11-23 09:00:00','2026-11-23 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(135,2,2,'2026-11-16 23:00:00','2026-11-17 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(136,2,2,'2026-11-17 23:00:00','2026-11-18 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(137,2,2,'2026-11-18 23:00:00','2026-11-19 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(138,2,2,'2026-11-19 23:00:00','2026-11-20 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(139,2,2,'2026-11-20 23:00:00','2026-11-21 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(140,2,2,'2026-11-21 23:00:00','2026-11-22 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(141,2,2,'2026-11-22 23:00:00','2026-11-23 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(142,2,2,'2026-11-23 23:00:00','2026-11-24 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(143,2,2,'2026-11-16 21:45:00','2026-11-17 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(144,2,2,'2026-11-17 21:45:00','2026-11-18 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(145,2,2,'2026-11-18 21:45:00','2026-11-19 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(146,2,2,'2026-11-19 21:45:00','2026-11-20 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(147,2,2,'2026-11-20 21:45:00','2026-11-21 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(148,2,2,'2026-11-21 21:45:00','2026-11-22 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(149,2,2,'2026-11-22 21:45:00','2026-11-23 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(150,2,2,'2026-11-23 21:45:00','2026-11-24 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(151,2,2,'2026-11-16 20:30:00','2026-11-16 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(152,2,2,'2026-11-17 20:30:00','2026-11-17 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(153,2,2,'2026-11-18 20:30:00','2026-11-18 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(154,2,2,'2026-11-19 20:30:00','2026-11-19 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(155,2,2,'2026-11-20 20:30:00','2026-11-20 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(156,2,2,'2026-11-21 20:30:00','2026-11-21 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(157,2,2,'2026-11-22 20:30:00','2026-11-22 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(158,2,2,'2026-11-23 20:30:00','2026-11-23 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(159,2,2,'2026-11-16 19:15:00','2026-11-16 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(160,2,2,'2026-11-17 19:15:00','2026-11-17 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(161,2,2,'2026-11-18 19:15:00','2026-11-18 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(162,2,2,'2026-11-19 19:15:00','2026-11-19 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(163,2,2,'2026-11-20 19:15:00','2026-11-20 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(164,2,2,'2026-11-21 19:15:00','2026-11-21 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(165,2,2,'2026-11-22 19:15:00','2026-11-22 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(166,2,2,'2026-11-23 19:15:00','2026-11-23 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(167,2,2,'2026-11-17 18:00:00','2026-11-17 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(168,2,2,'2026-11-18 18:00:00','2026-11-18 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(169,2,2,'2026-11-19 18:00:00','2026-11-19 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(170,2,2,'2026-11-20 18:00:00','2026-11-20 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(171,2,2,'2026-11-21 18:00:00','2026-11-21 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(172,2,2,'2026-11-22 18:00:00','2026-11-22 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(173,2,2,'2026-11-23 18:00:00','2026-11-23 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(174,2,2,'2026-11-17 15:45:00','2026-11-17 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(175,2,2,'2026-11-18 15:45:00','2026-11-18 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(176,2,2,'2026-11-19 15:45:00','2026-11-19 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(177,2,2,'2026-11-20 15:45:00','2026-11-20 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(178,2,2,'2026-11-21 15:45:00','2026-11-21 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(179,2,2,'2026-11-22 15:45:00','2026-11-22 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(180,2,2,'2026-11-23 15:45:00','2026-11-23 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(181,2,2,'2026-11-17 13:30:00','2026-11-17 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(182,2,2,'2026-11-18 13:30:00','2026-11-18 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(183,2,2,'2026-11-19 13:30:00','2026-11-19 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(184,2,2,'2026-11-20 13:30:00','2026-11-20 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(185,2,2,'2026-11-21 13:30:00','2026-11-21 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(186,2,2,'2026-11-22 13:30:00','2026-11-22 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(187,2,2,'2026-11-23 13:30:00','2026-11-23 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(188,2,2,'2026-11-17 11:15:00','2026-11-17 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(189,2,2,'2026-11-18 11:15:00','2026-11-18 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(190,2,2,'2026-11-19 11:15:00','2026-11-19 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(191,2,2,'2026-11-20 11:15:00','2026-11-20 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(192,2,2,'2026-11-21 11:15:00','2026-11-21 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(193,2,2,'2026-11-22 11:15:00','2026-11-22 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(194,2,2,'2026-11-23 11:15:00','2026-11-23 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(195,2,2,'2026-11-17 09:00:00','2026-11-17 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(196,2,2,'2026-11-18 09:00:00','2026-11-18 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(197,2,2,'2026-11-19 09:00:00','2026-11-19 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(198,2,2,'2026-11-20 09:00:00','2026-11-20 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(199,2,2,'2026-11-21 09:00:00','2026-11-21 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(200,2,2,'2026-11-22 09:00:00','2026-11-22 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(201,2,2,'2026-11-23 09:00:00','2026-11-23 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(202,3,3,'2026-11-16 23:00:00','2026-11-17 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(203,3,3,'2026-11-17 23:00:00','2026-11-18 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(204,3,3,'2026-11-18 23:00:00','2026-11-19 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(205,3,3,'2026-11-19 23:00:00','2026-11-20 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(206,3,3,'2026-11-20 23:00:00','2026-11-21 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(207,3,3,'2026-11-21 23:00:00','2026-11-22 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(208,3,3,'2026-11-22 23:00:00','2026-11-23 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(209,3,3,'2026-11-23 23:00:00','2026-11-24 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(210,3,3,'2026-11-16 21:45:00','2026-11-17 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(211,3,3,'2026-11-17 21:45:00','2026-11-18 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(212,3,3,'2026-11-18 21:45:00','2026-11-19 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(213,3,3,'2026-11-19 21:45:00','2026-11-20 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(214,3,3,'2026-11-20 21:45:00','2026-11-21 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(215,3,3,'2026-11-21 21:45:00','2026-11-22 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(216,3,3,'2026-11-22 21:45:00','2026-11-23 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(217,3,3,'2026-11-23 21:45:00','2026-11-24 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(218,3,3,'2026-11-16 20:30:00','2026-11-16 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(219,3,3,'2026-11-17 20:30:00','2026-11-17 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(220,3,3,'2026-11-18 20:30:00','2026-11-18 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(221,3,3,'2026-11-19 20:30:00','2026-11-19 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(222,3,3,'2026-11-20 20:30:00','2026-11-20 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(223,3,3,'2026-11-21 20:30:00','2026-11-21 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(224,3,3,'2026-11-22 20:30:00','2026-11-22 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(225,3,3,'2026-11-23 20:30:00','2026-11-23 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(226,3,3,'2026-11-16 19:15:00','2026-11-16 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(227,3,3,'2026-11-17 19:15:00','2026-11-17 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(228,3,3,'2026-11-18 19:15:00','2026-11-18 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(229,3,3,'2026-11-19 19:15:00','2026-11-19 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(230,3,3,'2026-11-20 19:15:00','2026-11-20 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(231,3,3,'2026-11-21 19:15:00','2026-11-21 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(232,3,3,'2026-11-22 19:15:00','2026-11-22 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(233,3,3,'2026-11-23 19:15:00','2026-11-23 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(234,3,3,'2026-11-17 18:00:00','2026-11-17 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(235,3,3,'2026-11-18 18:00:00','2026-11-18 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(236,3,3,'2026-11-19 18:00:00','2026-11-19 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(237,3,3,'2026-11-20 18:00:00','2026-11-20 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(238,3,3,'2026-11-21 18:00:00','2026-11-21 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(239,3,3,'2026-11-22 18:00:00','2026-11-22 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(240,3,3,'2026-11-23 18:00:00','2026-11-23 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(241,3,3,'2026-11-17 15:45:00','2026-11-17 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(242,3,3,'2026-11-18 15:45:00','2026-11-18 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(243,3,3,'2026-11-19 15:45:00','2026-11-19 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(244,3,3,'2026-11-20 15:45:00','2026-11-20 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(245,3,3,'2026-11-21 15:45:00','2026-11-21 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(246,3,3,'2026-11-22 15:45:00','2026-11-22 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(247,3,3,'2026-11-23 15:45:00','2026-11-23 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(248,3,3,'2026-11-17 13:30:00','2026-11-17 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(249,3,3,'2026-11-18 13:30:00','2026-11-18 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(250,3,3,'2026-11-19 13:30:00','2026-11-19 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(251,3,3,'2026-11-20 13:30:00','2026-11-20 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(252,3,3,'2026-11-21 13:30:00','2026-11-21 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(253,3,3,'2026-11-22 13:30:00','2026-11-22 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(254,3,3,'2026-11-23 13:30:00','2026-11-23 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(255,3,3,'2026-11-17 11:15:00','2026-11-17 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(256,3,3,'2026-11-18 11:15:00','2026-11-18 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(257,3,3,'2026-11-19 11:15:00','2026-11-19 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(258,3,3,'2026-11-20 11:15:00','2026-11-20 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(259,3,3,'2026-11-21 11:15:00','2026-11-21 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(260,3,3,'2026-11-22 11:15:00','2026-11-22 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(261,3,3,'2026-11-23 11:15:00','2026-11-23 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(262,3,3,'2026-11-17 09:00:00','2026-11-17 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(263,3,3,'2026-11-18 09:00:00','2026-11-18 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(264,3,3,'2026-11-19 09:00:00','2026-11-19 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(265,3,3,'2026-11-20 09:00:00','2026-11-20 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(266,3,3,'2026-11-21 09:00:00','2026-11-21 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(267,3,3,'2026-11-22 09:00:00','2026-11-22 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(268,3,3,'2026-11-23 09:00:00','2026-11-23 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(269,4,4,'2026-11-16 23:00:00','2026-11-17 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(270,4,4,'2026-11-17 23:00:00','2026-11-18 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(271,4,4,'2026-11-18 23:00:00','2026-11-19 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(272,4,4,'2026-11-19 23:00:00','2026-11-20 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(273,4,4,'2026-11-20 23:00:00','2026-11-21 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(274,4,4,'2026-11-21 23:00:00','2026-11-22 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(275,4,4,'2026-11-22 23:00:00','2026-11-23 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(276,4,4,'2026-11-23 23:00:00','2026-11-24 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(277,4,4,'2026-11-16 21:45:00','2026-11-16 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(278,4,4,'2026-11-17 21:45:00','2026-11-17 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(279,4,4,'2026-11-18 21:45:00','2026-11-18 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(280,4,4,'2026-11-19 21:45:00','2026-11-19 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(281,4,4,'2026-11-20 21:45:00','2026-11-20 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(282,4,4,'2026-11-21 21:45:00','2026-11-21 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(283,4,4,'2026-11-22 21:45:00','2026-11-22 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(284,4,4,'2026-11-23 21:45:00','2026-11-23 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(285,4,4,'2026-11-16 20:30:00','2026-11-16 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(286,4,4,'2026-11-17 20:30:00','2026-11-17 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(287,4,4,'2026-11-18 20:30:00','2026-11-18 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(288,4,4,'2026-11-19 20:30:00','2026-11-19 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(289,4,4,'2026-11-20 20:30:00','2026-11-20 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(290,4,4,'2026-11-21 20:30:00','2026-11-21 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(291,4,4,'2026-11-22 20:30:00','2026-11-22 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(292,4,4,'2026-11-23 20:30:00','2026-11-23 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(293,4,4,'2026-11-16 19:15:00','2026-11-16 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(294,4,4,'2026-11-17 19:15:00','2026-11-17 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(295,4,4,'2026-11-18 19:15:00','2026-11-18 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(296,4,4,'2026-11-19 19:15:00','2026-11-19 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(297,4,4,'2026-11-20 19:15:00','2026-11-20 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(298,4,4,'2026-11-21 19:15:00','2026-11-21 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(299,4,4,'2026-11-22 19:15:00','2026-11-22 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(300,4,4,'2026-11-23 19:15:00','2026-11-23 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(301,4,4,'2026-11-17 18:00:00','2026-11-17 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(302,4,4,'2026-11-18 18:00:00','2026-11-18 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(303,4,4,'2026-11-19 18:00:00','2026-11-19 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(304,4,4,'2026-11-20 18:00:00','2026-11-20 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(305,4,4,'2026-11-21 18:00:00','2026-11-21 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(306,4,4,'2026-11-22 18:00:00','2026-11-22 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(307,4,4,'2026-11-23 18:00:00','2026-11-23 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(308,4,4,'2026-11-17 15:45:00','2026-11-17 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(309,4,4,'2026-11-18 15:45:00','2026-11-18 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(310,4,4,'2026-11-19 15:45:00','2026-11-19 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(311,4,4,'2026-11-20 15:45:00','2026-11-20 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(312,4,4,'2026-11-21 15:45:00','2026-11-21 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(313,4,4,'2026-11-22 15:45:00','2026-11-22 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(314,4,4,'2026-11-23 15:45:00','2026-11-23 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(315,4,4,'2026-11-17 13:30:00','2026-11-17 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(316,4,4,'2026-11-18 13:30:00','2026-11-18 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(317,4,4,'2026-11-19 13:30:00','2026-11-19 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(318,4,4,'2026-11-20 13:30:00','2026-11-20 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(319,4,4,'2026-11-21 13:30:00','2026-11-21 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(320,4,4,'2026-11-22 13:30:00','2026-11-22 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(321,4,4,'2026-11-23 13:30:00','2026-11-23 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(322,4,4,'2026-11-17 11:15:00','2026-11-17 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(323,4,4,'2026-11-18 11:15:00','2026-11-18 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(324,4,4,'2026-11-19 11:15:00','2026-11-19 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(325,4,4,'2026-11-20 11:15:00','2026-11-20 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(326,4,4,'2026-11-21 11:15:00','2026-11-21 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(327,4,4,'2026-11-22 11:15:00','2026-11-22 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(328,4,4,'2026-11-23 11:15:00','2026-11-23 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(329,4,4,'2026-11-17 09:00:00','2026-11-17 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(330,4,4,'2026-11-18 09:00:00','2026-11-18 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(331,4,4,'2026-11-19 09:00:00','2026-11-19 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(332,4,4,'2026-11-20 09:00:00','2026-11-20 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(333,4,4,'2026-11-21 09:00:00','2026-11-21 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(334,4,4,'2026-11-22 09:00:00','2026-11-22 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(335,4,4,'2026-11-23 09:00:00','2026-11-23 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(336,5,5,'2026-11-16 23:00:00','2026-11-17 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(337,1,5,'2026-11-16 23:00:00','2026-11-17 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(338,5,5,'2026-11-17 23:00:00','2026-11-18 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(339,1,5,'2026-11-17 23:00:00','2026-11-18 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(340,5,5,'2026-11-18 23:00:00','2026-11-19 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(341,1,5,'2026-11-18 23:00:00','2026-11-19 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(342,5,5,'2026-11-19 23:00:00','2026-11-20 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(343,1,5,'2026-11-19 23:00:00','2026-11-20 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(344,5,5,'2026-11-20 23:00:00','2026-11-21 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(345,1,5,'2026-11-20 23:00:00','2026-11-21 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(346,5,5,'2026-11-21 23:00:00','2026-11-22 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(347,1,5,'2026-11-21 23:00:00','2026-11-22 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(348,5,5,'2026-11-22 23:00:00','2026-11-23 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(349,1,5,'2026-11-22 23:00:00','2026-11-23 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(350,5,5,'2026-11-23 23:00:00','2026-11-24 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(351,1,5,'2026-11-23 23:00:00','2026-11-24 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(352,5,5,'2026-11-16 21:45:00','2026-11-17 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(353,1,5,'2026-11-16 21:45:00','2026-11-16 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(354,5,5,'2026-11-17 21:45:00','2026-11-18 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(355,1,5,'2026-11-17 21:45:00','2026-11-17 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(356,5,5,'2026-11-18 21:45:00','2026-11-19 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(357,1,5,'2026-11-18 21:45:00','2026-11-18 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(358,5,5,'2026-11-19 21:45:00','2026-11-20 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(359,1,5,'2026-11-19 21:45:00','2026-11-19 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(360,5,5,'2026-11-20 21:45:00','2026-11-21 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(361,1,5,'2026-11-20 21:45:00','2026-11-20 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(362,5,5,'2026-11-21 21:45:00','2026-11-22 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(363,1,5,'2026-11-21 21:45:00','2026-11-21 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(364,5,5,'2026-11-22 21:45:00','2026-11-23 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(365,1,5,'2026-11-22 21:45:00','2026-11-22 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(366,5,5,'2026-11-23 21:45:00','2026-11-24 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(367,1,5,'2026-11-23 21:45:00','2026-11-23 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(368,5,5,'2026-11-16 20:30:00','2026-11-16 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(369,1,5,'2026-11-16 20:30:00','2026-11-16 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(370,5,5,'2026-11-17 20:30:00','2026-11-17 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(371,1,5,'2026-11-17 20:30:00','2026-11-17 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(372,5,5,'2026-11-18 20:30:00','2026-11-18 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(373,1,5,'2026-11-18 20:30:00','2026-11-18 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(374,5,5,'2026-11-19 20:30:00','2026-11-19 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(375,1,5,'2026-11-19 20:30:00','2026-11-19 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(376,5,5,'2026-11-20 20:30:00','2026-11-20 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(377,1,5,'2026-11-20 20:30:00','2026-11-20 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(378,5,5,'2026-11-21 20:30:00','2026-11-21 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(379,1,5,'2026-11-21 20:30:00','2026-11-21 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(380,5,5,'2026-11-22 20:30:00','2026-11-22 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(381,1,5,'2026-11-22 20:30:00','2026-11-22 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(382,5,5,'2026-11-23 20:30:00','2026-11-23 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(383,1,5,'2026-11-23 20:30:00','2026-11-23 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(384,5,5,'2026-11-16 19:15:00','2026-11-16 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(385,1,5,'2026-11-16 19:15:00','2026-11-16 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(386,5,5,'2026-11-17 19:15:00','2026-11-17 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(387,1,5,'2026-11-17 19:15:00','2026-11-17 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(388,5,5,'2026-11-18 19:15:00','2026-11-18 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(389,1,5,'2026-11-18 19:15:00','2026-11-18 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(390,5,5,'2026-11-19 19:15:00','2026-11-19 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(391,1,5,'2026-11-19 19:15:00','2026-11-19 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(392,5,5,'2026-11-20 19:15:00','2026-11-20 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(393,1,5,'2026-11-20 19:15:00','2026-11-20 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(394,5,5,'2026-11-21 19:15:00','2026-11-21 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(395,1,5,'2026-11-21 19:15:00','2026-11-21 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(396,5,5,'2026-11-22 19:15:00','2026-11-22 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(397,1,5,'2026-11-22 19:15:00','2026-11-22 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(398,5,5,'2026-11-23 19:15:00','2026-11-23 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(399,1,5,'2026-11-23 19:15:00','2026-11-23 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(400,5,5,'2026-11-17 18:00:00','2026-11-17 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(401,1,5,'2026-11-17 18:00:00','2026-11-17 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(402,5,5,'2026-11-18 18:00:00','2026-11-18 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(403,1,5,'2026-11-18 18:00:00','2026-11-18 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(404,5,5,'2026-11-19 18:00:00','2026-11-19 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(405,1,5,'2026-11-19 18:00:00','2026-11-19 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(406,5,5,'2026-11-20 18:00:00','2026-11-20 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(407,1,5,'2026-11-20 18:00:00','2026-11-20 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(408,5,5,'2026-11-21 18:00:00','2026-11-21 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(409,1,5,'2026-11-21 18:00:00','2026-11-21 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(410,5,5,'2026-11-22 18:00:00','2026-11-22 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(411,1,5,'2026-11-22 18:00:00','2026-11-22 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(412,5,5,'2026-11-23 18:00:00','2026-11-23 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(413,1,5,'2026-11-23 18:00:00','2026-11-23 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(414,5,5,'2026-11-17 15:45:00','2026-11-17 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(415,1,5,'2026-11-17 15:45:00','2026-11-17 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(416,5,5,'2026-11-18 15:45:00','2026-11-18 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(417,1,5,'2026-11-18 15:45:00','2026-11-18 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(418,5,5,'2026-11-19 15:45:00','2026-11-19 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(419,1,5,'2026-11-19 15:45:00','2026-11-19 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(420,5,5,'2026-11-20 15:45:00','2026-11-20 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(421,1,5,'2026-11-20 15:45:00','2026-11-20 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(422,5,5,'2026-11-21 15:45:00','2026-11-21 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(423,1,5,'2026-11-21 15:45:00','2026-11-21 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(424,5,5,'2026-11-22 15:45:00','2026-11-22 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(425,1,5,'2026-11-22 15:45:00','2026-11-22 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(426,5,5,'2026-11-23 15:45:00','2026-11-23 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(427,1,5,'2026-11-23 15:45:00','2026-11-23 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(428,5,5,'2026-11-17 13:30:00','2026-11-17 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(429,1,5,'2026-11-17 13:30:00','2026-11-17 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(430,5,5,'2026-11-18 13:30:00','2026-11-18 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(431,1,5,'2026-11-18 13:30:00','2026-11-18 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(432,5,5,'2026-11-19 13:30:00','2026-11-19 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(433,1,5,'2026-11-19 13:30:00','2026-11-19 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(434,5,5,'2026-11-20 13:30:00','2026-11-20 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(435,1,5,'2026-11-20 13:30:00','2026-11-20 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(436,5,5,'2026-11-21 13:30:00','2026-11-21 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(437,1,5,'2026-11-21 13:30:00','2026-11-21 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(438,5,5,'2026-11-22 13:30:00','2026-11-22 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(439,1,5,'2026-11-22 13:30:00','2026-11-22 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(440,5,5,'2026-11-23 13:30:00','2026-11-23 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(441,1,5,'2026-11-23 13:30:00','2026-11-23 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(442,5,5,'2026-11-17 11:15:00','2026-11-17 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(443,1,5,'2026-11-17 11:15:00','2026-11-17 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(444,5,5,'2026-11-18 11:15:00','2026-11-18 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(445,1,5,'2026-11-18 11:15:00','2026-11-18 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(446,5,5,'2026-11-19 11:15:00','2026-11-19 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(447,1,5,'2026-11-19 11:15:00','2026-11-19 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(448,5,5,'2026-11-20 11:15:00','2026-11-20 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(449,1,5,'2026-11-20 11:15:00','2026-11-20 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(450,5,5,'2026-11-21 11:15:00','2026-11-21 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(451,1,5,'2026-11-21 11:15:00','2026-11-21 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(452,5,5,'2026-11-22 11:15:00','2026-11-22 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(453,1,5,'2026-11-22 11:15:00','2026-11-22 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(454,5,5,'2026-11-23 11:15:00','2026-11-23 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(455,1,5,'2026-11-23 11:15:00','2026-11-23 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(456,5,5,'2026-11-17 09:00:00','2026-11-17 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(457,1,5,'2026-11-17 09:00:00','2026-11-17 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(458,5,5,'2026-11-18 09:00:00','2026-11-18 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(459,1,5,'2026-11-18 09:00:00','2026-11-18 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(460,5,5,'2026-11-19 09:00:00','2026-11-19 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(461,1,5,'2026-11-19 09:00:00','2026-11-19 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(462,5,5,'2026-11-20 09:00:00','2026-11-20 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(463,1,5,'2026-11-20 09:00:00','2026-11-20 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(464,5,5,'2026-11-21 09:00:00','2026-11-21 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(465,1,5,'2026-11-21 09:00:00','2026-11-21 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(466,5,5,'2026-11-22 09:00:00','2026-11-22 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(467,1,5,'2026-11-22 09:00:00','2026-11-22 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(468,5,5,'2026-11-23 09:00:00','2026-11-23 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(469,1,5,'2026-11-23 09:00:00','2026-11-23 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(470,2,6,'2026-11-16 23:00:00','2026-11-17 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(471,2,6,'2026-11-17 23:00:00','2026-11-18 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(472,2,6,'2026-11-18 23:00:00','2026-11-19 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(473,2,6,'2026-11-19 23:00:00','2026-11-20 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(474,2,6,'2026-11-20 23:00:00','2026-11-21 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(475,2,6,'2026-11-21 23:00:00','2026-11-22 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(476,2,6,'2026-11-22 23:00:00','2026-11-23 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(477,2,6,'2026-11-23 23:00:00','2026-11-24 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(478,2,6,'2026-11-16 21:45:00','2026-11-17 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(479,2,6,'2026-11-17 21:45:00','2026-11-18 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(480,2,6,'2026-11-18 21:45:00','2026-11-19 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(481,2,6,'2026-11-19 21:45:00','2026-11-20 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(482,2,6,'2026-11-20 21:45:00','2026-11-21 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(483,2,6,'2026-11-21 21:45:00','2026-11-22 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(484,2,6,'2026-11-22 21:45:00','2026-11-23 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(485,2,6,'2026-11-23 21:45:00','2026-11-24 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(486,2,6,'2026-11-16 20:30:00','2026-11-16 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(487,2,6,'2026-11-17 20:30:00','2026-11-17 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(488,2,6,'2026-11-18 20:30:00','2026-11-18 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(489,2,6,'2026-11-19 20:30:00','2026-11-19 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(490,2,6,'2026-11-20 20:30:00','2026-11-20 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(491,2,6,'2026-11-21 20:30:00','2026-11-21 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(492,2,6,'2026-11-22 20:30:00','2026-11-22 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(493,2,6,'2026-11-23 20:30:00','2026-11-23 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(494,2,6,'2026-11-16 19:15:00','2026-11-16 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(495,2,6,'2026-11-17 19:15:00','2026-11-17 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(496,2,6,'2026-11-18 19:15:00','2026-11-18 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(497,2,6,'2026-11-19 19:15:00','2026-11-19 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(498,2,6,'2026-11-20 19:15:00','2026-11-20 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(499,2,6,'2026-11-21 19:15:00','2026-11-21 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(500,2,6,'2026-11-22 19:15:00','2026-11-22 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(501,2,6,'2026-11-23 19:15:00','2026-11-23 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(502,2,6,'2026-11-17 18:00:00','2026-11-17 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(503,2,6,'2026-11-18 18:00:00','2026-11-18 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(504,2,6,'2026-11-19 18:00:00','2026-11-19 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(505,2,6,'2026-11-20 18:00:00','2026-11-20 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(506,2,6,'2026-11-21 18:00:00','2026-11-21 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(507,2,6,'2026-11-22 18:00:00','2026-11-22 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(508,2,6,'2026-11-23 18:00:00','2026-11-23 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(509,2,6,'2026-11-17 15:45:00','2026-11-17 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(510,2,6,'2026-11-18 15:45:00','2026-11-18 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(511,2,6,'2026-11-19 15:45:00','2026-11-19 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(512,2,6,'2026-11-20 15:45:00','2026-11-20 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(513,2,6,'2026-11-21 15:45:00','2026-11-21 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(514,2,6,'2026-11-22 15:45:00','2026-11-22 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(515,2,6,'2026-11-23 15:45:00','2026-11-23 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(516,2,6,'2026-11-17 13:30:00','2026-11-17 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(517,2,6,'2026-11-18 13:30:00','2026-11-18 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(518,2,6,'2026-11-19 13:30:00','2026-11-19 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(519,2,6,'2026-11-20 13:30:00','2026-11-20 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(520,2,6,'2026-11-21 13:30:00','2026-11-21 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(521,2,6,'2026-11-22 13:30:00','2026-11-22 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(522,2,6,'2026-11-23 13:30:00','2026-11-23 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(523,2,6,'2026-11-17 11:15:00','2026-11-17 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(524,2,6,'2026-11-18 11:15:00','2026-11-18 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(525,2,6,'2026-11-19 11:15:00','2026-11-19 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(526,2,6,'2026-11-20 11:15:00','2026-11-20 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(527,2,6,'2026-11-21 11:15:00','2026-11-21 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(528,2,6,'2026-11-22 11:15:00','2026-11-22 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(529,2,6,'2026-11-23 11:15:00','2026-11-23 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(530,2,6,'2026-11-17 09:00:00','2026-11-17 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(531,2,6,'2026-11-18 09:00:00','2026-11-18 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(532,2,6,'2026-11-19 09:00:00','2026-11-19 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(533,2,6,'2026-11-20 09:00:00','2026-11-20 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(534,2,6,'2026-11-21 09:00:00','2026-11-21 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(535,2,6,'2026-11-22 09:00:00','2026-11-22 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(536,2,6,'2026-11-23 09:00:00','2026-11-23 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(537,3,7,'2026-11-16 23:00:00','2026-11-17 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(538,3,7,'2026-11-17 23:00:00','2026-11-18 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(539,3,7,'2026-11-18 23:00:00','2026-11-19 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(540,3,7,'2026-11-19 23:00:00','2026-11-20 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(541,3,7,'2026-11-20 23:00:00','2026-11-21 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(542,3,7,'2026-11-21 23:00:00','2026-11-22 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(543,3,7,'2026-11-22 23:00:00','2026-11-23 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(544,3,7,'2026-11-23 23:00:00','2026-11-24 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(545,3,7,'2026-11-16 21:45:00','2026-11-17 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(546,3,7,'2026-11-17 21:45:00','2026-11-18 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(547,3,7,'2026-11-18 21:45:00','2026-11-19 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(548,3,7,'2026-11-19 21:45:00','2026-11-20 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(549,3,7,'2026-11-20 21:45:00','2026-11-21 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(550,3,7,'2026-11-21 21:45:00','2026-11-22 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(551,3,7,'2026-11-22 21:45:00','2026-11-23 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(552,3,7,'2026-11-23 21:45:00','2026-11-24 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(553,3,7,'2026-11-16 20:30:00','2026-11-16 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(554,3,7,'2026-11-17 20:30:00','2026-11-17 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(555,3,7,'2026-11-18 20:30:00','2026-11-18 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(556,3,7,'2026-11-19 20:30:00','2026-11-19 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(557,3,7,'2026-11-20 20:30:00','2026-11-20 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(558,3,7,'2026-11-21 20:30:00','2026-11-21 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(559,3,7,'2026-11-22 20:30:00','2026-11-22 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(560,3,7,'2026-11-23 20:30:00','2026-11-23 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(561,3,7,'2026-11-16 19:15:00','2026-11-16 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(562,3,7,'2026-11-17 19:15:00','2026-11-17 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(563,3,7,'2026-11-18 19:15:00','2026-11-18 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(564,3,7,'2026-11-19 19:15:00','2026-11-19 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(565,3,7,'2026-11-20 19:15:00','2026-11-20 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(566,3,7,'2026-11-21 19:15:00','2026-11-21 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(567,3,7,'2026-11-22 19:15:00','2026-11-22 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(568,3,7,'2026-11-23 19:15:00','2026-11-23 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(569,3,7,'2026-11-17 18:00:00','2026-11-17 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(570,3,7,'2026-11-18 18:00:00','2026-11-18 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(571,3,7,'2026-11-19 18:00:00','2026-11-19 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(572,3,7,'2026-11-20 18:00:00','2026-11-20 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(573,3,7,'2026-11-21 18:00:00','2026-11-21 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(574,3,7,'2026-11-22 18:00:00','2026-11-22 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(575,3,7,'2026-11-23 18:00:00','2026-11-23 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(576,3,7,'2026-11-17 15:45:00','2026-11-17 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(577,3,7,'2026-11-18 15:45:00','2026-11-18 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(578,3,7,'2026-11-19 15:45:00','2026-11-19 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(579,3,7,'2026-11-20 15:45:00','2026-11-20 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(580,3,7,'2026-11-21 15:45:00','2026-11-21 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(581,3,7,'2026-11-22 15:45:00','2026-11-22 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(582,3,7,'2026-11-23 15:45:00','2026-11-23 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(583,3,7,'2026-11-17 13:30:00','2026-11-17 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(584,3,7,'2026-11-18 13:30:00','2026-11-18 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(585,3,7,'2026-11-19 13:30:00','2026-11-19 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(586,3,7,'2026-11-20 13:30:00','2026-11-20 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(587,3,7,'2026-11-21 13:30:00','2026-11-21 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(588,3,7,'2026-11-22 13:30:00','2026-11-22 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(589,3,7,'2026-11-23 13:30:00','2026-11-23 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(590,3,7,'2026-11-17 11:15:00','2026-11-17 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(591,3,7,'2026-11-18 11:15:00','2026-11-18 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(592,3,7,'2026-11-19 11:15:00','2026-11-19 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(593,3,7,'2026-11-20 11:15:00','2026-11-20 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(594,3,7,'2026-11-21 11:15:00','2026-11-21 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(595,3,7,'2026-11-22 11:15:00','2026-11-22 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(596,3,7,'2026-11-23 11:15:00','2026-11-23 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(597,3,7,'2026-11-17 09:00:00','2026-11-17 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(598,3,7,'2026-11-18 09:00:00','2026-11-18 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(599,3,7,'2026-11-19 09:00:00','2026-11-19 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(600,3,7,'2026-11-20 09:00:00','2026-11-20 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(601,3,7,'2026-11-21 09:00:00','2026-11-21 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(602,3,7,'2026-11-22 09:00:00','2026-11-22 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(603,3,7,'2026-11-23 09:00:00','2026-11-23 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(604,4,8,'2026-11-16 23:00:00','2026-11-17 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(605,4,8,'2026-11-17 23:00:00','2026-11-18 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(606,4,8,'2026-11-18 23:00:00','2026-11-19 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(607,4,8,'2026-11-19 23:00:00','2026-11-20 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(608,4,8,'2026-11-20 23:00:00','2026-11-21 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(609,4,8,'2026-11-21 23:00:00','2026-11-22 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(610,4,8,'2026-11-22 23:00:00','2026-11-23 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(611,4,8,'2026-11-23 23:00:00','2026-11-24 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(612,4,8,'2026-11-16 21:45:00','2026-11-16 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(613,4,8,'2026-11-17 21:45:00','2026-11-17 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(614,4,8,'2026-11-18 21:45:00','2026-11-18 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(615,4,8,'2026-11-19 21:45:00','2026-11-19 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(616,4,8,'2026-11-20 21:45:00','2026-11-20 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(617,4,8,'2026-11-21 21:45:00','2026-11-21 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(618,4,8,'2026-11-22 21:45:00','2026-11-22 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(619,4,8,'2026-11-23 21:45:00','2026-11-23 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(620,4,8,'2026-11-16 20:30:00','2026-11-16 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(621,4,8,'2026-11-17 20:30:00','2026-11-17 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(622,4,8,'2026-11-18 20:30:00','2026-11-18 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(623,4,8,'2026-11-19 20:30:00','2026-11-19 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(624,4,8,'2026-11-20 20:30:00','2026-11-20 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(625,4,8,'2026-11-21 20:30:00','2026-11-21 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(626,4,8,'2026-11-22 20:30:00','2026-11-22 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(627,4,8,'2026-11-23 20:30:00','2026-11-23 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(628,4,8,'2026-11-16 19:15:00','2026-11-16 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(629,4,8,'2026-11-17 19:15:00','2026-11-17 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(630,4,8,'2026-11-18 19:15:00','2026-11-18 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(631,4,8,'2026-11-19 19:15:00','2026-11-19 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(632,4,8,'2026-11-20 19:15:00','2026-11-20 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(633,4,8,'2026-11-21 19:15:00','2026-11-21 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(634,4,8,'2026-11-22 19:15:00','2026-11-22 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(635,4,8,'2026-11-23 19:15:00','2026-11-23 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(636,4,8,'2026-11-17 18:00:00','2026-11-17 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(637,4,8,'2026-11-18 18:00:00','2026-11-18 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(638,4,8,'2026-11-19 18:00:00','2026-11-19 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(639,4,8,'2026-11-20 18:00:00','2026-11-20 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(640,4,8,'2026-11-21 18:00:00','2026-11-21 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(641,4,8,'2026-11-22 18:00:00','2026-11-22 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(642,4,8,'2026-11-23 18:00:00','2026-11-23 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(643,4,8,'2026-11-17 15:45:00','2026-11-17 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(644,4,8,'2026-11-18 15:45:00','2026-11-18 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(645,4,8,'2026-11-19 15:45:00','2026-11-19 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(646,4,8,'2026-11-20 15:45:00','2026-11-20 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(647,4,8,'2026-11-21 15:45:00','2026-11-21 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(648,4,8,'2026-11-22 15:45:00','2026-11-22 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(649,4,8,'2026-11-23 15:45:00','2026-11-23 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(650,4,8,'2026-11-17 13:30:00','2026-11-17 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(651,4,8,'2026-11-18 13:30:00','2026-11-18 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(652,4,8,'2026-11-19 13:30:00','2026-11-19 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(653,4,8,'2026-11-20 13:30:00','2026-11-20 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(654,4,8,'2026-11-21 13:30:00','2026-11-21 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(655,4,8,'2026-11-22 13:30:00','2026-11-22 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(656,4,8,'2026-11-23 13:30:00','2026-11-23 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(657,4,8,'2026-11-17 11:15:00','2026-11-17 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(658,4,8,'2026-11-18 11:15:00','2026-11-18 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(659,4,8,'2026-11-19 11:15:00','2026-11-19 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(660,4,8,'2026-11-20 11:15:00','2026-11-20 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(661,4,8,'2026-11-21 11:15:00','2026-11-21 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(662,4,8,'2026-11-22 11:15:00','2026-11-22 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(663,4,8,'2026-11-23 11:15:00','2026-11-23 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(664,4,8,'2026-11-17 09:00:00','2026-11-17 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(665,4,8,'2026-11-18 09:00:00','2026-11-18 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(666,4,8,'2026-11-19 09:00:00','2026-11-19 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(667,4,8,'2026-11-20 09:00:00','2026-11-20 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(668,4,8,'2026-11-21 09:00:00','2026-11-21 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(669,4,8,'2026-11-22 09:00:00','2026-11-22 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(670,4,8,'2026-11-23 09:00:00','2026-11-23 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(671,5,9,'2026-11-16 23:00:00','2026-11-17 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(672,1,9,'2026-11-16 23:00:00','2026-11-17 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(673,5,9,'2026-11-17 23:00:00','2026-11-18 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(674,1,9,'2026-11-17 23:00:00','2026-11-18 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(675,5,9,'2026-11-18 23:00:00','2026-11-19 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(676,1,9,'2026-11-18 23:00:00','2026-11-19 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(677,5,9,'2026-11-19 23:00:00','2026-11-20 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(678,1,9,'2026-11-19 23:00:00','2026-11-20 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(679,5,9,'2026-11-20 23:00:00','2026-11-21 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(680,1,9,'2026-11-20 23:00:00','2026-11-21 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(681,5,9,'2026-11-21 23:00:00','2026-11-22 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(682,1,9,'2026-11-21 23:00:00','2026-11-22 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(683,5,9,'2026-11-22 23:00:00','2026-11-23 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(684,1,9,'2026-11-22 23:00:00','2026-11-23 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(685,5,9,'2026-11-23 23:00:00','2026-11-24 01:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(686,1,9,'2026-11-23 23:00:00','2026-11-24 01:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(687,5,9,'2026-11-16 21:45:00','2026-11-17 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(688,1,9,'2026-11-16 21:45:00','2026-11-16 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(689,5,9,'2026-11-17 21:45:00','2026-11-18 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(690,1,9,'2026-11-17 21:45:00','2026-11-17 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(691,5,9,'2026-11-18 21:45:00','2026-11-19 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(692,1,9,'2026-11-18 21:45:00','2026-11-18 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(693,5,9,'2026-11-19 21:45:00','2026-11-20 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(694,1,9,'2026-11-19 21:45:00','2026-11-19 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(695,5,9,'2026-11-20 21:45:00','2026-11-21 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(696,1,9,'2026-11-20 21:45:00','2026-11-20 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(697,5,9,'2026-11-21 21:45:00','2026-11-22 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(698,1,9,'2026-11-21 21:45:00','2026-11-21 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(699,5,9,'2026-11-22 21:45:00','2026-11-23 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(700,1,9,'2026-11-22 21:45:00','2026-11-22 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(701,5,9,'2026-11-23 21:45:00','2026-11-24 00:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(702,1,9,'2026-11-23 21:45:00','2026-11-23 23:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(703,5,9,'2026-11-16 20:30:00','2026-11-16 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(704,1,9,'2026-11-16 20:30:00','2026-11-16 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(705,5,9,'2026-11-17 20:30:00','2026-11-17 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(706,1,9,'2026-11-17 20:30:00','2026-11-17 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(707,5,9,'2026-11-18 20:30:00','2026-11-18 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(708,1,9,'2026-11-18 20:30:00','2026-11-18 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(709,5,9,'2026-11-19 20:30:00','2026-11-19 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(710,1,9,'2026-11-19 20:30:00','2026-11-19 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(711,5,9,'2026-11-20 20:30:00','2026-11-20 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(712,1,9,'2026-11-20 20:30:00','2026-11-20 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(713,5,9,'2026-11-21 20:30:00','2026-11-21 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(714,1,9,'2026-11-21 20:30:00','2026-11-21 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(715,5,9,'2026-11-22 20:30:00','2026-11-22 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(716,1,9,'2026-11-22 20:30:00','2026-11-22 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(717,5,9,'2026-11-23 20:30:00','2026-11-23 22:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(718,1,9,'2026-11-23 20:30:00','2026-11-23 22:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(719,5,9,'2026-11-16 19:15:00','2026-11-16 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(720,1,9,'2026-11-16 19:15:00','2026-11-16 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(721,5,9,'2026-11-17 19:15:00','2026-11-17 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(722,1,9,'2026-11-17 19:15:00','2026-11-17 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(723,5,9,'2026-11-18 19:15:00','2026-11-18 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(724,1,9,'2026-11-18 19:15:00','2026-11-18 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(725,5,9,'2026-11-19 19:15:00','2026-11-19 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(726,1,9,'2026-11-19 19:15:00','2026-11-19 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(727,5,9,'2026-11-20 19:15:00','2026-11-20 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(728,1,9,'2026-11-20 19:15:00','2026-11-20 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(729,5,9,'2026-11-21 19:15:00','2026-11-21 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(730,1,9,'2026-11-21 19:15:00','2026-11-21 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(731,5,9,'2026-11-22 19:15:00','2026-11-22 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(732,1,9,'2026-11-22 19:15:00','2026-11-22 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(733,5,9,'2026-11-23 19:15:00','2026-11-23 21:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(734,1,9,'2026-11-23 19:15:00','2026-11-23 21:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(735,5,9,'2026-11-17 18:00:00','2026-11-17 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(736,1,9,'2026-11-17 18:00:00','2026-11-17 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(737,5,9,'2026-11-18 18:00:00','2026-11-18 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(738,1,9,'2026-11-18 18:00:00','2026-11-18 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(739,5,9,'2026-11-19 18:00:00','2026-11-19 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(740,1,9,'2026-11-19 18:00:00','2026-11-19 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(741,5,9,'2026-11-20 18:00:00','2026-11-20 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(742,1,9,'2026-11-20 18:00:00','2026-11-20 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(743,5,9,'2026-11-21 18:00:00','2026-11-21 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(744,1,9,'2026-11-21 18:00:00','2026-11-21 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(745,5,9,'2026-11-22 18:00:00','2026-11-22 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(746,1,9,'2026-11-22 18:00:00','2026-11-22 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(747,5,9,'2026-11-23 18:00:00','2026-11-23 20:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(748,1,9,'2026-11-23 18:00:00','2026-11-23 20:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(749,5,9,'2026-11-17 15:45:00','2026-11-17 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(750,1,9,'2026-11-17 15:45:00','2026-11-17 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(751,5,9,'2026-11-18 15:45:00','2026-11-18 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(752,1,9,'2026-11-18 15:45:00','2026-11-18 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(753,5,9,'2026-11-19 15:45:00','2026-11-19 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(754,1,9,'2026-11-19 15:45:00','2026-11-19 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(755,5,9,'2026-11-20 15:45:00','2026-11-20 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(756,1,9,'2026-11-20 15:45:00','2026-11-20 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(757,5,9,'2026-11-21 15:45:00','2026-11-21 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(758,1,9,'2026-11-21 15:45:00','2026-11-21 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(759,5,9,'2026-11-22 15:45:00','2026-11-22 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(760,1,9,'2026-11-22 15:45:00','2026-11-22 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(761,5,9,'2026-11-23 15:45:00','2026-11-23 18:11:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(762,1,9,'2026-11-23 15:45:00','2026-11-23 17:59:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(763,5,9,'2026-11-17 13:30:00','2026-11-17 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(764,1,9,'2026-11-17 13:30:00','2026-11-17 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(765,5,9,'2026-11-18 13:30:00','2026-11-18 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(766,1,9,'2026-11-18 13:30:00','2026-11-18 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(767,5,9,'2026-11-19 13:30:00','2026-11-19 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(768,1,9,'2026-11-19 13:30:00','2026-11-19 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(769,5,9,'2026-11-20 13:30:00','2026-11-20 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(770,1,9,'2026-11-20 13:30:00','2026-11-20 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(771,5,9,'2026-11-21 13:30:00','2026-11-21 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(772,1,9,'2026-11-21 13:30:00','2026-11-21 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(773,5,9,'2026-11-22 13:30:00','2026-11-22 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(774,1,9,'2026-11-22 13:30:00','2026-11-22 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(775,5,9,'2026-11-23 13:30:00','2026-11-23 15:56:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(776,1,9,'2026-11-23 13:30:00','2026-11-23 15:44:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(777,5,9,'2026-11-17 11:15:00','2026-11-17 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(778,1,9,'2026-11-17 11:15:00','2026-11-17 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(779,5,9,'2026-11-18 11:15:00','2026-11-18 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(780,1,9,'2026-11-18 11:15:00','2026-11-18 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(781,5,9,'2026-11-19 11:15:00','2026-11-19 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(782,1,9,'2026-11-19 11:15:00','2026-11-19 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(783,5,9,'2026-11-20 11:15:00','2026-11-20 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(784,1,9,'2026-11-20 11:15:00','2026-11-20 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(785,5,9,'2026-11-21 11:15:00','2026-11-21 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(786,1,9,'2026-11-21 11:15:00','2026-11-21 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(787,5,9,'2026-11-22 11:15:00','2026-11-22 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(788,1,9,'2026-11-22 11:15:00','2026-11-22 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(789,5,9,'2026-11-23 11:15:00','2026-11-23 13:41:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(790,1,9,'2026-11-23 11:15:00','2026-11-23 13:29:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(791,5,9,'2026-11-17 09:00:00','2026-11-17 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(792,1,9,'2026-11-17 09:00:00','2026-11-17 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(793,5,9,'2026-11-18 09:00:00','2026-11-18 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(794,1,9,'2026-11-18 09:00:00','2026-11-18 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(795,5,9,'2026-11-19 09:00:00','2026-11-19 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(796,1,9,'2026-11-19 09:00:00','2026-11-19 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(797,5,9,'2026-11-20 09:00:00','2026-11-20 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(798,1,9,'2026-11-20 09:00:00','2026-11-20 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(799,5,9,'2026-11-21 09:00:00','2026-11-21 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(800,1,9,'2026-11-21 09:00:00','2026-11-21 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(801,5,9,'2026-11-22 09:00:00','2026-11-22 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(802,1,9,'2026-11-22 09:00:00','2026-11-22 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(803,5,9,'2026-11-23 09:00:00','2026-11-23 11:26:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(804,1,9,'2026-11-23 09:00:00','2026-11-23 11:14:00',9000.00,'ACTIVE','2026-11-16 19:01:25'),(805,2,10,'2026-11-16 23:00:00','2026-11-17 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(806,2,10,'2026-11-17 23:00:00','2026-11-18 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(807,2,10,'2026-11-18 23:00:00','2026-11-19 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(808,2,10,'2026-11-19 23:00:00','2026-11-20 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(809,2,10,'2026-11-20 23:00:00','2026-11-21 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(810,2,10,'2026-11-21 23:00:00','2026-11-22 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(811,2,10,'2026-11-22 23:00:00','2026-11-23 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(812,2,10,'2026-11-23 23:00:00','2026-11-24 02:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(813,2,10,'2026-11-16 21:45:00','2026-11-17 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(814,2,10,'2026-11-17 21:45:00','2026-11-18 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(815,2,10,'2026-11-18 21:45:00','2026-11-19 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(816,2,10,'2026-11-19 21:45:00','2026-11-20 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(817,2,10,'2026-11-20 21:45:00','2026-11-21 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(818,2,10,'2026-11-21 21:45:00','2026-11-22 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(819,2,10,'2026-11-22 21:45:00','2026-11-23 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(820,2,10,'2026-11-23 21:45:00','2026-11-24 00:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(821,2,10,'2026-11-16 20:30:00','2026-11-16 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(822,2,10,'2026-11-17 20:30:00','2026-11-17 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(823,2,10,'2026-11-18 20:30:00','2026-11-18 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(824,2,10,'2026-11-19 20:30:00','2026-11-19 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(825,2,10,'2026-11-20 20:30:00','2026-11-20 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(826,2,10,'2026-11-21 20:30:00','2026-11-21 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(827,2,10,'2026-11-22 20:30:00','2026-11-22 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(828,2,10,'2026-11-23 20:30:00','2026-11-23 23:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(829,2,10,'2026-11-16 19:15:00','2026-11-16 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(830,2,10,'2026-11-17 19:15:00','2026-11-17 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(831,2,10,'2026-11-18 19:15:00','2026-11-18 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(832,2,10,'2026-11-19 19:15:00','2026-11-19 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(833,2,10,'2026-11-20 19:15:00','2026-11-20 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(834,2,10,'2026-11-21 19:15:00','2026-11-21 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(835,2,10,'2026-11-22 19:15:00','2026-11-22 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(836,2,10,'2026-11-23 19:15:00','2026-11-23 22:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(837,2,10,'2026-11-17 18:00:00','2026-11-17 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(838,2,10,'2026-11-18 18:00:00','2026-11-18 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(839,2,10,'2026-11-19 18:00:00','2026-11-19 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(840,2,10,'2026-11-20 18:00:00','2026-11-20 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(841,2,10,'2026-11-21 18:00:00','2026-11-21 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(842,2,10,'2026-11-22 18:00:00','2026-11-22 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(843,2,10,'2026-11-23 18:00:00','2026-11-23 21:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(844,2,10,'2026-11-17 15:45:00','2026-11-17 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(845,2,10,'2026-11-18 15:45:00','2026-11-18 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(846,2,10,'2026-11-19 15:45:00','2026-11-19 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(847,2,10,'2026-11-20 15:45:00','2026-11-20 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(848,2,10,'2026-11-21 15:45:00','2026-11-21 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(849,2,10,'2026-11-22 15:45:00','2026-11-22 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(850,2,10,'2026-11-23 15:45:00','2026-11-23 18:46:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(851,2,10,'2026-11-17 13:30:00','2026-11-17 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(852,2,10,'2026-11-18 13:30:00','2026-11-18 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(853,2,10,'2026-11-19 13:30:00','2026-11-19 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(854,2,10,'2026-11-20 13:30:00','2026-11-20 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(855,2,10,'2026-11-21 13:30:00','2026-11-21 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(856,2,10,'2026-11-22 13:30:00','2026-11-22 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(857,2,10,'2026-11-23 13:30:00','2026-11-23 16:31:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(858,2,10,'2026-11-17 11:15:00','2026-11-17 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(859,2,10,'2026-11-18 11:15:00','2026-11-18 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(860,2,10,'2026-11-19 11:15:00','2026-11-19 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(861,2,10,'2026-11-20 11:15:00','2026-11-20 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(862,2,10,'2026-11-21 11:15:00','2026-11-21 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(863,2,10,'2026-11-22 11:15:00','2026-11-22 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(864,2,10,'2026-11-23 11:15:00','2026-11-23 14:16:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(865,2,10,'2026-11-17 09:00:00','2026-11-17 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(866,2,10,'2026-11-18 09:00:00','2026-11-18 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(867,2,10,'2026-11-19 09:00:00','2026-11-19 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(868,2,10,'2026-11-20 09:00:00','2026-11-20 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(869,2,10,'2026-11-21 09:00:00','2026-11-21 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(870,2,10,'2026-11-22 09:00:00','2026-11-22 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(871,2,10,'2026-11-23 09:00:00','2026-11-23 12:01:00',14000.00,'ACTIVE','2026-11-16 19:01:25'),(872,3,11,'2026-11-16 23:00:00','2026-11-17 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(873,3,11,'2026-11-17 23:00:00','2026-11-18 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(874,3,11,'2026-11-18 23:00:00','2026-11-19 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(875,3,11,'2026-11-19 23:00:00','2026-11-20 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(876,3,11,'2026-11-20 23:00:00','2026-11-21 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(877,3,11,'2026-11-21 23:00:00','2026-11-22 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(878,3,11,'2026-11-22 23:00:00','2026-11-23 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(879,3,11,'2026-11-23 23:00:00','2026-11-24 01:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(880,3,11,'2026-11-16 21:45:00','2026-11-17 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(881,3,11,'2026-11-17 21:45:00','2026-11-18 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(882,3,11,'2026-11-18 21:45:00','2026-11-19 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(883,3,11,'2026-11-19 21:45:00','2026-11-20 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(884,3,11,'2026-11-20 21:45:00','2026-11-21 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(885,3,11,'2026-11-21 21:45:00','2026-11-22 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(886,3,11,'2026-11-22 21:45:00','2026-11-23 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(887,3,11,'2026-11-23 21:45:00','2026-11-24 00:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(888,3,11,'2026-11-16 20:30:00','2026-11-16 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(889,3,11,'2026-11-17 20:30:00','2026-11-17 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(890,3,11,'2026-11-18 20:30:00','2026-11-18 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(891,3,11,'2026-11-19 20:30:00','2026-11-19 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(892,3,11,'2026-11-20 20:30:00','2026-11-20 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(893,3,11,'2026-11-21 20:30:00','2026-11-21 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(894,3,11,'2026-11-22 20:30:00','2026-11-22 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(895,3,11,'2026-11-23 20:30:00','2026-11-23 22:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(896,3,11,'2026-11-16 19:15:00','2026-11-16 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(897,3,11,'2026-11-17 19:15:00','2026-11-17 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(898,3,11,'2026-11-18 19:15:00','2026-11-18 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(899,3,11,'2026-11-19 19:15:00','2026-11-19 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(900,3,11,'2026-11-20 19:15:00','2026-11-20 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(901,3,11,'2026-11-21 19:15:00','2026-11-21 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(902,3,11,'2026-11-22 19:15:00','2026-11-22 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(903,3,11,'2026-11-23 19:15:00','2026-11-23 21:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(904,3,11,'2026-11-17 18:00:00','2026-11-17 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(905,3,11,'2026-11-18 18:00:00','2026-11-18 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(906,3,11,'2026-11-19 18:00:00','2026-11-19 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(907,3,11,'2026-11-20 18:00:00','2026-11-20 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(908,3,11,'2026-11-21 18:00:00','2026-11-21 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(909,3,11,'2026-11-22 18:00:00','2026-11-22 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(910,3,11,'2026-11-23 18:00:00','2026-11-23 20:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(911,3,11,'2026-11-17 15:45:00','2026-11-17 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(912,3,11,'2026-11-18 15:45:00','2026-11-18 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(913,3,11,'2026-11-19 15:45:00','2026-11-19 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(914,3,11,'2026-11-20 15:45:00','2026-11-20 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(915,3,11,'2026-11-21 15:45:00','2026-11-21 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(916,3,11,'2026-11-22 15:45:00','2026-11-22 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(917,3,11,'2026-11-23 15:45:00','2026-11-23 18:08:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(918,3,11,'2026-11-17 13:30:00','2026-11-17 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(919,3,11,'2026-11-18 13:30:00','2026-11-18 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(920,3,11,'2026-11-19 13:30:00','2026-11-19 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(921,3,11,'2026-11-20 13:30:00','2026-11-20 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(922,3,11,'2026-11-21 13:30:00','2026-11-21 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(923,3,11,'2026-11-22 13:30:00','2026-11-22 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(924,3,11,'2026-11-23 13:30:00','2026-11-23 15:53:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(925,3,11,'2026-11-17 11:15:00','2026-11-17 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(926,3,11,'2026-11-18 11:15:00','2026-11-18 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(927,3,11,'2026-11-19 11:15:00','2026-11-19 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(928,3,11,'2026-11-20 11:15:00','2026-11-20 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(929,3,11,'2026-11-21 11:15:00','2026-11-21 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(930,3,11,'2026-11-22 11:15:00','2026-11-22 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(931,3,11,'2026-11-23 11:15:00','2026-11-23 13:38:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(932,3,11,'2026-11-17 09:00:00','2026-11-17 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(933,3,11,'2026-11-18 09:00:00','2026-11-18 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(934,3,11,'2026-11-19 09:00:00','2026-11-19 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(935,3,11,'2026-11-20 09:00:00','2026-11-20 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(936,3,11,'2026-11-21 09:00:00','2026-11-21 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(937,3,11,'2026-11-22 09:00:00','2026-11-22 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(938,3,11,'2026-11-23 09:00:00','2026-11-23 11:23:00',13000.00,'ACTIVE','2026-11-16 19:01:25'),(939,4,12,'2026-11-16 23:00:00','2026-11-17 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(940,4,12,'2026-11-17 23:00:00','2026-11-18 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(941,4,12,'2026-11-18 23:00:00','2026-11-19 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(942,4,12,'2026-11-19 23:00:00','2026-11-20 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(943,4,12,'2026-11-20 23:00:00','2026-11-21 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(944,4,12,'2026-11-21 23:00:00','2026-11-22 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(945,4,12,'2026-11-22 23:00:00','2026-11-23 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(946,4,12,'2026-11-23 23:00:00','2026-11-24 00:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(947,4,12,'2026-11-16 21:45:00','2026-11-16 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(948,4,12,'2026-11-17 21:45:00','2026-11-17 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(949,4,12,'2026-11-18 21:45:00','2026-11-18 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(950,4,12,'2026-11-19 21:45:00','2026-11-19 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(951,4,12,'2026-11-20 21:45:00','2026-11-20 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(952,4,12,'2026-11-21 21:45:00','2026-11-21 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(953,4,12,'2026-11-22 21:45:00','2026-11-22 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(954,4,12,'2026-11-23 21:45:00','2026-11-23 23:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(955,4,12,'2026-11-16 20:30:00','2026-11-16 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(956,4,12,'2026-11-17 20:30:00','2026-11-17 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(957,4,12,'2026-11-18 20:30:00','2026-11-18 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(958,4,12,'2026-11-19 20:30:00','2026-11-19 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(959,4,12,'2026-11-20 20:30:00','2026-11-20 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(960,4,12,'2026-11-21 20:30:00','2026-11-21 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(961,4,12,'2026-11-22 20:30:00','2026-11-22 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(962,4,12,'2026-11-23 20:30:00','2026-11-23 22:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(963,4,12,'2026-11-16 19:15:00','2026-11-16 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(964,4,12,'2026-11-17 19:15:00','2026-11-17 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(965,4,12,'2026-11-18 19:15:00','2026-11-18 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(966,4,12,'2026-11-19 19:15:00','2026-11-19 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(967,4,12,'2026-11-20 19:15:00','2026-11-20 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(968,4,12,'2026-11-21 19:15:00','2026-11-21 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(969,4,12,'2026-11-22 19:15:00','2026-11-22 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(970,4,12,'2026-11-23 19:15:00','2026-11-23 21:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(971,4,12,'2026-11-17 18:00:00','2026-11-17 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(972,4,12,'2026-11-18 18:00:00','2026-11-18 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(973,4,12,'2026-11-19 18:00:00','2026-11-19 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(974,4,12,'2026-11-20 18:00:00','2026-11-20 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(975,4,12,'2026-11-21 18:00:00','2026-11-21 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(976,4,12,'2026-11-22 18:00:00','2026-11-22 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(977,4,12,'2026-11-23 18:00:00','2026-11-23 19:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(978,4,12,'2026-11-17 15:45:00','2026-11-17 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(979,4,12,'2026-11-18 15:45:00','2026-11-18 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(980,4,12,'2026-11-19 15:45:00','2026-11-19 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(981,4,12,'2026-11-20 15:45:00','2026-11-20 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(982,4,12,'2026-11-21 15:45:00','2026-11-21 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(983,4,12,'2026-11-22 15:45:00','2026-11-22 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(984,4,12,'2026-11-23 15:45:00','2026-11-23 17:34:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(985,4,12,'2026-11-17 13:30:00','2026-11-17 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(986,4,12,'2026-11-18 13:30:00','2026-11-18 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(987,4,12,'2026-11-19 13:30:00','2026-11-19 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(988,4,12,'2026-11-20 13:30:00','2026-11-20 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(989,4,12,'2026-11-21 13:30:00','2026-11-21 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(990,4,12,'2026-11-22 13:30:00','2026-11-22 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(991,4,12,'2026-11-23 13:30:00','2026-11-23 15:19:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(992,4,12,'2026-11-17 11:15:00','2026-11-17 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(993,4,12,'2026-11-18 11:15:00','2026-11-18 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(994,4,12,'2026-11-19 11:15:00','2026-11-19 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(995,4,12,'2026-11-20 11:15:00','2026-11-20 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(996,4,12,'2026-11-21 11:15:00','2026-11-21 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(997,4,12,'2026-11-22 11:15:00','2026-11-22 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(998,4,12,'2026-11-23 11:15:00','2026-11-23 13:04:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(999,4,12,'2026-11-17 09:00:00','2026-11-17 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1000,4,12,'2026-11-18 09:00:00','2026-11-18 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1001,4,12,'2026-11-19 09:00:00','2026-11-19 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1002,4,12,'2026-11-20 09:00:00','2026-11-20 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1003,4,12,'2026-11-21 09:00:00','2026-11-21 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1004,4,12,'2026-11-22 09:00:00','2026-11-22 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1005,4,12,'2026-11-23 09:00:00','2026-11-23 10:49:00',16000.00,'ACTIVE','2026-11-16 19:01:25'),(1024,2,1,'2026-11-16 23:00:00','2026-11-17 02:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1025,5,1,'2026-11-16 23:00:00','2026-11-17 01:26:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1026,2,1,'2026-11-16 22:30:00','2026-11-17 01:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1027,5,1,'2026-11-16 22:30:00','2026-11-17 00:56:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1028,2,1,'2026-11-16 22:00:00','2026-11-17 01:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1029,5,1,'2026-11-16 22:00:00','2026-11-17 00:26:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1030,2,1,'2026-11-16 21:30:00','2026-11-17 00:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1031,5,1,'2026-11-16 21:30:00','2026-11-16 23:56:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1032,2,1,'2026-11-16 21:00:00','2026-11-17 00:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1033,5,1,'2026-11-16 21:00:00','2026-11-16 23:26:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1034,2,1,'2026-11-16 20:30:00','2026-11-16 23:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1035,5,1,'2026-11-16 20:30:00','2026-11-16 22:56:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1036,2,1,'2026-11-16 20:00:00','2026-11-16 23:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1037,5,1,'2026-11-16 20:00:00','2026-11-16 22:26:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1038,2,1,'2026-11-16 19:30:00','2026-11-16 22:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1039,5,1,'2026-11-16 19:30:00','2026-11-16 21:56:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1040,2,1,'2026-11-16 19:00:00','2026-11-16 22:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1041,5,1,'2026-11-16 19:00:00','2026-11-16 21:26:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1042,1,2,'2026-11-16 23:00:00','2026-11-17 01:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1043,4,2,'2026-11-16 23:00:00','2026-11-17 00:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1044,1,2,'2026-11-16 22:30:00','2026-11-17 00:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1045,4,2,'2026-11-16 22:30:00','2026-11-17 00:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1046,1,2,'2026-11-16 22:00:00','2026-11-17 00:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1047,4,2,'2026-11-16 22:00:00','2026-11-16 23:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1048,1,2,'2026-11-16 21:30:00','2026-11-16 23:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1049,4,2,'2026-11-16 21:30:00','2026-11-16 23:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1050,1,2,'2026-11-16 21:00:00','2026-11-16 23:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1051,4,2,'2026-11-16 21:00:00','2026-11-16 22:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1052,1,2,'2026-11-16 20:30:00','2026-11-16 22:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1053,4,2,'2026-11-16 20:30:00','2026-11-16 22:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1054,1,2,'2026-11-16 20:00:00','2026-11-16 22:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1055,4,2,'2026-11-16 20:00:00','2026-11-16 21:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1056,1,2,'2026-11-16 19:30:00','2026-11-16 21:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1057,4,2,'2026-11-16 19:30:00','2026-11-16 21:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1058,1,2,'2026-11-16 19:00:00','2026-11-16 21:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1059,4,2,'2026-11-16 19:00:00','2026-11-16 20:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1060,3,3,'2026-11-16 23:00:00','2026-11-17 01:23:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1061,3,3,'2026-11-16 22:30:00','2026-11-17 00:53:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1062,3,3,'2026-11-16 22:00:00','2026-11-17 00:23:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1063,3,3,'2026-11-16 21:30:00','2026-11-16 23:53:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1064,3,3,'2026-11-16 21:00:00','2026-11-16 23:23:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1065,3,3,'2026-11-16 20:30:00','2026-11-16 22:53:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1066,3,3,'2026-11-16 20:00:00','2026-11-16 22:23:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1067,3,3,'2026-11-16 19:30:00','2026-11-16 21:53:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1068,3,3,'2026-11-16 19:00:00','2026-11-16 21:23:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1069,2,4,'2026-11-16 23:00:00','2026-11-17 02:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1070,5,4,'2026-11-16 23:00:00','2026-11-17 01:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1071,2,4,'2026-11-16 22:30:00','2026-11-17 01:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1072,5,4,'2026-11-16 22:30:00','2026-11-17 00:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1073,2,4,'2026-11-16 22:00:00','2026-11-17 01:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1074,5,4,'2026-11-16 22:00:00','2026-11-17 00:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1075,2,4,'2026-11-16 21:30:00','2026-11-17 00:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1076,5,4,'2026-11-16 21:30:00','2026-11-16 23:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1077,2,4,'2026-11-16 21:00:00','2026-11-17 00:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1078,5,4,'2026-11-16 21:00:00','2026-11-16 23:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1079,2,4,'2026-11-16 20:30:00','2026-11-16 23:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1080,5,4,'2026-11-16 20:30:00','2026-11-16 22:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1081,2,4,'2026-11-16 20:00:00','2026-11-16 23:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1082,5,4,'2026-11-16 20:00:00','2026-11-16 22:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1083,2,4,'2026-11-16 19:30:00','2026-11-16 22:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1084,5,4,'2026-11-16 19:30:00','2026-11-16 21:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1085,2,4,'2026-11-16 19:00:00','2026-11-16 22:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1086,5,4,'2026-11-16 19:00:00','2026-11-16 21:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1087,1,5,'2026-11-16 23:00:00','2026-11-17 01:14:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1088,4,5,'2026-11-16 23:00:00','2026-11-17 00:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1089,1,5,'2026-11-16 22:30:00','2026-11-17 00:44:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1090,4,5,'2026-11-16 22:30:00','2026-11-17 00:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1091,1,5,'2026-11-16 22:00:00','2026-11-17 00:14:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1092,4,5,'2026-11-16 22:00:00','2026-11-16 23:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1093,1,5,'2026-11-16 21:30:00','2026-11-16 23:44:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1094,4,5,'2026-11-16 21:30:00','2026-11-16 23:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1095,1,5,'2026-11-16 21:00:00','2026-11-16 23:14:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1096,4,5,'2026-11-16 21:00:00','2026-11-16 22:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1097,1,5,'2026-11-16 20:30:00','2026-11-16 22:44:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1098,4,5,'2026-11-16 20:30:00','2026-11-16 22:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1099,1,5,'2026-11-16 20:00:00','2026-11-16 22:14:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1100,4,5,'2026-11-16 20:00:00','2026-11-16 21:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1101,1,5,'2026-11-16 19:30:00','2026-11-16 21:44:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1102,4,5,'2026-11-16 19:30:00','2026-11-16 21:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1103,1,5,'2026-11-16 19:00:00','2026-11-16 21:14:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1104,4,5,'2026-11-16 19:00:00','2026-11-16 20:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1105,3,6,'2026-11-16 23:00:00','2026-11-17 01:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1106,3,6,'2026-11-16 22:30:00','2026-11-17 00:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1107,3,6,'2026-11-16 22:00:00','2026-11-17 00:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1108,3,6,'2026-11-16 21:30:00','2026-11-16 23:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1109,3,6,'2026-11-16 21:00:00','2026-11-16 23:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1110,3,6,'2026-11-16 20:30:00','2026-11-16 22:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1111,3,6,'2026-11-16 20:00:00','2026-11-16 22:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1112,3,6,'2026-11-16 19:30:00','2026-11-16 21:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1113,3,6,'2026-11-16 19:00:00','2026-11-16 21:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1114,2,7,'2026-11-16 23:00:00','2026-11-17 02:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1115,5,7,'2026-11-16 23:00:00','2026-11-17 01:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1116,2,7,'2026-11-16 22:30:00','2026-11-17 01:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1117,5,7,'2026-11-16 22:30:00','2026-11-17 00:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1118,2,7,'2026-11-16 22:00:00','2026-11-17 01:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1119,5,7,'2026-11-16 22:00:00','2026-11-17 00:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1120,2,7,'2026-11-16 21:30:00','2026-11-17 00:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1121,5,7,'2026-11-16 21:30:00','2026-11-16 23:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1122,2,7,'2026-11-16 21:00:00','2026-11-17 00:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1123,5,7,'2026-11-16 21:00:00','2026-11-16 23:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1124,2,7,'2026-11-16 20:30:00','2026-11-16 23:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1125,5,7,'2026-11-16 20:30:00','2026-11-16 22:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1126,2,7,'2026-11-16 20:00:00','2026-11-16 23:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1127,5,7,'2026-11-16 20:00:00','2026-11-16 22:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1128,2,7,'2026-11-16 19:30:00','2026-11-16 22:31:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1129,5,7,'2026-11-16 19:30:00','2026-11-16 21:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1130,2,7,'2026-11-16 19:00:00','2026-11-16 22:01:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1131,5,7,'2026-11-16 19:00:00','2026-11-16 21:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1132,1,8,'2026-11-16 23:00:00','2026-11-17 01:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1133,4,8,'2026-11-16 23:00:00','2026-11-17 00:49:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1134,1,8,'2026-11-16 22:30:00','2026-11-17 00:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1135,4,8,'2026-11-16 22:30:00','2026-11-17 00:19:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1136,1,8,'2026-11-16 22:00:00','2026-11-17 00:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1137,4,8,'2026-11-16 22:00:00','2026-11-16 23:49:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1138,1,8,'2026-11-16 21:30:00','2026-11-16 23:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1139,4,8,'2026-11-16 21:30:00','2026-11-16 23:19:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1140,1,8,'2026-11-16 21:00:00','2026-11-16 23:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1141,4,8,'2026-11-16 21:00:00','2026-11-16 22:49:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1142,1,8,'2026-11-16 20:30:00','2026-11-16 22:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1143,4,8,'2026-11-16 20:30:00','2026-11-16 22:19:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1144,1,8,'2026-11-16 20:00:00','2026-11-16 22:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1145,4,8,'2026-11-16 20:00:00','2026-11-16 21:49:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1146,1,8,'2026-11-16 19:30:00','2026-11-16 21:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1147,4,8,'2026-11-16 19:30:00','2026-11-16 21:19:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1148,1,8,'2026-11-16 19:00:00','2026-11-16 21:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1149,4,8,'2026-11-16 19:00:00','2026-11-16 20:49:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1150,3,9,'2026-11-16 23:00:00','2026-11-17 01:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1151,3,9,'2026-11-16 22:30:00','2026-11-17 00:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1152,3,9,'2026-11-16 22:00:00','2026-11-17 00:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1153,3,9,'2026-11-16 21:30:00','2026-11-16 23:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1154,3,9,'2026-11-16 21:00:00','2026-11-16 23:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1155,3,9,'2026-11-16 20:30:00','2026-11-16 22:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1156,3,9,'2026-11-16 20:00:00','2026-11-16 22:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1157,3,9,'2026-11-16 19:30:00','2026-11-16 21:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1158,3,9,'2026-11-16 19:00:00','2026-11-16 21:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1159,2,10,'2026-11-16 23:00:00','2026-11-17 02:01:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1160,5,10,'2026-11-16 23:00:00','2026-11-17 01:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1161,2,10,'2026-11-16 22:30:00','2026-11-17 01:31:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1162,5,10,'2026-11-16 22:30:00','2026-11-17 00:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1163,2,10,'2026-11-16 22:00:00','2026-11-17 01:01:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1164,5,10,'2026-11-16 22:00:00','2026-11-17 00:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1165,2,10,'2026-11-16 21:30:00','2026-11-17 00:31:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1166,5,10,'2026-11-16 21:30:00','2026-11-16 23:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1167,2,10,'2026-11-16 21:00:00','2026-11-17 00:01:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1168,5,10,'2026-11-16 21:00:00','2026-11-16 23:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1169,2,10,'2026-11-16 20:30:00','2026-11-16 23:31:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1170,5,10,'2026-11-16 20:30:00','2026-11-16 22:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1171,2,10,'2026-11-16 20:00:00','2026-11-16 23:01:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1172,5,10,'2026-11-16 20:00:00','2026-11-16 22:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1173,2,10,'2026-11-16 19:30:00','2026-11-16 22:31:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1174,5,10,'2026-11-16 19:30:00','2026-11-16 21:56:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1175,2,10,'2026-11-16 19:00:00','2026-11-16 22:01:00',10000.00,'ACTIVE','2026-11-16 19:01:25'),(1176,5,10,'2026-11-16 19:00:00','2026-11-16 21:26:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1177,1,11,'2026-11-16 23:00:00','2026-11-17 01:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1178,4,11,'2026-11-16 23:00:00','2026-11-17 00:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1179,1,11,'2026-11-16 22:30:00','2026-11-17 00:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1180,4,11,'2026-11-16 22:30:00','2026-11-17 00:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1181,1,11,'2026-11-16 22:00:00','2026-11-17 00:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1182,4,11,'2026-11-16 22:00:00','2026-11-16 23:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1183,1,11,'2026-11-16 21:30:00','2026-11-16 23:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1184,4,11,'2026-11-16 21:30:00','2026-11-16 23:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1185,1,11,'2026-11-16 21:00:00','2026-11-16 23:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1186,4,11,'2026-11-16 21:00:00','2026-11-16 22:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1187,1,11,'2026-11-16 20:30:00','2026-11-16 22:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1188,4,11,'2026-11-16 20:30:00','2026-11-16 22:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1189,1,11,'2026-11-16 20:00:00','2026-11-16 22:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1190,4,11,'2026-11-16 20:00:00','2026-11-16 21:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1191,1,11,'2026-11-16 19:30:00','2026-11-16 21:44:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1192,4,11,'2026-11-16 19:30:00','2026-11-16 21:19:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1193,1,11,'2026-11-16 19:00:00','2026-11-16 21:14:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1194,4,11,'2026-11-16 19:00:00','2026-11-16 20:49:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1195,3,12,'2026-11-16 23:00:00','2026-11-17 01:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1196,3,12,'2026-11-16 22:30:00','2026-11-17 00:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1197,3,12,'2026-11-16 22:00:00','2026-11-17 00:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1198,3,12,'2026-11-16 21:30:00','2026-11-16 23:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1199,3,12,'2026-11-16 21:00:00','2026-11-16 23:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1200,3,12,'2026-11-16 20:30:00','2026-11-16 22:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1201,3,12,'2026-11-16 20:00:00','2026-11-16 22:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1202,3,12,'2026-11-16 19:30:00','2026-11-16 21:53:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1203,3,12,'2026-11-16 19:00:00','2026-11-16 21:23:00',10000.00,'CANCELLED','2026-11-16 19:01:25'),(1279,7,2,'2026-11-16 10:00:00','2026-11-16 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:13'),(1280,7,2,'2026-11-16 14:00:00','2026-11-16 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1281,7,2,'2026-11-16 18:00:00','2026-11-16 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1282,7,2,'2026-11-16 22:30:00','2026-11-17 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1283,7,6,'2026-11-16 10:00:00','2026-11-16 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1284,7,6,'2026-11-16 14:00:00','2026-11-16 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1285,7,6,'2026-11-16 18:00:00','2026-11-16 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1286,7,6,'2026-11-16 22:30:00','2026-11-17 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1287,7,10,'2026-11-16 10:00:00','2026-11-16 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1288,7,10,'2026-11-16 14:00:00','2026-11-16 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1289,7,10,'2026-11-16 18:00:00','2026-11-16 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1290,7,10,'2026-11-16 22:30:00','2026-11-17 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:14'),(1291,8,3,'2026-11-16 10:00:00','2026-11-16 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1292,8,3,'2026-11-16 14:00:00','2026-11-16 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1293,8,3,'2026-11-16 18:00:00','2026-11-16 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1294,8,3,'2026-11-16 22:30:00','2026-11-17 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1295,8,7,'2026-11-16 10:00:00','2026-11-16 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1296,8,7,'2026-11-16 14:00:00','2026-11-16 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1297,8,7,'2026-11-16 18:00:00','2026-11-16 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1298,8,7,'2026-11-16 22:30:00','2026-11-17 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1299,8,11,'2026-11-16 10:00:00','2026-11-16 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1300,8,11,'2026-11-16 14:00:00','2026-11-16 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1301,8,11,'2026-11-16 18:00:00','2026-11-16 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1302,8,11,'2026-11-16 22:30:00','2026-11-17 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:14'),(1303,9,4,'2026-11-16 10:00:00','2026-11-16 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:14'),(1304,9,4,'2026-11-16 14:00:00','2026-11-16 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1305,9,4,'2026-11-16 18:00:00','2026-11-16 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1306,9,4,'2026-11-16 22:30:00','2026-11-17 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1307,9,8,'2026-11-16 10:00:00','2026-11-16 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1308,9,8,'2026-11-16 14:00:00','2026-11-16 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1309,9,8,'2026-11-16 18:00:00','2026-11-16 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1310,9,8,'2026-11-16 22:30:00','2026-11-17 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1311,9,12,'2026-11-16 10:00:00','2026-11-16 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1312,9,12,'2026-11-16 14:00:00','2026-11-16 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1313,9,12,'2026-11-16 18:00:00','2026-11-16 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1314,9,12,'2026-11-16 22:30:00','2026-11-17 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1315,10,1,'2026-11-16 10:00:00','2026-11-16 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1316,10,1,'2026-11-16 14:00:00','2026-11-16 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1317,10,1,'2026-11-16 18:00:00','2026-11-16 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1318,10,1,'2026-11-16 22:30:00','2026-11-17 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1319,10,5,'2026-11-16 10:00:00','2026-11-16 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1320,10,5,'2026-11-16 14:00:00','2026-11-16 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1321,10,5,'2026-11-16 18:00:00','2026-11-16 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1322,10,5,'2026-11-16 22:30:00','2026-11-17 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1323,10,9,'2026-11-16 10:00:00','2026-11-16 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1324,10,9,'2026-11-16 14:00:00','2026-11-16 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1325,10,9,'2026-11-16 18:00:00','2026-11-16 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1326,10,9,'2026-11-16 22:30:00','2026-11-17 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:15'),(1327,7,2,'2026-11-17 10:00:00','2026-11-17 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1328,7,2,'2026-11-17 14:00:00','2026-11-17 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1329,7,2,'2026-11-17 18:00:00','2026-11-17 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1330,7,2,'2026-11-17 22:30:00','2026-11-18 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1331,7,6,'2026-11-17 10:00:00','2026-11-17 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1332,7,6,'2026-11-17 14:00:00','2026-11-17 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1333,7,6,'2026-11-17 18:00:00','2026-11-17 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1334,7,6,'2026-11-17 22:30:00','2026-11-18 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1335,7,10,'2026-11-17 10:00:00','2026-11-17 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1336,7,10,'2026-11-17 14:00:00','2026-11-17 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1337,7,10,'2026-11-17 18:00:00','2026-11-17 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1338,7,10,'2026-11-17 22:30:00','2026-11-18 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:15'),(1339,8,3,'2026-11-17 10:00:00','2026-11-17 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1340,8,3,'2026-11-17 14:00:00','2026-11-17 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1341,8,3,'2026-11-17 18:00:00','2026-11-17 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1342,8,3,'2026-11-17 22:30:00','2026-11-18 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1343,8,7,'2026-11-17 10:00:00','2026-11-17 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1344,8,7,'2026-11-17 14:00:00','2026-11-17 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1345,8,7,'2026-11-17 18:00:00','2026-11-17 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1346,8,7,'2026-11-17 22:30:00','2026-11-18 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1347,8,11,'2026-11-17 10:00:00','2026-11-17 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1348,8,11,'2026-11-17 14:00:00','2026-11-17 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1349,8,11,'2026-11-17 18:00:00','2026-11-17 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1350,8,11,'2026-11-17 22:30:00','2026-11-18 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:15'),(1351,9,4,'2026-11-17 10:00:00','2026-11-17 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:15'),(1352,9,4,'2026-11-17 14:00:00','2026-11-17 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1353,9,4,'2026-11-17 18:00:00','2026-11-17 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1354,9,4,'2026-11-17 22:30:00','2026-11-18 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1355,9,8,'2026-11-17 10:00:00','2026-11-17 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1356,9,8,'2026-11-17 14:00:00','2026-11-17 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1357,9,8,'2026-11-17 18:00:00','2026-11-17 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1358,9,8,'2026-11-17 22:30:00','2026-11-18 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1359,9,12,'2026-11-17 10:00:00','2026-11-17 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1360,9,12,'2026-11-17 14:00:00','2026-11-17 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1361,9,12,'2026-11-17 18:00:00','2026-11-17 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1362,9,12,'2026-11-17 22:30:00','2026-11-18 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1363,10,1,'2026-11-17 10:00:00','2026-11-17 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1364,10,1,'2026-11-17 14:00:00','2026-11-17 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1365,10,1,'2026-11-17 18:00:00','2026-11-17 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1366,10,1,'2026-11-17 22:30:00','2026-11-18 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1367,10,5,'2026-11-17 10:00:00','2026-11-17 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1368,10,5,'2026-11-17 14:00:00','2026-11-17 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1369,10,5,'2026-11-17 18:00:00','2026-11-17 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1370,10,5,'2026-11-17 22:30:00','2026-11-18 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1371,10,9,'2026-11-17 10:00:00','2026-11-17 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1372,10,9,'2026-11-17 14:00:00','2026-11-17 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1373,10,9,'2026-11-17 18:00:00','2026-11-17 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1374,10,9,'2026-11-17 22:30:00','2026-11-18 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:16'),(1375,7,2,'2026-11-18 10:00:00','2026-11-18 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1376,7,2,'2026-11-18 14:00:00','2026-11-18 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1377,7,2,'2026-11-18 18:00:00','2026-11-18 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1378,7,2,'2026-11-18 22:30:00','2026-11-19 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1379,7,6,'2026-11-18 10:00:00','2026-11-18 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1380,7,6,'2026-11-18 14:00:00','2026-11-18 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1381,7,6,'2026-11-18 18:00:00','2026-11-18 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1382,7,6,'2026-11-18 22:30:00','2026-11-19 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1383,7,10,'2026-11-18 10:00:00','2026-11-18 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1384,7,10,'2026-11-18 14:00:00','2026-11-18 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1385,7,10,'2026-11-18 18:00:00','2026-11-18 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1386,7,10,'2026-11-18 22:30:00','2026-11-19 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:16'),(1387,8,3,'2026-11-18 10:00:00','2026-11-18 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1388,8,3,'2026-11-18 14:00:00','2026-11-18 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1389,8,3,'2026-11-18 18:00:00','2026-11-18 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1390,8,3,'2026-11-18 22:30:00','2026-11-19 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1391,8,7,'2026-11-18 10:00:00','2026-11-18 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1392,8,7,'2026-11-18 14:00:00','2026-11-18 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1393,8,7,'2026-11-18 18:00:00','2026-11-18 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1394,8,7,'2026-11-18 22:30:00','2026-11-19 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1395,8,11,'2026-11-18 10:00:00','2026-11-18 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1396,8,11,'2026-11-18 14:00:00','2026-11-18 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1397,8,11,'2026-11-18 18:00:00','2026-11-18 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1398,8,11,'2026-11-18 22:30:00','2026-11-19 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:16'),(1399,9,4,'2026-11-18 10:00:00','2026-11-18 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1400,9,4,'2026-11-18 14:00:00','2026-11-18 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1401,9,4,'2026-11-18 18:00:00','2026-11-18 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1402,9,4,'2026-11-18 22:30:00','2026-11-19 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1403,9,8,'2026-11-18 10:00:00','2026-11-18 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1404,9,8,'2026-11-18 14:00:00','2026-11-18 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1405,9,8,'2026-11-18 18:00:00','2026-11-18 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1406,9,8,'2026-11-18 22:30:00','2026-11-19 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1407,9,12,'2026-11-18 10:00:00','2026-11-18 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1408,9,12,'2026-11-18 14:00:00','2026-11-18 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1409,9,12,'2026-11-18 18:00:00','2026-11-18 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1410,9,12,'2026-11-18 22:30:00','2026-11-19 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:16'),(1411,10,1,'2026-11-18 10:00:00','2026-11-18 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1412,10,1,'2026-11-18 14:00:00','2026-11-18 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1413,10,1,'2026-11-18 18:00:00','2026-11-18 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1414,10,1,'2026-11-18 22:30:00','2026-11-19 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1415,10,5,'2026-11-18 10:00:00','2026-11-18 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1416,10,5,'2026-11-18 14:00:00','2026-11-18 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1417,10,5,'2026-11-18 18:00:00','2026-11-18 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1418,10,5,'2026-11-18 22:30:00','2026-11-19 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1419,10,9,'2026-11-18 10:00:00','2026-11-18 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1420,10,9,'2026-11-18 14:00:00','2026-11-18 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1421,10,9,'2026-11-18 18:00:00','2026-11-18 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1422,10,9,'2026-11-18 22:30:00','2026-11-19 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1423,7,2,'2026-11-19 10:00:00','2026-11-19 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1424,7,2,'2026-11-19 14:00:00','2026-11-19 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1425,7,2,'2026-11-19 18:00:00','2026-11-19 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1426,7,2,'2026-11-19 22:30:00','2026-11-20 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1427,7,6,'2026-11-19 10:00:00','2026-11-19 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1428,7,6,'2026-11-19 14:00:00','2026-11-19 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1429,7,6,'2026-11-19 18:00:00','2026-11-19 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1430,7,6,'2026-11-19 22:30:00','2026-11-20 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1431,7,10,'2026-11-19 10:00:00','2026-11-19 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1432,7,10,'2026-11-19 14:00:00','2026-11-19 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1433,7,10,'2026-11-19 18:00:00','2026-11-19 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1434,7,10,'2026-11-19 22:30:00','2026-11-20 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1435,8,3,'2026-11-19 10:00:00','2026-11-19 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1436,8,3,'2026-11-19 14:00:00','2026-11-19 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1437,8,3,'2026-11-19 18:00:00','2026-11-19 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1438,8,3,'2026-11-19 22:30:00','2026-11-20 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1439,8,7,'2026-11-19 10:00:00','2026-11-19 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1440,8,7,'2026-11-19 14:00:00','2026-11-19 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1441,8,7,'2026-11-19 18:00:00','2026-11-19 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1442,8,7,'2026-11-19 22:30:00','2026-11-20 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1443,8,11,'2026-11-19 10:00:00','2026-11-19 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1444,8,11,'2026-11-19 14:00:00','2026-11-19 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1445,8,11,'2026-11-19 18:00:00','2026-11-19 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1446,8,11,'2026-11-19 22:30:00','2026-11-20 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1447,9,4,'2026-11-19 10:00:00','2026-11-19 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1448,9,4,'2026-11-19 14:00:00','2026-11-19 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1449,9,4,'2026-11-19 18:00:00','2026-11-19 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1450,9,4,'2026-11-19 22:30:00','2026-11-20 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1451,9,8,'2026-11-19 10:00:00','2026-11-19 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1452,9,8,'2026-11-19 14:00:00','2026-11-19 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1453,9,8,'2026-11-19 18:00:00','2026-11-19 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1454,9,8,'2026-11-19 22:30:00','2026-11-20 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1455,9,12,'2026-11-19 10:00:00','2026-11-19 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1456,9,12,'2026-11-19 14:00:00','2026-11-19 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1457,9,12,'2026-11-19 18:00:00','2026-11-19 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1458,9,12,'2026-11-19 22:30:00','2026-11-20 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1459,10,1,'2026-11-19 10:00:00','2026-11-19 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1460,10,1,'2026-11-19 14:00:00','2026-11-19 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1461,10,1,'2026-11-19 18:00:00','2026-11-19 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1462,10,1,'2026-11-19 22:30:00','2026-11-20 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1463,10,5,'2026-11-19 10:00:00','2026-11-19 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1464,10,5,'2026-11-19 14:00:00','2026-11-19 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1465,10,5,'2026-11-19 18:00:00','2026-11-19 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1466,10,5,'2026-11-19 22:30:00','2026-11-20 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1467,10,9,'2026-11-19 10:00:00','2026-11-19 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1468,10,9,'2026-11-19 14:00:00','2026-11-19 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1469,10,9,'2026-11-19 18:00:00','2026-11-19 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1470,10,9,'2026-11-19 22:30:00','2026-11-20 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1471,7,2,'2026-11-20 10:00:00','2026-11-20 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1472,7,2,'2026-11-20 14:00:00','2026-11-20 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1473,7,2,'2026-11-20 18:00:00','2026-11-20 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1474,7,2,'2026-11-20 22:30:00','2026-11-21 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1475,7,6,'2026-11-20 10:00:00','2026-11-20 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1476,7,6,'2026-11-20 14:00:00','2026-11-20 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1477,7,6,'2026-11-20 18:00:00','2026-11-20 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1478,7,6,'2026-11-20 22:30:00','2026-11-21 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1479,7,10,'2026-11-20 10:00:00','2026-11-20 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1480,7,10,'2026-11-20 14:00:00','2026-11-20 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1481,7,10,'2026-11-20 18:00:00','2026-11-20 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1482,7,10,'2026-11-20 22:30:00','2026-11-21 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1483,8,3,'2026-11-20 10:00:00','2026-11-20 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1484,8,3,'2026-11-20 14:00:00','2026-11-20 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1485,8,3,'2026-11-20 18:00:00','2026-11-20 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1486,8,3,'2026-11-20 22:30:00','2026-11-21 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1487,8,7,'2026-11-20 10:00:00','2026-11-20 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1488,8,7,'2026-11-20 14:00:00','2026-11-20 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1489,8,7,'2026-11-20 18:00:00','2026-11-20 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1490,8,7,'2026-11-20 22:30:00','2026-11-21 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1491,8,11,'2026-11-20 10:00:00','2026-11-20 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1492,8,11,'2026-11-20 14:00:00','2026-11-20 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1493,8,11,'2026-11-20 18:00:00','2026-11-20 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1494,8,11,'2026-11-20 22:30:00','2026-11-21 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1495,9,4,'2026-11-20 10:00:00','2026-11-20 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1496,9,4,'2026-11-20 14:00:00','2026-11-20 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1497,9,4,'2026-11-20 18:00:00','2026-11-20 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1498,9,4,'2026-11-20 22:30:00','2026-11-21 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1499,9,8,'2026-11-20 10:00:00','2026-11-20 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1500,9,8,'2026-11-20 14:00:00','2026-11-20 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1501,9,8,'2026-11-20 18:00:00','2026-11-20 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1502,9,8,'2026-11-20 22:30:00','2026-11-21 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1503,9,12,'2026-11-20 10:00:00','2026-11-20 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1504,9,12,'2026-11-20 14:00:00','2026-11-20 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1505,9,12,'2026-11-20 18:00:00','2026-11-20 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1506,9,12,'2026-11-20 22:30:00','2026-11-21 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1507,10,1,'2026-11-20 10:00:00','2026-11-20 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1508,10,1,'2026-11-20 14:00:00','2026-11-20 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1509,10,1,'2026-11-20 18:00:00','2026-11-20 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1510,10,1,'2026-11-20 22:30:00','2026-11-21 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1511,10,5,'2026-11-20 10:00:00','2026-11-20 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1512,10,5,'2026-11-20 14:00:00','2026-11-20 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1513,10,5,'2026-11-20 18:00:00','2026-11-20 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1514,10,5,'2026-11-20 22:30:00','2026-11-21 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1515,10,9,'2026-11-20 10:00:00','2026-11-20 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1516,10,9,'2026-11-20 14:00:00','2026-11-20 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1517,10,9,'2026-11-20 18:00:00','2026-11-20 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1518,10,9,'2026-11-20 22:30:00','2026-11-21 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1519,7,2,'2026-11-21 10:00:00','2026-11-21 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1520,7,2,'2026-11-21 14:00:00','2026-11-21 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1521,7,2,'2026-11-21 18:00:00','2026-11-21 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1522,7,2,'2026-11-21 22:30:00','2026-11-22 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1523,7,6,'2026-11-21 10:00:00','2026-11-21 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1524,7,6,'2026-11-21 14:00:00','2026-11-21 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1525,7,6,'2026-11-21 18:00:00','2026-11-21 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1526,7,6,'2026-11-21 22:30:00','2026-11-22 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1527,7,10,'2026-11-21 10:00:00','2026-11-21 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1528,7,10,'2026-11-21 14:00:00','2026-11-21 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1529,7,10,'2026-11-21 18:00:00','2026-11-21 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1530,7,10,'2026-11-21 22:30:00','2026-11-22 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1531,8,3,'2026-11-21 10:00:00','2026-11-21 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1532,8,3,'2026-11-21 14:00:00','2026-11-21 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1533,8,3,'2026-11-21 18:00:00','2026-11-21 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1534,8,3,'2026-11-21 22:30:00','2026-11-22 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1535,8,7,'2026-11-21 10:00:00','2026-11-21 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1536,8,7,'2026-11-21 14:00:00','2026-11-21 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1537,8,7,'2026-11-21 18:00:00','2026-11-21 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1538,8,7,'2026-11-21 22:30:00','2026-11-22 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1539,8,11,'2026-11-21 10:00:00','2026-11-21 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1540,8,11,'2026-11-21 14:00:00','2026-11-21 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1541,8,11,'2026-11-21 18:00:00','2026-11-21 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1542,8,11,'2026-11-21 22:30:00','2026-11-22 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1543,9,4,'2026-11-21 10:00:00','2026-11-21 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1544,9,4,'2026-11-21 14:00:00','2026-11-21 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1545,9,4,'2026-11-21 18:00:00','2026-11-21 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1546,9,4,'2026-11-21 22:30:00','2026-11-22 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1547,9,8,'2026-11-21 10:00:00','2026-11-21 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1548,9,8,'2026-11-21 14:00:00','2026-11-21 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1549,9,8,'2026-11-21 18:00:00','2026-11-21 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1550,9,8,'2026-11-21 22:30:00','2026-11-22 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1551,9,12,'2026-11-21 10:00:00','2026-11-21 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1552,9,12,'2026-11-21 14:00:00','2026-11-21 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1553,9,12,'2026-11-21 18:00:00','2026-11-21 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1554,9,12,'2026-11-21 22:30:00','2026-11-22 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1555,10,1,'2026-11-21 10:00:00','2026-11-21 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1556,10,1,'2026-11-21 14:00:00','2026-11-21 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1557,10,1,'2026-11-21 18:00:00','2026-11-21 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1558,10,1,'2026-11-21 22:30:00','2026-11-22 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1559,10,5,'2026-11-21 10:00:00','2026-11-21 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1560,10,5,'2026-11-21 14:00:00','2026-11-21 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1561,10,5,'2026-11-21 18:00:00','2026-11-21 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1562,10,5,'2026-11-21 22:30:00','2026-11-22 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1563,10,9,'2026-11-21 10:00:00','2026-11-21 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1564,10,9,'2026-11-21 14:00:00','2026-11-21 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1565,10,9,'2026-11-21 18:00:00','2026-11-21 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1566,10,9,'2026-11-21 22:30:00','2026-11-22 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1567,7,2,'2026-11-22 10:00:00','2026-11-22 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1568,7,2,'2026-11-22 14:00:00','2026-11-22 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1569,7,2,'2026-11-22 18:00:00','2026-11-22 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1570,7,2,'2026-11-22 22:30:00','2026-11-23 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1571,7,6,'2026-11-22 10:00:00','2026-11-22 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1572,7,6,'2026-11-22 14:00:00','2026-11-22 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1573,7,6,'2026-11-22 18:00:00','2026-11-22 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1574,7,6,'2026-11-22 22:30:00','2026-11-23 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1575,7,10,'2026-11-22 10:00:00','2026-11-22 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1576,7,10,'2026-11-22 14:00:00','2026-11-22 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1577,7,10,'2026-11-22 18:00:00','2026-11-22 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1578,7,10,'2026-11-22 22:30:00','2026-11-23 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1579,8,3,'2026-11-22 10:00:00','2026-11-22 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1580,8,3,'2026-11-22 14:00:00','2026-11-22 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1581,8,3,'2026-11-22 18:00:00','2026-11-22 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1582,8,3,'2026-11-22 22:30:00','2026-11-23 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1583,8,7,'2026-11-22 10:00:00','2026-11-22 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1584,8,7,'2026-11-22 14:00:00','2026-11-22 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1585,8,7,'2026-11-22 18:00:00','2026-11-22 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1586,8,7,'2026-11-22 22:30:00','2026-11-23 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1587,8,11,'2026-11-22 10:00:00','2026-11-22 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1588,8,11,'2026-11-22 14:00:00','2026-11-22 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1589,8,11,'2026-11-22 18:00:00','2026-11-22 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1590,8,11,'2026-11-22 22:30:00','2026-11-23 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1591,9,4,'2026-11-22 10:00:00','2026-11-22 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1592,9,4,'2026-11-22 14:00:00','2026-11-22 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1593,9,4,'2026-11-22 18:00:00','2026-11-22 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1594,9,4,'2026-11-22 22:30:00','2026-11-23 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1595,9,8,'2026-11-22 10:00:00','2026-11-22 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1596,9,8,'2026-11-22 14:00:00','2026-11-22 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1597,9,8,'2026-11-22 18:00:00','2026-11-22 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1598,9,8,'2026-11-22 22:30:00','2026-11-23 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1599,9,12,'2026-11-22 10:00:00','2026-11-22 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1600,9,12,'2026-11-22 14:00:00','2026-11-22 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1601,9,12,'2026-11-22 18:00:00','2026-11-22 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1602,9,12,'2026-11-22 22:30:00','2026-11-23 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1603,10,1,'2026-11-22 10:00:00','2026-11-22 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1604,10,1,'2026-11-22 14:00:00','2026-11-22 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1605,10,1,'2026-11-22 18:00:00','2026-11-22 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1606,10,1,'2026-11-22 22:30:00','2026-11-23 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1607,10,5,'2026-11-22 10:00:00','2026-11-22 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1608,10,5,'2026-11-22 14:00:00','2026-11-22 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1609,10,5,'2026-11-22 18:00:00','2026-11-22 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1610,10,5,'2026-11-22 22:30:00','2026-11-23 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1611,10,9,'2026-11-22 10:00:00','2026-11-22 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1612,10,9,'2026-11-22 14:00:00','2026-11-22 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1613,10,9,'2026-11-22 18:00:00','2026-11-22 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1614,10,9,'2026-11-22 22:30:00','2026-11-23 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1615,7,2,'2026-11-23 10:00:00','2026-11-23 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1616,7,2,'2026-11-23 14:00:00','2026-11-23 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1617,7,2,'2026-11-23 18:00:00','2026-11-23 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1618,7,2,'2026-11-23 22:30:00','2026-11-24 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1619,7,6,'2026-11-23 10:00:00','2026-11-23 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1620,7,6,'2026-11-23 14:00:00','2026-11-23 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1621,7,6,'2026-11-23 18:00:00','2026-11-23 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1622,7,6,'2026-11-23 22:30:00','2026-11-24 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1623,7,10,'2026-11-23 10:00:00','2026-11-23 13:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1624,7,10,'2026-11-23 14:00:00','2026-11-23 17:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1625,7,10,'2026-11-23 18:00:00','2026-11-23 21:00:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1626,7,10,'2026-11-23 22:30:00','2026-11-24 01:30:00',14000.00,'ACTIVE','2026-11-16 21:57:17'),(1627,8,3,'2026-11-23 10:00:00','2026-11-23 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1628,8,3,'2026-11-23 14:00:00','2026-11-23 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1629,8,3,'2026-11-23 18:00:00','2026-11-23 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1630,8,3,'2026-11-23 22:30:00','2026-11-24 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1631,8,7,'2026-11-23 10:00:00','2026-11-23 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1632,8,7,'2026-11-23 14:00:00','2026-11-23 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1633,8,7,'2026-11-23 18:00:00','2026-11-23 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1634,8,7,'2026-11-23 22:30:00','2026-11-24 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1635,8,11,'2026-11-23 10:00:00','2026-11-23 11:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1636,8,11,'2026-11-23 14:00:00','2026-11-23 15:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1637,8,11,'2026-11-23 18:00:00','2026-11-23 19:55:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1638,8,11,'2026-11-23 22:30:00','2026-11-24 00:25:00',13000.00,'ACTIVE','2026-11-16 21:57:17'),(1639,9,4,'2026-11-23 10:00:00','2026-11-23 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1640,9,4,'2026-11-23 14:00:00','2026-11-23 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1641,9,4,'2026-11-23 18:00:00','2026-11-23 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1642,9,4,'2026-11-23 22:30:00','2026-11-24 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1643,9,8,'2026-11-23 10:00:00','2026-11-23 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1644,9,8,'2026-11-23 14:00:00','2026-11-23 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1645,9,8,'2026-11-23 18:00:00','2026-11-23 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1646,9,8,'2026-11-23 22:30:00','2026-11-24 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1647,9,12,'2026-11-23 10:00:00','2026-11-23 11:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1648,9,12,'2026-11-23 14:00:00','2026-11-23 15:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1649,9,12,'2026-11-23 18:00:00','2026-11-23 19:46:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1650,9,12,'2026-11-23 22:30:00','2026-11-24 00:16:00',16000.00,'ACTIVE','2026-11-16 21:57:17'),(1651,10,1,'2026-11-23 10:00:00','2026-11-23 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1652,10,1,'2026-11-23 14:00:00','2026-11-23 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1653,10,1,'2026-11-23 18:00:00','2026-11-23 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1654,10,1,'2026-11-23 22:30:00','2026-11-24 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1655,10,5,'2026-11-23 10:00:00','2026-11-23 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1656,10,5,'2026-11-23 14:00:00','2026-11-23 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1657,10,5,'2026-11-23 18:00:00','2026-11-23 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1658,10,5,'2026-11-23 22:30:00','2026-11-24 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1659,10,9,'2026-11-23 10:00:00','2026-11-23 12:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1660,10,9,'2026-11-23 14:00:00','2026-11-23 16:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1661,10,9,'2026-11-23 18:00:00','2026-11-23 20:20:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1662,10,9,'2026-11-23 22:30:00','2026-11-24 00:50:00',9000.00,'ACTIVE','2026-11-16 21:57:17'),(1663,11,1,'2026-11-29 18:54:00','2026-11-29 21:09:00',1000.00,'ACTIVE','2026-11-28 18:54:52'),(1664,10,1,'2026-12-12 18:55:00','2026-12-12 21:30:00',1000.00,'ACTIVE','2026-11-28 18:55:48'),(1665,1,1,'2026-11-30 18:56:00','2026-11-30 21:10:00',1000.00,'ACTIVE','2026-11-28 18:56:49'),(1666,4,1,'2026-12-01 17:00:00','2026-12-01 18:49:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1667,5,1,'2026-12-01 20:30:00','2026-12-01 22:56:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1668,5,2,'2026-12-01 17:00:00','2026-12-01 19:26:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1669,7,2,'2026-12-01 20:30:00','2026-12-01 23:45:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1670,7,3,'2026-12-01 17:00:00','2026-12-01 20:15:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1671,8,3,'2026-12-01 20:30:00','2026-12-01 22:40:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1672,8,4,'2026-12-01 17:00:00','2026-12-01 19:10:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1673,9,4,'2026-12-01 20:30:00','2026-12-01 22:31:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1674,9,5,'2026-12-01 17:00:00','2026-12-01 19:01:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1675,10,5,'2026-12-01 20:30:00','2026-12-01 23:05:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1676,10,6,'2026-12-01 17:00:00','2026-12-01 19:35:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1677,1,6,'2026-12-01 20:30:00','2026-12-01 22:44:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1678,1,7,'2026-12-01 17:00:00','2026-12-01 19:14:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1679,2,7,'2026-12-01 20:30:00','2026-12-01 23:31:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1680,2,8,'2026-12-01 17:00:00','2026-12-01 20:01:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1681,3,8,'2026-12-01 20:30:00','2026-12-01 22:53:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1682,3,9,'2026-12-01 17:00:00','2026-12-01 19:23:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1683,4,9,'2026-12-01 20:30:00','2026-12-01 22:19:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1684,4,10,'2026-12-01 17:00:00','2026-12-01 18:49:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1685,5,10,'2026-12-01 20:30:00','2026-12-01 22:56:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1686,5,11,'2026-12-01 17:00:00','2026-12-01 19:26:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1687,7,11,'2026-12-01 20:30:00','2026-12-01 23:45:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1688,7,12,'2026-12-01 17:00:00','2026-12-01 20:15:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1689,8,12,'2026-12-01 20:30:00','2026-12-01 22:40:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1690,3,1,'2026-12-02 10:00:00','2026-12-02 12:23:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1691,4,1,'2026-12-02 13:30:00','2026-12-02 15:19:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1692,5,1,'2026-12-02 17:00:00','2026-12-02 19:26:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1693,7,1,'2026-12-02 20:30:00','2026-12-02 23:45:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1694,4,2,'2026-12-02 10:00:00','2026-12-02 11:49:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1695,5,2,'2026-12-02 13:30:00','2026-12-02 15:56:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1696,7,2,'2026-12-02 17:00:00','2026-12-02 20:15:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1697,8,2,'2026-12-02 20:30:00','2026-12-02 22:40:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1698,5,3,'2026-12-02 10:00:00','2026-12-02 12:26:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1699,7,3,'2026-12-02 13:30:00','2026-12-02 16:45:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1700,8,3,'2026-12-02 17:00:00','2026-12-02 19:10:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1701,9,3,'2026-12-02 20:30:00','2026-12-02 22:31:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1702,7,4,'2026-12-02 10:00:00','2026-12-02 13:15:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1703,8,4,'2026-12-02 13:30:00','2026-12-02 15:40:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1704,9,4,'2026-12-02 17:00:00','2026-12-02 19:01:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1705,10,4,'2026-12-02 20:30:00','2026-12-02 23:05:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1706,8,5,'2026-12-02 10:00:00','2026-12-02 12:10:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1707,9,5,'2026-12-02 13:30:00','2026-12-02 15:31:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1708,10,5,'2026-12-02 17:00:00','2026-12-02 19:35:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1709,1,5,'2026-12-02 20:30:00','2026-12-02 22:44:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1710,9,6,'2026-12-02 10:00:00','2026-12-02 12:01:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1711,10,6,'2026-12-02 13:30:00','2026-12-02 16:05:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1712,1,6,'2026-12-02 17:00:00','2026-12-02 19:14:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1713,2,6,'2026-12-02 20:30:00','2026-12-02 23:31:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1714,10,7,'2026-12-02 10:00:00','2026-12-02 12:35:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1715,1,7,'2026-12-02 13:30:00','2026-12-02 15:44:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1716,2,7,'2026-12-02 17:00:00','2026-12-02 20:01:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1717,3,7,'2026-12-02 20:30:00','2026-12-02 22:53:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1718,1,8,'2026-12-02 10:00:00','2026-12-02 12:14:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1719,2,8,'2026-12-02 13:30:00','2026-12-02 16:31:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1720,3,8,'2026-12-02 17:00:00','2026-12-02 19:23:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1721,4,8,'2026-12-02 20:30:00','2026-12-02 22:19:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1722,2,9,'2026-12-02 10:00:00','2026-12-02 13:01:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1723,3,9,'2026-12-02 13:30:00','2026-12-02 15:53:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1724,4,9,'2026-12-02 17:00:00','2026-12-02 18:49:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1725,5,9,'2026-12-02 20:30:00','2026-12-02 22:56:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1726,3,10,'2026-12-02 10:00:00','2026-12-02 12:23:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1727,4,10,'2026-12-02 13:30:00','2026-12-02 15:19:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1728,5,10,'2026-12-02 17:00:00','2026-12-02 19:26:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1729,7,10,'2026-12-02 20:30:00','2026-12-02 23:45:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1730,4,11,'2026-12-02 10:00:00','2026-12-02 11:49:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1731,5,11,'2026-12-02 13:30:00','2026-12-02 15:56:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1732,7,11,'2026-12-02 17:00:00','2026-12-02 20:15:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1733,8,11,'2026-12-02 20:30:00','2026-12-02 22:40:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1734,5,12,'2026-12-02 10:00:00','2026-12-02 12:26:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1735,7,12,'2026-12-02 13:30:00','2026-12-02 16:45:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1736,8,12,'2026-12-02 17:00:00','2026-12-02 19:10:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1737,9,12,'2026-12-02 20:30:00','2026-12-02 22:31:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1738,4,1,'2026-12-03 10:00:00','2026-12-03 11:49:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1739,5,1,'2026-12-03 13:30:00','2026-12-03 15:56:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1740,7,1,'2026-12-03 17:00:00','2026-12-03 20:15:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1741,8,1,'2026-12-03 20:30:00','2026-12-03 22:40:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1742,5,2,'2026-12-03 10:00:00','2026-12-03 12:26:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1743,7,2,'2026-12-03 13:30:00','2026-12-03 16:45:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1744,8,2,'2026-12-03 17:00:00','2026-12-03 19:10:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1745,9,2,'2026-12-03 20:30:00','2026-12-03 22:31:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1746,7,3,'2026-12-03 10:00:00','2026-12-03 13:15:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1747,8,3,'2026-12-03 13:30:00','2026-12-03 15:40:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1748,9,3,'2026-12-03 17:00:00','2026-12-03 19:01:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1749,10,3,'2026-12-03 20:30:00','2026-12-03 23:05:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1750,8,4,'2026-12-03 10:00:00','2026-12-03 12:10:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1751,9,4,'2026-12-03 13:30:00','2026-12-03 15:31:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1752,10,4,'2026-12-03 17:00:00','2026-12-03 19:35:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1753,1,4,'2026-12-03 20:30:00','2026-12-03 22:44:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1754,9,5,'2026-12-03 10:00:00','2026-12-03 12:01:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1755,10,5,'2026-12-03 13:30:00','2026-12-03 16:05:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1756,1,5,'2026-12-03 17:00:00','2026-12-03 19:14:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1757,2,5,'2026-12-03 20:30:00','2026-12-03 23:31:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1758,10,6,'2026-12-03 10:00:00','2026-12-03 12:35:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1759,1,6,'2026-12-03 13:30:00','2026-12-03 15:44:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1760,2,6,'2026-12-03 17:00:00','2026-12-03 20:01:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1761,3,6,'2026-12-03 20:30:00','2026-12-03 22:53:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1762,1,7,'2026-12-03 10:00:00','2026-12-03 12:14:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1763,2,7,'2026-12-03 13:30:00','2026-12-03 16:31:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1764,3,7,'2026-12-03 17:00:00','2026-12-03 19:23:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1765,4,7,'2026-12-03 20:30:00','2026-12-03 22:19:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1766,2,8,'2026-12-03 10:00:00','2026-12-03 13:01:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1767,3,8,'2026-12-03 13:30:00','2026-12-03 15:53:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1768,4,8,'2026-12-03 17:00:00','2026-12-03 18:49:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1769,5,8,'2026-12-03 20:30:00','2026-12-03 22:56:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1770,3,9,'2026-12-03 10:00:00','2026-12-03 12:23:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1771,4,9,'2026-12-03 13:30:00','2026-12-03 15:19:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1772,5,9,'2026-12-03 17:00:00','2026-12-03 19:26:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1773,7,9,'2026-12-03 20:30:00','2026-12-03 23:45:00',9000.00,'ACTIVE','2026-12-01 15:11:01'),(1774,4,10,'2026-12-03 10:00:00','2026-12-03 11:49:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1775,5,10,'2026-12-03 13:30:00','2026-12-03 15:56:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1776,7,10,'2026-12-03 17:00:00','2026-12-03 20:15:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1777,8,10,'2026-12-03 20:30:00','2026-12-03 22:40:00',13500.00,'ACTIVE','2026-12-01 15:11:01'),(1778,5,11,'2026-12-03 10:00:00','2026-12-03 12:26:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1779,7,11,'2026-12-03 13:30:00','2026-12-03 16:45:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1780,8,11,'2026-12-03 17:00:00','2026-12-03 19:10:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1781,9,11,'2026-12-03 20:30:00','2026-12-03 22:31:00',14500.00,'ACTIVE','2026-12-01 15:11:01'),(1782,7,12,'2026-12-03 10:00:00','2026-12-03 13:15:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1783,8,12,'2026-12-03 13:30:00','2026-12-03 15:40:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1784,9,12,'2026-12-03 17:00:00','2026-12-03 19:01:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1785,10,12,'2026-12-03 20:30:00','2026-12-03 23:05:00',16000.00,'ACTIVE','2026-12-01 15:11:01'),(1786,5,1,'2026-12-04 10:00:00','2026-12-04 12:26:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1787,7,1,'2026-12-04 13:30:00','2026-12-04 16:45:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1788,8,1,'2026-12-04 17:00:00','2026-12-04 19:10:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1789,9,1,'2026-12-04 20:30:00','2026-12-04 22:31:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1790,7,2,'2026-12-04 10:00:00','2026-12-04 13:15:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1791,8,2,'2026-12-04 13:30:00','2026-12-04 15:40:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1792,9,2,'2026-12-04 17:00:00','2026-12-04 19:01:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1793,10,2,'2026-12-04 20:30:00','2026-12-04 23:05:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1794,8,3,'2026-12-04 10:00:00','2026-12-04 12:10:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1795,9,3,'2026-12-04 13:30:00','2026-12-04 15:31:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1796,10,3,'2026-12-04 17:00:00','2026-12-04 19:35:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1797,1,3,'2026-12-04 20:30:00','2026-12-04 22:44:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1798,9,4,'2026-12-04 10:00:00','2026-12-04 12:01:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1799,10,4,'2026-12-04 13:30:00','2026-12-04 16:05:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1800,1,4,'2026-12-04 17:00:00','2026-12-04 19:14:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1801,2,4,'2026-12-04 20:30:00','2026-12-04 23:31:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1802,10,5,'2026-12-04 10:00:00','2026-12-04 12:35:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1803,1,5,'2026-12-04 13:30:00','2026-12-04 15:44:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1804,2,5,'2026-12-04 17:00:00','2026-12-04 20:01:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1805,3,5,'2026-12-04 20:30:00','2026-12-04 22:53:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1806,1,6,'2026-12-04 10:00:00','2026-12-04 12:14:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1807,2,6,'2026-12-04 13:30:00','2026-12-04 16:31:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1808,3,6,'2026-12-04 17:00:00','2026-12-04 19:23:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1809,4,6,'2026-12-04 20:30:00','2026-12-04 22:19:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1810,2,7,'2026-12-04 10:00:00','2026-12-04 13:01:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1811,3,7,'2026-12-04 13:30:00','2026-12-04 15:53:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1812,4,7,'2026-12-04 17:00:00','2026-12-04 18:49:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1813,5,7,'2026-12-04 20:30:00','2026-12-04 22:56:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1814,3,8,'2026-12-04 10:00:00','2026-12-04 12:23:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1815,4,8,'2026-12-04 13:30:00','2026-12-04 15:19:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1816,5,8,'2026-12-04 17:00:00','2026-12-04 19:26:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1817,7,8,'2026-12-04 20:30:00','2026-12-04 23:45:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1818,4,9,'2026-12-04 10:00:00','2026-12-04 11:49:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1819,5,9,'2026-12-04 13:30:00','2026-12-04 15:56:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1820,7,9,'2026-12-04 17:00:00','2026-12-04 20:15:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1821,8,9,'2026-12-04 20:30:00','2026-12-04 22:40:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1822,5,10,'2026-12-04 10:00:00','2026-12-04 12:26:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1823,7,10,'2026-12-04 13:30:00','2026-12-04 16:45:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1824,8,10,'2026-12-04 17:00:00','2026-12-04 19:10:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1825,9,10,'2026-12-04 20:30:00','2026-12-04 22:31:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1826,7,11,'2026-12-04 10:00:00','2026-12-04 13:15:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1827,8,11,'2026-12-04 13:30:00','2026-12-04 15:40:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1828,9,11,'2026-12-04 17:00:00','2026-12-04 19:01:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1829,10,11,'2026-12-04 20:30:00','2026-12-04 23:05:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1830,8,12,'2026-12-04 10:00:00','2026-12-04 12:10:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1831,9,12,'2026-12-04 13:30:00','2026-12-04 15:31:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1832,10,12,'2026-12-04 17:00:00','2026-12-04 19:35:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1833,1,12,'2026-12-04 20:30:00','2026-12-04 22:44:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1834,7,1,'2026-12-05 10:00:00','2026-12-05 13:15:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1835,8,1,'2026-12-05 13:30:00','2026-12-05 15:40:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1836,9,1,'2026-12-05 17:00:00','2026-12-05 19:01:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1837,10,1,'2026-12-05 20:30:00','2026-12-05 23:05:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1838,8,2,'2026-12-05 10:00:00','2026-12-05 12:10:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1839,9,2,'2026-12-05 13:30:00','2026-12-05 15:31:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1840,10,2,'2026-12-05 17:00:00','2026-12-05 19:35:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1841,1,2,'2026-12-05 20:30:00','2026-12-05 22:44:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1842,9,3,'2026-12-05 10:00:00','2026-12-05 12:01:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1843,10,3,'2026-12-05 13:30:00','2026-12-05 16:05:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1844,1,3,'2026-12-05 17:00:00','2026-12-05 19:14:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1845,2,3,'2026-12-05 20:30:00','2026-12-05 23:31:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1846,10,4,'2026-12-05 10:00:00','2026-12-05 12:35:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1847,1,4,'2026-12-05 13:30:00','2026-12-05 15:44:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1848,2,4,'2026-12-05 17:00:00','2026-12-05 20:01:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1849,3,4,'2026-12-05 20:30:00','2026-12-05 22:53:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1850,1,5,'2026-12-05 10:00:00','2026-12-05 12:14:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1851,2,5,'2026-12-05 13:30:00','2026-12-05 16:31:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1852,3,5,'2026-12-05 17:00:00','2026-12-05 19:23:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1853,4,5,'2026-12-05 20:30:00','2026-12-05 22:19:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1854,2,6,'2026-12-05 10:00:00','2026-12-05 13:01:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1855,3,6,'2026-12-05 13:30:00','2026-12-05 15:53:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1856,4,6,'2026-12-05 17:00:00','2026-12-05 18:49:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1857,5,6,'2026-12-05 20:30:00','2026-12-05 22:56:00',13500.00,'ACTIVE','2026-12-01 15:11:02'),(1858,3,7,'2026-12-05 10:00:00','2026-12-05 12:23:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1859,4,7,'2026-12-05 13:30:00','2026-12-05 15:19:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1860,5,7,'2026-12-05 17:00:00','2026-12-05 19:26:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1861,7,7,'2026-12-05 20:30:00','2026-12-05 23:45:00',14500.00,'ACTIVE','2026-12-01 15:11:02'),(1862,4,8,'2026-12-05 10:00:00','2026-12-05 11:49:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1863,5,8,'2026-12-05 13:30:00','2026-12-05 15:56:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1864,7,8,'2026-12-05 17:00:00','2026-12-05 20:15:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1865,8,8,'2026-12-05 20:30:00','2026-12-05 22:40:00',16000.00,'ACTIVE','2026-12-01 15:11:02'),(1866,5,9,'2026-12-05 10:00:00','2026-12-05 12:26:00',9000.00,'ACTIVE','2026-12-01 15:11:02'),(1867,7,9,'2026-12-05 13:30:00','2026-12-05 16:45:00',9000.00,'ACTIVE','2026-12-01 15:11:03'),(1868,8,9,'2026-12-05 17:00:00','2026-12-05 19:10:00',9000.00,'ACTIVE','2026-12-01 15:11:03'),(1869,9,9,'2026-12-05 20:30:00','2026-12-05 22:31:00',9000.00,'ACTIVE','2026-12-01 15:11:03'),(1870,7,10,'2026-12-05 10:00:00','2026-12-05 13:15:00',13500.00,'ACTIVE','2026-12-01 15:11:03'),(1871,8,10,'2026-12-05 13:30:00','2026-12-05 15:40:00',13500.00,'ACTIVE','2026-12-01 15:11:03'),(1872,9,10,'2026-12-05 17:00:00','2026-12-05 19:01:00',13500.00,'ACTIVE','2026-12-01 15:11:03'),(1873,10,10,'2026-12-05 20:30:00','2026-12-05 23:05:00',13500.00,'ACTIVE','2026-12-01 15:11:03'),(1874,8,11,'2026-12-05 10:00:00','2026-12-05 12:10:00',14500.00,'ACTIVE','2026-12-01 15:11:03'),(1875,9,11,'2026-12-05 13:30:00','2026-12-05 15:31:00',14500.00,'ACTIVE','2026-12-01 15:11:03'),(1876,10,11,'2026-12-05 17:00:00','2026-12-05 19:35:00',14500.00,'ACTIVE','2026-12-01 15:11:03'),(1877,1,11,'2026-12-05 20:30:00','2026-12-05 22:44:00',14500.00,'ACTIVE','2026-12-01 15:11:04'),(1878,9,12,'2026-12-05 10:00:00','2026-12-05 12:01:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1879,10,12,'2026-12-05 13:30:00','2026-12-05 16:05:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1880,1,12,'2026-12-05 17:00:00','2026-12-05 19:14:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1881,2,12,'2026-12-05 20:30:00','2026-12-05 23:31:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1882,8,1,'2026-12-06 10:00:00','2026-12-06 12:10:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1883,9,1,'2026-12-06 13:30:00','2026-12-06 15:31:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1884,10,1,'2026-12-06 17:00:00','2026-12-06 19:35:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1885,1,1,'2026-12-06 20:30:00','2026-12-06 22:44:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1886,9,2,'2026-12-06 10:00:00','2026-12-06 12:01:00',13500.00,'ACTIVE','2026-12-01 15:11:04'),(1887,10,2,'2026-12-06 13:30:00','2026-12-06 16:05:00',13500.00,'ACTIVE','2026-12-01 15:11:04'),(1888,1,2,'2026-12-06 17:00:00','2026-12-06 19:14:00',13500.00,'ACTIVE','2026-12-01 15:11:04'),(1889,2,2,'2026-12-06 20:30:00','2026-12-06 23:31:00',13500.00,'ACTIVE','2026-12-01 15:11:04'),(1890,10,3,'2026-12-06 10:00:00','2026-12-06 12:35:00',14500.00,'ACTIVE','2026-12-01 15:11:04'),(1891,1,3,'2026-12-06 13:30:00','2026-12-06 15:44:00',14500.00,'ACTIVE','2026-12-01 15:11:04'),(1892,2,3,'2026-12-06 17:00:00','2026-12-06 20:01:00',14500.00,'ACTIVE','2026-12-01 15:11:04'),(1893,3,3,'2026-12-06 20:30:00','2026-12-06 22:53:00',14500.00,'ACTIVE','2026-12-01 15:11:04'),(1894,1,4,'2026-12-06 10:00:00','2026-12-06 12:14:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1895,2,4,'2026-12-06 13:30:00','2026-12-06 16:31:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1896,3,4,'2026-12-06 17:00:00','2026-12-06 19:23:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1897,4,4,'2026-12-06 20:30:00','2026-12-06 22:19:00',16000.00,'ACTIVE','2026-12-01 15:11:04'),(1898,2,5,'2026-12-06 10:00:00','2026-12-06 13:01:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1899,3,5,'2026-12-06 13:30:00','2026-12-06 15:53:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1900,4,5,'2026-12-06 17:00:00','2026-12-06 18:49:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1901,5,5,'2026-12-06 20:30:00','2026-12-06 22:56:00',9000.00,'ACTIVE','2026-12-01 15:11:04'),(1902,3,6,'2026-12-06 10:00:00','2026-12-06 12:23:00',13500.00,'ACTIVE','2026-12-01 15:11:04'),(1903,4,6,'2026-12-06 13:30:00','2026-12-06 15:19:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1904,5,6,'2026-12-06 17:00:00','2026-12-06 19:26:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1905,7,6,'2026-12-06 20:30:00','2026-12-06 23:45:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1906,4,7,'2026-12-06 10:00:00','2026-12-06 11:49:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1907,5,7,'2026-12-06 13:30:00','2026-12-06 15:56:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1908,7,7,'2026-12-06 17:00:00','2026-12-06 20:15:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1909,8,7,'2026-12-06 20:30:00','2026-12-06 22:40:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1910,5,8,'2026-12-06 10:00:00','2026-12-06 12:26:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1911,7,8,'2026-12-06 13:30:00','2026-12-06 16:45:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1912,8,8,'2026-12-06 17:00:00','2026-12-06 19:10:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1913,9,8,'2026-12-06 20:30:00','2026-12-06 22:31:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1914,7,9,'2026-12-06 10:00:00','2026-12-06 13:15:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1915,8,9,'2026-12-06 13:30:00','2026-12-06 15:40:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1916,9,9,'2026-12-06 17:00:00','2026-12-06 19:01:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1917,10,9,'2026-12-06 20:30:00','2026-12-06 23:05:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1918,8,10,'2026-12-06 10:00:00','2026-12-06 12:10:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1919,9,10,'2026-12-06 13:30:00','2026-12-06 15:31:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1920,10,10,'2026-12-06 17:00:00','2026-12-06 19:35:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1921,1,10,'2026-12-06 20:30:00','2026-12-06 22:44:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1922,9,11,'2026-12-06 10:00:00','2026-12-06 12:01:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1923,10,11,'2026-12-06 13:30:00','2026-12-06 16:05:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1924,1,11,'2026-12-06 17:00:00','2026-12-06 19:14:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1925,2,11,'2026-12-06 20:30:00','2026-12-06 23:31:00',14500.00,'ACTIVE','2026-12-01 15:11:05'),(1926,10,12,'2026-12-06 10:00:00','2026-12-06 12:35:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1927,1,12,'2026-12-06 13:30:00','2026-12-06 15:44:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1928,2,12,'2026-12-06 17:00:00','2026-12-06 20:01:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1929,3,12,'2026-12-06 20:30:00','2026-12-06 22:53:00',16000.00,'ACTIVE','2026-12-01 15:11:05'),(1930,9,1,'2026-12-07 10:00:00','2026-12-07 12:01:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1931,10,1,'2026-12-07 13:30:00','2026-12-07 16:05:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1932,1,1,'2026-12-07 17:00:00','2026-12-07 19:14:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1933,2,1,'2026-12-07 20:30:00','2026-12-07 23:31:00',9000.00,'ACTIVE','2026-12-01 15:11:05'),(1934,10,2,'2026-12-07 10:00:00','2026-12-07 12:35:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1935,1,2,'2026-12-07 13:30:00','2026-12-07 15:44:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1936,2,2,'2026-12-07 17:00:00','2026-12-07 20:01:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1937,3,2,'2026-12-07 20:30:00','2026-12-07 22:53:00',13500.00,'ACTIVE','2026-12-01 15:11:05'),(1938,1,3,'2026-12-07 10:00:00','2026-12-07 12:14:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1939,2,3,'2026-12-07 13:30:00','2026-12-07 16:31:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1940,3,3,'2026-12-07 17:00:00','2026-12-07 19:23:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1941,4,3,'2026-12-07 20:30:00','2026-12-07 22:19:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1942,2,4,'2026-12-07 10:00:00','2026-12-07 13:01:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1943,3,4,'2026-12-07 13:30:00','2026-12-07 15:53:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1944,4,4,'2026-12-07 17:00:00','2026-12-07 18:49:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1945,5,4,'2026-12-07 20:30:00','2026-12-07 22:56:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1946,3,5,'2026-12-07 10:00:00','2026-12-07 12:23:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1947,4,5,'2026-12-07 13:30:00','2026-12-07 15:19:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1948,5,5,'2026-12-07 17:00:00','2026-12-07 19:26:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1949,7,5,'2026-12-07 20:30:00','2026-12-07 23:45:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1950,4,6,'2026-12-07 10:00:00','2026-12-07 11:49:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1951,5,6,'2026-12-07 13:30:00','2026-12-07 15:56:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1952,7,6,'2026-12-07 17:00:00','2026-12-07 20:15:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1953,8,6,'2026-12-07 20:30:00','2026-12-07 22:40:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1954,5,7,'2026-12-07 10:00:00','2026-12-07 12:26:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1955,7,7,'2026-12-07 13:30:00','2026-12-07 16:45:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1956,8,7,'2026-12-07 17:00:00','2026-12-07 19:10:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1957,9,7,'2026-12-07 20:30:00','2026-12-07 22:31:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1958,7,8,'2026-12-07 10:00:00','2026-12-07 13:15:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1959,8,8,'2026-12-07 13:30:00','2026-12-07 15:40:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1960,9,8,'2026-12-07 17:00:00','2026-12-07 19:01:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1961,10,8,'2026-12-07 20:30:00','2026-12-07 23:05:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1962,8,9,'2026-12-07 10:00:00','2026-12-07 12:10:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1963,9,9,'2026-12-07 13:30:00','2026-12-07 15:31:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1964,10,9,'2026-12-07 17:00:00','2026-12-07 19:35:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1965,1,9,'2026-12-07 20:30:00','2026-12-07 22:44:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1966,9,10,'2026-12-07 10:00:00','2026-12-07 12:01:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1967,10,10,'2026-12-07 13:30:00','2026-12-07 16:05:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1968,1,10,'2026-12-07 17:00:00','2026-12-07 19:14:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1969,2,10,'2026-12-07 20:30:00','2026-12-07 23:31:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1970,10,11,'2026-12-07 10:00:00','2026-12-07 12:35:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1971,1,11,'2026-12-07 13:30:00','2026-12-07 15:44:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1972,2,11,'2026-12-07 17:00:00','2026-12-07 20:01:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1973,3,11,'2026-12-07 20:30:00','2026-12-07 22:53:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1974,1,12,'2026-12-07 10:00:00','2026-12-07 12:14:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1975,2,12,'2026-12-07 13:30:00','2026-12-07 16:31:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1976,3,12,'2026-12-07 17:00:00','2026-12-07 19:23:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1977,4,12,'2026-12-07 20:30:00','2026-12-07 22:19:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1978,10,1,'2026-12-08 10:00:00','2026-12-08 12:35:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1979,1,1,'2026-12-08 13:30:00','2026-12-08 15:44:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1980,2,1,'2026-12-08 17:00:00','2026-12-08 20:01:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1981,3,1,'2026-12-08 20:30:00','2026-12-08 22:53:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1982,1,2,'2026-12-08 10:00:00','2026-12-08 12:14:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1983,2,2,'2026-12-08 13:30:00','2026-12-08 16:31:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1984,3,2,'2026-12-08 17:00:00','2026-12-08 19:23:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1985,4,2,'2026-12-08 20:30:00','2026-12-08 22:19:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1986,2,3,'2026-12-08 10:00:00','2026-12-08 13:01:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1987,3,3,'2026-12-08 13:30:00','2026-12-08 15:53:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1988,4,3,'2026-12-08 17:00:00','2026-12-08 18:49:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1989,5,3,'2026-12-08 20:30:00','2026-12-08 22:56:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(1990,3,4,'2026-12-08 10:00:00','2026-12-08 12:23:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1991,4,4,'2026-12-08 13:30:00','2026-12-08 15:19:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1992,5,4,'2026-12-08 17:00:00','2026-12-08 19:26:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1993,7,4,'2026-12-08 20:30:00','2026-12-08 23:45:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(1994,4,5,'2026-12-08 10:00:00','2026-12-08 11:49:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1995,5,5,'2026-12-08 13:30:00','2026-12-08 15:56:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1996,7,5,'2026-12-08 17:00:00','2026-12-08 20:15:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1997,8,5,'2026-12-08 20:30:00','2026-12-08 22:40:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(1998,5,6,'2026-12-08 10:00:00','2026-12-08 12:26:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(1999,7,6,'2026-12-08 13:30:00','2026-12-08 16:45:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2000,8,6,'2026-12-08 17:00:00','2026-12-08 19:10:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2001,9,6,'2026-12-08 20:30:00','2026-12-08 22:31:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2002,7,7,'2026-12-08 10:00:00','2026-12-08 13:15:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2003,8,7,'2026-12-08 13:30:00','2026-12-08 15:40:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2004,9,7,'2026-12-08 17:00:00','2026-12-08 19:01:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2005,10,7,'2026-12-08 20:30:00','2026-12-08 23:05:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2006,8,8,'2026-12-08 10:00:00','2026-12-08 12:10:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2007,9,8,'2026-12-08 13:30:00','2026-12-08 15:31:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2008,10,8,'2026-12-08 17:00:00','2026-12-08 19:35:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2009,1,8,'2026-12-08 20:30:00','2026-12-08 22:44:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2010,9,9,'2026-12-08 10:00:00','2026-12-08 12:01:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2011,10,9,'2026-12-08 13:30:00','2026-12-08 16:05:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2012,1,9,'2026-12-08 17:00:00','2026-12-08 19:14:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2013,2,9,'2026-12-08 20:30:00','2026-12-08 23:31:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2014,10,10,'2026-12-08 10:00:00','2026-12-08 12:35:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2015,1,10,'2026-12-08 13:30:00','2026-12-08 15:44:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2016,2,10,'2026-12-08 17:00:00','2026-12-08 20:01:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2017,3,10,'2026-12-08 20:30:00','2026-12-08 22:53:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2018,1,11,'2026-12-08 10:00:00','2026-12-08 12:14:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2019,2,11,'2026-12-08 13:30:00','2026-12-08 16:31:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2020,3,11,'2026-12-08 17:00:00','2026-12-08 19:23:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2021,4,11,'2026-12-08 20:30:00','2026-12-08 22:19:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2022,2,12,'2026-12-08 10:00:00','2026-12-08 13:01:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2023,3,12,'2026-12-08 13:30:00','2026-12-08 15:53:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2024,4,12,'2026-12-08 17:00:00','2026-12-08 18:49:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2025,5,12,'2026-12-08 20:30:00','2026-12-08 22:56:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2026,1,1,'2026-12-09 10:00:00','2026-12-09 12:14:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2027,2,1,'2026-12-09 13:30:00','2026-12-09 16:31:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2028,3,1,'2026-12-09 17:00:00','2026-12-09 19:23:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2029,4,1,'2026-12-09 20:30:00','2026-12-09 22:19:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2030,2,2,'2026-12-09 10:00:00','2026-12-09 13:01:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2031,3,2,'2026-12-09 13:30:00','2026-12-09 15:53:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2032,4,2,'2026-12-09 17:00:00','2026-12-09 18:49:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2033,5,2,'2026-12-09 20:30:00','2026-12-09 22:56:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2034,3,3,'2026-12-09 10:00:00','2026-12-09 12:23:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2035,4,3,'2026-12-09 13:30:00','2026-12-09 15:19:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2036,5,3,'2026-12-09 17:00:00','2026-12-09 19:26:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2037,7,3,'2026-12-09 20:30:00','2026-12-09 23:45:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2038,4,4,'2026-12-09 10:00:00','2026-12-09 11:49:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2039,5,4,'2026-12-09 13:30:00','2026-12-09 15:56:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2040,7,4,'2026-12-09 17:00:00','2026-12-09 20:15:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2041,8,4,'2026-12-09 20:30:00','2026-12-09 22:40:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2042,5,5,'2026-12-09 10:00:00','2026-12-09 12:26:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2043,7,5,'2026-12-09 13:30:00','2026-12-09 16:45:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2044,8,5,'2026-12-09 17:00:00','2026-12-09 19:10:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2045,9,5,'2026-12-09 20:30:00','2026-12-09 22:31:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2046,7,6,'2026-12-09 10:00:00','2026-12-09 13:15:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2047,8,6,'2026-12-09 13:30:00','2026-12-09 15:40:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2048,9,6,'2026-12-09 17:00:00','2026-12-09 19:01:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2049,10,6,'2026-12-09 20:30:00','2026-12-09 23:05:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2050,8,7,'2026-12-09 10:00:00','2026-12-09 12:10:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2051,9,7,'2026-12-09 13:30:00','2026-12-09 15:31:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2052,10,7,'2026-12-09 17:00:00','2026-12-09 19:35:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2053,1,7,'2026-12-09 20:30:00','2026-12-09 22:44:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2054,9,8,'2026-12-09 10:00:00','2026-12-09 12:01:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2055,10,8,'2026-12-09 13:30:00','2026-12-09 16:05:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2056,1,8,'2026-12-09 17:00:00','2026-12-09 19:14:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2057,2,8,'2026-12-09 20:30:00','2026-12-09 23:31:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2058,10,9,'2026-12-09 10:00:00','2026-12-09 12:35:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2059,1,9,'2026-12-09 13:30:00','2026-12-09 15:44:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2060,2,9,'2026-12-09 17:00:00','2026-12-09 20:01:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2061,3,9,'2026-12-09 20:30:00','2026-12-09 22:53:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2062,1,10,'2026-12-09 10:00:00','2026-12-09 12:14:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2063,2,10,'2026-12-09 13:30:00','2026-12-09 16:31:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2064,3,10,'2026-12-09 17:00:00','2026-12-09 19:23:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2065,4,10,'2026-12-09 20:30:00','2026-12-09 22:19:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2066,2,11,'2026-12-09 10:00:00','2026-12-09 13:01:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2067,3,11,'2026-12-09 13:30:00','2026-12-09 15:53:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2068,4,11,'2026-12-09 17:00:00','2026-12-09 18:49:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2069,5,11,'2026-12-09 20:30:00','2026-12-09 22:56:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2070,3,12,'2026-12-09 10:00:00','2026-12-09 12:23:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2071,4,12,'2026-12-09 13:30:00','2026-12-09 15:19:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2072,5,12,'2026-12-09 17:00:00','2026-12-09 19:26:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2073,7,12,'2026-12-09 20:30:00','2026-12-09 23:45:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2074,2,1,'2026-12-10 10:00:00','2026-12-10 13:01:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2075,3,1,'2026-12-10 13:30:00','2026-12-10 15:53:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2076,4,1,'2026-12-10 17:00:00','2026-12-10 18:49:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2077,5,1,'2026-12-10 20:30:00','2026-12-10 22:56:00',9000.00,'ACTIVE','2026-12-01 15:11:06'),(2078,3,2,'2026-12-10 10:00:00','2026-12-10 12:23:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2079,4,2,'2026-12-10 13:30:00','2026-12-10 15:19:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2080,5,2,'2026-12-10 17:00:00','2026-12-10 19:26:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2081,7,2,'2026-12-10 20:30:00','2026-12-10 23:45:00',13500.00,'ACTIVE','2026-12-01 15:11:06'),(2082,4,3,'2026-12-10 10:00:00','2026-12-10 11:49:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2083,5,3,'2026-12-10 13:30:00','2026-12-10 15:56:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2084,7,3,'2026-12-10 17:00:00','2026-12-10 20:15:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2085,8,3,'2026-12-10 20:30:00','2026-12-10 22:40:00',14500.00,'ACTIVE','2026-12-01 15:11:06'),(2086,5,4,'2026-12-10 10:00:00','2026-12-10 12:26:00',16000.00,'ACTIVE','2026-12-01 15:11:06'),(2087,7,4,'2026-12-10 13:30:00','2026-12-10 16:45:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2088,8,4,'2026-12-10 17:00:00','2026-12-10 19:10:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2089,9,4,'2026-12-10 20:30:00','2026-12-10 22:31:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2090,7,5,'2026-12-10 10:00:00','2026-12-10 13:15:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2091,8,5,'2026-12-10 13:30:00','2026-12-10 15:40:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2092,9,5,'2026-12-10 17:00:00','2026-12-10 19:01:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2093,10,5,'2026-12-10 20:30:00','2026-12-10 23:05:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2094,8,6,'2026-12-10 10:00:00','2026-12-10 12:10:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2095,9,6,'2026-12-10 13:30:00','2026-12-10 15:31:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2096,10,6,'2026-12-10 17:00:00','2026-12-10 19:35:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2097,1,6,'2026-12-10 20:30:00','2026-12-10 22:44:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2098,9,7,'2026-12-10 10:00:00','2026-12-10 12:01:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2099,10,7,'2026-12-10 13:30:00','2026-12-10 16:05:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2100,1,7,'2026-12-10 17:00:00','2026-12-10 19:14:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2101,2,7,'2026-12-10 20:30:00','2026-12-10 23:31:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2102,10,8,'2026-12-10 10:00:00','2026-12-10 12:35:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2103,1,8,'2026-12-10 13:30:00','2026-12-10 15:44:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2104,2,8,'2026-12-10 17:00:00','2026-12-10 20:01:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2105,3,8,'2026-12-10 20:30:00','2026-12-10 22:53:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2106,1,9,'2026-12-10 10:00:00','2026-12-10 12:14:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2107,2,9,'2026-12-10 13:30:00','2026-12-10 16:31:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2108,3,9,'2026-12-10 17:00:00','2026-12-10 19:23:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2109,4,9,'2026-12-10 20:30:00','2026-12-10 22:19:00',9000.00,'ACTIVE','2026-12-01 15:11:07'),(2110,2,10,'2026-12-10 10:00:00','2026-12-10 13:01:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2111,3,10,'2026-12-10 13:30:00','2026-12-10 15:53:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2112,4,10,'2026-12-10 17:00:00','2026-12-10 18:49:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2113,5,10,'2026-12-10 20:30:00','2026-12-10 22:56:00',13500.00,'ACTIVE','2026-12-01 15:11:07'),(2114,3,11,'2026-12-10 10:00:00','2026-12-10 12:23:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2115,4,11,'2026-12-10 13:30:00','2026-12-10 15:19:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2116,5,11,'2026-12-10 17:00:00','2026-12-10 19:26:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2117,7,11,'2026-12-10 20:30:00','2026-12-10 23:45:00',14500.00,'ACTIVE','2026-12-01 15:11:07'),(2118,4,12,'2026-12-10 10:00:00','2026-12-10 11:49:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2119,5,12,'2026-12-10 13:30:00','2026-12-10 15:56:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2120,7,12,'2026-12-10 17:00:00','2026-12-10 20:15:00',16000.00,'ACTIVE','2026-12-01 15:11:07'),(2121,8,12,'2026-12-10 20:30:00','2026-12-10 22:40:00',16000.00,'ACTIVE','2026-12-01 15:11:07');
/*!40000 ALTER TABLE `showtimes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `staff_error_logs`
--

DROP TABLE IF EXISTS `staff_error_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `staff_error_logs` (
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
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `staff_error_logs`
--

LOCK TABLES `staff_error_logs` WRITE;
/*!40000 ALTER TABLE `staff_error_logs` DISABLE KEYS */;
INSERT INTO `staff_error_logs` VALUES (6,1,582,582,17,7,'WRONG_FOOD_DELIVERED','MEDIUM','Staff accidentally handed Sprite instead of Coca-Cola; exchanged immediately at counter.',NULL,NULL,'LOGGED','2026-11-21 21:37:49','2026-11-21 21:37:49','2026-11-21 21:37:49',NULL,NULL,NULL,0);
/*!40000 ALTER TABLE `staff_error_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tickets`
--

DROP TABLE IF EXISTS `tickets`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tickets` (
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
) ENGINE=InnoDB AUTO_INCREMENT=105 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tickets`
--

LOCK TABLES `tickets` WRITE;
/*!40000 ALTER TABLE `tickets` DISABLE KEYS */;
INSERT INTO `tickets` VALUES (1,2,1,NULL,90000.00,90000.00,0.00,90000.00,3,'TCK-20261116-8110-A1','5bb2f535faa190b5cf7f51db26218c7d347d1fdf61c36017958ff256c3110cf8','USED','NONE','2026-11-16 19:55:39','2026-11-16 20:01:37','2026-11-16 20:01:37',3),(2,2,1,NULL,90000.00,90000.00,0.00,90000.00,4,'TCK-20261116-8110-A2','cb167f39ef90e8176c2552420fb5608d99539624e1b61a035baa635e55df4e81','USED','NONE','2026-11-16 19:55:39','2026-11-16 20:01:37','2026-11-16 20:01:37',3),(3,5,33,NULL,120000.00,120000.00,0.00,120000.00,5,'TCK-20261116-1225-C5','79f1bbc23cbbd07dbd36c8b398caa9b7faf2ddee88e1508cffac6ca8883f9cc1','USED','NONE','2026-11-16 20:16:38','2026-11-16 20:18:20','2026-11-16 20:18:20',1),(4,5,33,NULL,120000.00,120000.00,0.00,120000.00,6,'TCK-20261116-1225-C6','d62746dde3015142551e4e082975487c0fcacb730b69ceafcf2767eb19b9d2f6','USED','NONE','2026-11-16 20:16:38','2026-11-16 20:18:20','2026-11-16 20:18:20',1),(5,7,33,NULL,90000.00,90000.00,0.00,90000.00,9,'TCK-20261116-8735-A3','c71f04d03bbeb889c1e3a62a2c12d19cec999a2bccc684b8f022ffd7fcae73aa','VALID','NONE','2026-11-16 20:39:36',NULL,NULL,NULL),(6,7,33,NULL,90000.00,90000.00,0.00,90000.00,10,'TCK-20261116-8735-A4','af6bf16f78e9d0fa0e938d3397179ef1d40d0c60af4f48cf3a3d0e3c6c42952a','VALID','NONE','2026-11-16 20:39:36',NULL,NULL,NULL),(7,8,122,NULL,12000.00,12000.00,0.00,12000.00,11,'TCK-20261116-3484-C8','ae93e50b35b6c4917b604ecaeebf84282c1dfdf3cc0cc786b403841dd96e6e0a','USED','NONE','2026-11-16 20:48:18','2026-11-17 01:57:43','2026-11-17 01:57:43',1),(8,8,122,NULL,12000.00,12000.00,0.00,12000.00,12,'TCK-20261116-3484-C9','b8bd78ce43b34641c5ff61aed5e2a81e381a2b9af65ca3146edfecb1832d5357','USED','NONE','2026-11-16 20:48:18','2026-11-17 01:57:43','2026-11-17 01:57:43',1),(9,9,778,NULL,12000.00,12000.00,0.00,12000.00,13,'TCK-20261117-6774-E9','d38b98d544a3f0c7a6e50cbfd1c6e97e7f0b6a76aa03b735e67e838e898b2864','VALID','NONE','2026-11-17 10:50:02',NULL,NULL,NULL),(10,9,778,NULL,12000.00,12000.00,0.00,12000.00,14,'TCK-20261117-6774-E10','3186c028f5dbbcdb42d1082241e7893af5f63e7fa77fb60e81a48343bc7ac233','VALID','NONE','2026-11-17 10:50:02',NULL,NULL,NULL),(11,10,778,NULL,12000.00,12000.00,0.00,12000.00,15,'TCK-20261117-1821-D9','8b038a0b566f7323e627732a1dac77ff15139757c616bd0301c1ce1f3c26a239','VALID','NONE','2026-11-17 10:58:04',NULL,NULL,NULL),(12,10,778,NULL,12000.00,12000.00,0.00,12000.00,16,'TCK-20261117-1821-D10','1baa35d9e61f99b0b34180dfa55b90ee183ae2006bba12ca6db4415b351f3e1e','VALID','NONE','2026-11-17 10:58:04',NULL,NULL,NULL),(13,11,763,NULL,12000.00,12000.00,0.00,12000.00,17,'TCK-20261117-8499-E10','cf00b00a33192f5b59bb6e79679b3ebad8a50d56ac0da536178b33e9bc4fb2f7','VALID','NONE','2026-11-17 12:46:40',NULL,NULL,NULL),(14,12,764,NULL,12000.00,12000.00,0.00,12000.00,18,'TCK-20261117-3050-E9','dcd912efb978d475201729290414e851219cca3940af57c818b9f9c3f2e9a774','VALID','NONE','2026-11-17 12:51:19',NULL,NULL,NULL),(15,16,911,NULL,16000.00,16000.00,0.00,16000.00,24,'TCK-20261117-4375-D6','43d746c4a2eeb8aa51be54a6e84330d16dc9d8ed01eb35b3498a59ce497c7798','VALID','NONE','2026-11-17 14:59:41',NULL,NULL,NULL),(16,16,911,NULL,16000.00,16000.00,0.00,16000.00,25,'TCK-20261117-4375-D7','e64df721ccd585d7ab4ca85da30bfc5cc504331a2dbb1e92dac3a267dd6d0a2d','VALID','NONE','2026-11-17 14:59:41',NULL,NULL,NULL),(45,67,1665,49,4000.00,4000.00,0.00,4000.00,71,'TCK-20261128-8650-E9','b1dd538b8d933468f47fea6390f1ee2895ef17fdb4355c672f50847865479253','REFUNDED','REFUNDED','2026-11-28 19:09:02',NULL,NULL,NULL),(46,67,1665,50,4000.00,4000.00,0.00,4000.00,72,'TCK-20261128-8650-E10','92640140d3fa441dbfd3175ff2daa56ad44d5a36dcbaf937eaca6fc467cc5185','REFUNDED','REFUNDED','2026-11-28 19:09:02',NULL,NULL,NULL),(103,69,1677,359,19500.00,19500.00,0.00,19500.00,75,'TCK-20261201-3926-F9','4e4c87e70412dacde4eb49885f0c8dbdcc38b3c46f16e304eaac34b74d19eff2','REFUNDED','REFUNDED','2026-12-01 15:36:25',NULL,NULL,NULL),(104,69,1677,360,19500.00,19500.00,0.00,19500.00,76,'TCK-20261201-3926-F10','5afb1b5d7893ceb765d4a6d7873d22568edd2e674c827b0318bd92af5006ebc2','REFUNDED','REFUNDED','2026-12-01 15:36:25',NULL,NULL,NULL);
/*!40000 ALTER TABLE `tickets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_activity_logs`
--

DROP TABLE IF EXISTS `user_activity_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_activity_logs` (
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
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_activity_logs`
--

LOCK TABLES `user_activity_logs` WRITE;
/*!40000 ALTER TABLE `user_activity_logs` DISABLE KEYS */;
INSERT INTO `user_activity_logs` VALUES (1,187,'admin@gmail.com','ADMIN','PAGE_VIEW','/admin/activity-logs','Audit & Activity Logs','127.0.0.1','Vietnam (Local Dev)','Edge on Windows','2026-12-02 08:51:57'),(2,187,'admin@gmail.com','ADMIN','PAGE_VIEW','/admin/appeals','/admin/appeals','127.0.0.1','Vietnam (Local Dev)','Edge on Windows','2026-12-02 08:52:03'),(3,187,'admin@gmail.com','ADMIN','PAGE_VIEW','/admin/activity-logs','Audit & Activity Logs','127.0.0.1','Vietnam (Local Dev)','Edge on Windows','2026-12-02 08:52:05');
/*!40000 ALTER TABLE `user_activity_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_notifications`
--

DROP TABLE IF EXISTS `user_notifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_notifications` (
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
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_notifications`
--

LOCK TABLES `user_notifications` WRITE;
/*!40000 ALTER TABLE `user_notifications` DISABLE KEYS */;
INSERT INTO `user_notifications` VALUES (1,625,'REFUND_PAYOUT_SUCCEEDED','NOTIF:REFUND_PAYOUT_SUCCEEDED:70:RFD-70-A7:U625','Chi trả hoàn tiền thành công cho đơn #RFD-20261201-7208','Khoản hoàn tiền 39.000 VND cho yêu cầu #RFD-20261201-7208 đã được chi trả qua PayOS (mã giao dịch: RFD-70-A7). Nhấn vào đây để xem chi tiết đơn hoàn tiền.','/my-refunds/RFD-20261201-7208',70,NULL,0,NULL,'2026-12-02 00:30:54');
/*!40000 ALTER TABLE `user_notifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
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
) ENGINE=InnoDB AUTO_INCREMENT=626 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'System Administrator','admin@boxcinema.vn','0901000001','$argon2id$v=19$m=19456,t=2,p=1$x0lHk4zT/CiricTz/EdOTg$zmYwV2zdFlxGnyfQ7DwxRoGxUn0Shmep0/P6mKKMe5E',NULL,'ADMIN',1,'ACTIVE',NULL,'2026-11-16 14:05:05','2026-11-17 13:09:39',NULL),(2,'David Miller (Manager)','manager@boxcinema.vn','0901000002','.HMvqopLFde.EV2HoS0ArjXn707jvErKbeA77DV57a',NULL,'MANAGER',1,'ACTIVE',NULL,'2026-11-16 14:05:05','2026-11-16 23:29:19',NULL),(3,'Sarah Jenkins (Staff)','staff@boxcinema.vn','0901000003','.HMvqopLFde.EV2HoS0ArjXn707jvErKbeA77DV57a',NULL,'STAFF',1,'ACTIVE',NULL,'2026-11-16 14:05:05','2026-11-16 23:29:19',NULL),(4,'Alex Nguyen (Customer)','customer@gmail.com','0901000004','\\.ZeyMlc5v3yyn8NYqZurXnG.LS21Ud68BC',NULL,'CUSTOMER',NULL,'ACTIVE',NULL,'2026-11-16 14:05:05','2026-11-16 18:54:31',NULL),(5,'Alex Nguyen','alex@boxcinema.com','0901234567','\\.ZeyMlc5v3yyn8NYqZurXnG.LS21Ud68BC',NULL,'CUSTOMER',NULL,'ACTIVE',NULL,'2026-11-16 14:34:31','2026-11-16 18:54:31',NULL),(6,'Minh Tran (Staff)','staff@boxcinema.com','0901234568','.HMvqopLFde.EV2HoS0ArjXn707jvErKbeA77DV57a',NULL,'STAFF',1,'ACTIVE',NULL,'2026-11-16 14:34:31','2026-11-21 20:43:09',NULL),(7,'Linh Pham (Manager)','manager@boxcinema.com','0901234569','.HMvqopLFde.EV2HoS0ArjXn707jvErKbeA77DV57a',NULL,'MANAGER',1,'ACTIVE',NULL,'2026-11-16 14:34:31','2026-11-21 20:43:09',NULL),(8,'Doanh Nguyen','doanhnguyenvan47@gmail.com','+84869163118',NULL,'102278904651505245542','CUSTOMER',NULL,'ACTIVE',NULL,'2026-11-16 14:35:35','2026-11-16 14:40:04',NULL),(9,'System Administrator','admin@boxcinema.com','0901000099','$2a$10$ibmjNoYWS33i1NuO4QO00O5LHGvJxb0m9S9.LghpSitf2FUrBUct2',NULL,'ADMIN',1,'ACTIVE',NULL,'2026-11-16 14:45:26','2026-11-17 13:09:20',NULL),(10,'BOX Cinema Administrator','adminq@gmail.com','0123456789','$2a$10$OZhm5oyWB74.HMvqopLFde.EV2HoS0ArjXn707jvErKbeA77DV57a',NULL,'ADMIN',NULL,'ACTIVE',NULL,'2026-11-16 14:50:45','2026-11-16 23:28:46',NULL),(11,'8 Đặng Ích Dũng','dangichdung87@gmail.com','+84967629020','$argon2id$v=19$m=19456,t=2,p=1$lMe/myszH/SVBBTA6+51hA$QYGfK9IbmhHASy+gsQGmlLHdPbIeGe6QiyZgg6XEfnQ','108549186865318130887','CUSTOMER',NULL,'ACTIVE',NULL,'2026-11-16 18:51:11','2026-11-17 00:18:14',NULL),(186,'Dũng Đặng','dangichdung88@gmail.com','+84967629029',NULL,'107588267891579757628','CUSTOMER',NULL,'ACTIVE',NULL,'2026-11-16 20:58:36','2026-11-16 20:58:36',NULL),(187,'BOX Cinema Administrator','admin@gmail.com','0909999991','$argon2id$v=19$m=19456,t=2,p=1$JZ+KlROohH4I2o1iWVaoFw$4Nq4/GuKRj0n/7CquQsH7kv7SLTFzkVpzSIk7lY31Ps',NULL,'ADMIN',NULL,'ACTIVE','2026-12-02 08:46:30','2026-11-16 23:26:07','2026-12-02 08:46:30',NULL),(582,'QA Staff Branch 1','qa_staff@boxcinema.vn','0988000001','$argon2id$v=19$m=19456,t=2,p=1$B6DZp7x46epgsIFJxgIItw$MogZe1XahaUwpQwJZX+LIhtQ4OF5Cbm2SK/yEccfxAI',NULL,'STAFF',1,'ACTIVE',NULL,'2026-11-21 21:31:35','2026-11-21 21:32:22',NULL),(583,'QA Manager Branch 1','qa_manager@boxcinema.vn','0988000002','$argon2id$v=19$m=19456,t=2,p=1$osdLxyHMEaajBt1azj217Q$eISsmS4dHLr6WbaZiYmcJgtUH1AK5Q1GRqM+9YUKg64',NULL,'MANAGER',1,'ACTIVE',NULL,'2026-11-21 21:31:35','2026-11-21 21:32:25',NULL),(584,'QA Admin Global','qa_admin@boxcinema.vn','0988000003','$argon2id$v=19$m=19456,t=2,p=1$swKka/1HsPpvytTt6AmfTA$lt+KWHNSveA+Pn3P47lElaL+iz9EFiO9H31SXR+bfAI',NULL,'ADMIN',1,'ACTIVE',NULL,'2026-11-21 21:31:35','2026-11-21 21:32:27',NULL),(625,'8 Đặng Ích Dũng','doanhnguyenvan273@gmail.com','+84967629021','$argon2id$v=19$m=19456,t=2,p=1$aSib8EgVUnhU9THXYHoshA$X71Qo+yZTwZAlKjpmiI1yX+n38hESxvLWXVIF+lY0co',NULL,'CUSTOMER',NULL,'ACTIVE',NULL,'2026-11-28 18:52:19','2026-11-28 18:53:46',NULL);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `voucher_recoveries`
--

DROP TABLE IF EXISTS `voucher_recoveries`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `voucher_recoveries` (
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
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `voucher_recoveries`
--

LOCK TABLES `voucher_recoveries` WRITE;
/*!40000 ALTER TABLE `voucher_recoveries` DISABLE KEYS */;
/*!40000 ALTER TABLE `voucher_recoveries` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'box_cinema'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-02  8:53:58
