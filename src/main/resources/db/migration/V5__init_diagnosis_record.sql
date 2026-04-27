CREATE TABLE IF NOT EXISTS `diagnosis_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `patient_id` VARCHAR(64) NOT NULL,
  `module_code` VARCHAR(64) NOT NULL,
  `form_data_json` LONGTEXT NULL,
  `result_json` LONGTEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_diagnosis_record_patient_module` (`patient_id`, `module_code`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
