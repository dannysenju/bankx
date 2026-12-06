CREATE DATABASE IF NOT EXISTS customer_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS account_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE customer_db;

CREATE TABLE IF NOT EXISTS `person` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(200) NOT NULL,
  `gender` varchar(2) NOT NULL,
  `birth_date` date NOT NULL,
  `identification` varchar(20) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `phone` varchar(20) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) NOT NULL DEFAULT 'admin',
  `updated_at` datetime DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_person_identification` (`identification`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `client` (
  `id` bigint NOT NULL,
  `client_id` varchar(20) NOT NULL,
  `password` varchar(100) NOT NULL,
  `status` varchar(10) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_client_client_id` (`client_id`),
  CONSTRAINT `fk_client_person` FOREIGN KEY (`id`) REFERENCES `person` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `outbox_event` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `event_id` varchar(36) NOT NULL,
  `aggregate_id` varchar(20) NOT NULL,
  `event_type` varchar(50) NOT NULL,
  `payload` text NOT NULL,
  `published_at` datetime DEFAULT NULL,
  `attempts` int NOT NULL DEFAULT '0',
  `last_error` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) NOT NULL DEFAULT 'admin',
  `updated_at` datetime DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_outbox_event_event_id` (`event_id`),
  KEY `idx_outbox_event_published_at` (`published_at`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO person (id, name, gender, birth_date, identification, address, phone) VALUES
  (1, 'Jose Lema', 'M', '1985-03-12', '1061715643', 'Otavalo sn y principal', '098254785'),
  (2, 'Marianela Montalvo', 'F', '1990-07-25', '1045789632', 'Amazonas y NNUU', '097548965'),
  (3, 'Juan Osorio', 'M', '1988-11-03', '1098765432', '13 junio y Equinoccial', '098874587');

INSERT INTO client (id, client_id, password, status) VALUES
  (1, '1061715643', '$2a$12$CS0BToyaCKPKQRVsF3shVeWxBF.b60urHYDjWXfb0RtC/dZpSBVc2', 'ACTIVE'),
  (2, '1045789632', '$2a$12$IIMY9r04WNukg7fGfWWtUOgnYnp4WbTRbW3CsKyLRLPPrZdNA7Vo2', 'ACTIVE'),
  (3, '1098765432', '$2a$12$F7sXMukLCQzQj8SciIRLC.oh5lJN1gp7fUWpPEe9Mo5KoeJRFRl5u', 'ACTIVE');

USE account_db;
CREATE TABLE IF NOT EXISTS `client` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `client_id` varchar(20) NOT NULL,
  `name` varchar(200) NOT NULL,
  `status` varchar(10) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) NOT NULL DEFAULT 'admin',
  `updated_at` datetime DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_client_client_id` (`client_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `account` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `account_number` varchar(10) NOT NULL,
  `account_type` varchar(10) NOT NULL,
  `initial_balance` decimal(19,2) NOT NULL,
  `available_balance` decimal(19,2) NOT NULL,
  `status` varchar(10) NOT NULL,
  `client_id` varchar(20) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) NOT NULL DEFAULT 'admin',
  `updated_at` datetime DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_account_account_number` (`account_number`),
  KEY `idx_account_client_id` (`client_id`),
  CONSTRAINT `fk_account_client` FOREIGN KEY (`client_id`) REFERENCES `client` (`client_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `account_number_sequence` (
  `account_type` varchar(10) NOT NULL,
  `last_number` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`account_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `movement` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `movement_type` varchar(20) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `from_account_id` bigint DEFAULT NULL,
  `to_account_id` bigint DEFAULT NULL,
  `from_balance_after` decimal(19,2) DEFAULT NULL,
  `to_balance_after` decimal(19,2) DEFAULT NULL,
  `external_bank_code` varchar(20) DEFAULT NULL,
  `external_account_number` varchar(34) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) NOT NULL DEFAULT 'admin',
  `updated_at` datetime DEFAULT NULL,
  `updated_by` varchar(50) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `idempotency_key` varchar(64) DEFAULT NULL,
  `request_hash` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_movement_idempotency_key` (`idempotency_key`),
  KEY `idx_movement_from_account_created_at` (`from_account_id`,`created_at`),
  KEY `idx_movement_to_account_created_at` (`to_account_id`,`created_at`),
  CONSTRAINT `fk_movement_from_account` FOREIGN KEY (`from_account_id`) REFERENCES `account` (`id`),
  CONSTRAINT `fk_movement_to_account` FOREIGN KEY (`to_account_id`) REFERENCES `account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO client (client_id, name, status) VALUES
  ('1061715643', 'Jose Lema', 'ACTIVE'),
  ('1045789632', 'Marianela Montalvo', 'ACTIVE'),
  ('1098765432', 'Juan Osorio', 'ACTIVE');

INSERT INTO account_number_sequence (account_type, last_number) VALUES
  ('SAVINGS', 0),
  ('CHECKING', 0),
  ('WALLET', 0);