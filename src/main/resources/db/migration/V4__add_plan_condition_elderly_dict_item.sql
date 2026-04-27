INSERT INTO `sys_biz_dict_item` (`dict_key`, `item_label`, `item_name`, `item_value`, `sort_order`, `status`)
VALUES ('planConditionElderlyList', NULL, '老年人(>80岁)', 'elderly', 1, 1)
ON DUPLICATE KEY UPDATE
  `item_label` = VALUES(`item_label`),
  `item_name` = VALUES(`item_name`),
  `sort_order` = VALUES(`sort_order`),
  `status` = VALUES(`status`);
