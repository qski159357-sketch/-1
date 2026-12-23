-- =====================================================================
-- 多高校食堂接入升级脚本（首批接入：哈尔滨地区 5 所高校）
-- 幂等执行，可直接应用于 node1 MySQL campus_dining 库
-- =====================================================================
USE `campus_dining`;
SET NAMES utf8mb4;

-- 1. 新增高校表 (支持接入全国任意高校)
CREATE TABLE IF NOT EXISTS `university` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(120) NOT NULL UNIQUE COMMENT '高校全称',
  `short_name` VARCHAR(40) NOT NULL COMMENT '高校简称',
  `city` VARCHAR(64) NOT NULL DEFAULT '哈尔滨' COMMENT '所在城市',
  `district` VARCHAR(64) DEFAULT NULL COMMENT '所在城区',
  `address` VARCHAR(255) DEFAULT NULL COMMENT '主校区地址',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1已接入 0停用',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='接入高校表';

-- 2. 为 canteen 与 sys_user 增加 university_id 字段（幂等）
SET @c_col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='campus_dining' AND TABLE_NAME='canteen' AND COLUMN_NAME='university_id');
SET @sql_c = IF(@c_col = 0, "ALTER TABLE canteen ADD COLUMN university_id BIGINT NOT NULL DEFAULT 1 COMMENT '所属高校ID' AFTER id", "SELECT 1");
PREPARE s_c FROM @sql_c; EXECUTE s_c; DEALLOCATE PREPARE s_c;

SET @u_col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='campus_dining' AND TABLE_NAME='sys_user' AND COLUMN_NAME='university_id');
SET @sql_u = IF(@u_col = 0, "ALTER TABLE sys_user ADD COLUMN university_id BIGINT DEFAULT 1 COMMENT '所属高校ID' AFTER dorm_address", "SELECT 1");
PREPARE s_u FROM @sql_u; EXECUTE s_u; DEALLOCATE PREPARE s_u;

-- 3. 首批接入哈尔滨地区 5 所高校
INSERT INTO `university` (`id`, `name`, `short_name`, `city`, `district`, `address`) VALUES
(1, '哈尔滨工业大学', '哈工大', '哈尔滨', '南岗区', '西大直街92号（一校区）'),
(2, '哈尔滨工程大学', '哈工程', '哈尔滨', '南岗区', '南通大街145号'),
(3, '东北林业大学', '东北林大', '哈尔滨', '香坊区', '和兴路26号'),
(4, '东北农业大学', '东北农大', '哈尔滨', '香坊区', '长江路600号'),
(5, '黑龙江大学', '黑大', '哈尔滨', '南岗区', '学府路74号')
ON DUPLICATE KEY UPDATE
  `short_name` = VALUES(`short_name`),
  `city` = VALUES(`city`),
  `district` = VALUES(`district`),
  `address` = VALUES(`address`);

-- 4. 更新原有 3 个食堂并补齐哈尔滨 5 所高校代表食堂（共 9 个食堂）
UPDATE `canteen` SET `university_id` = 1, `name` = '学苑楼食堂（哈工大一校区）', `location` = '哈工大一校区学苑楼 1-3层', `description` = '哈工大高人气食堂，主打东北锅包肉、地三鲜、红肠炒饭与自选快餐。' WHERE `id` = 1;
UPDATE `canteen` SET `university_id` = 2, `name` = '大美二食堂（哈工程）', `location` = '哈工程11号楼北侧', `description` = '哈工程网红食堂，铁板黑椒肥牛、酸菜白肉血肠锅与轻食沙拉广受好评。' WHERE `id` = 2;
UPDATE `canteen` SET `university_id` = 3, `name` = '颐丰园食堂（东北林大）', `location` = '东北林大主校区东侧', `description` = '东林标志性食堂，砂锅米线、铁锅炖鸡块与夜市烤冷面支持宿舍直达。' WHERE `id` = 3;

INSERT INTO `canteen` (`id`, `university_id`, `name`, `location`, `open_hours`, `description`, `rating`, `delivery_fee`, `avg_delivery_min`, `status`) VALUES
(4, 1, '学士楼清真与面食馆（哈工大）', '哈工大一校区学士楼 1-2层', '06:30-21:00', '现拉牛肉面、新疆大盘鸡拌面、烤包子与特色面点。', 4.88, 2.00, 18, 1),
(5, 2, '美食城 · 轻食茶咖（哈工程）', '哈工程军工操场西侧', '07:30-22:30', '减脂轻食碗、现磨咖啡与哈尔滨特色冻梨特调饮品。', 4.91, 2.00, 20, 1),
(6, 3, '丹青楼风味食集（东北林大）', '东北林大丹青楼南侧', '07:00-22:00', '川湘小炒、东北麻辣拌、手工水饺与夜宵小吃。', 4.82, 2.00, 22, 1),
(7, 4, '北一食堂 · 农大风味（东北农大）', '东北农大北区生活广场', '06:30-21:30', '东农自产鲜奶酸奶、东北溜肉段、现烤红肠煎饼。', 4.89, 2.00, 20, 1),
(8, 5, 'A区综合食堂（黑龙江大学）', '黑大A区教学区旁', '06:30-22:00', '韩式石锅拌饭、广式烧腊、东北铁板炒饭与瓦罐汤。', 4.84, 2.00, 21, 1)
ON DUPLICATE KEY UPDATE
  `university_id` = VALUES(`university_id`),
  `name` = VALUES(`name`),
  `location` = VALUES(`location`),
  `description` = VALUES(`description`);

-- 5. 为新接入的哈尔滨高校食堂补充特色菜品（按名称幂等插入）
INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 1, '1F-东北风味', '正宗哈尔滨老式锅包肉盖饭', '主食', 16.50, 120, 960, 4.96, '外酥里嫩酸甜爽口，哈工大学生点单榜第一'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '正宗哈尔滨老式锅包肉盖饭');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 4, '1F-西北风味', '新疆大盘鸡手工宽面', '面食', 18.00, 90, 645, 4.90, '现扯皮带面配软糯土豆与大块鸡肉，分量十足'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '新疆大盘鸡手工宽面');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 2, '2F-龙江炖菜', '东北酸菜白肉血肠砂锅', '主食', 17.00, 80, 588, 4.89, '哈尔滨冬日暖身必点，酸菜爽脆白肉不腻'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '东北酸菜白肉血肠砂锅');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 5, '1F-冰城茶饮', '哈尔滨冻梨生椰拿铁', '饮品', 11.90, 150, 812, 4.94, '东北冻梨汁融合冷萃咖啡，冰城校园限定爆款'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '哈尔滨冻梨生椰拿铁');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 6, '1F-抚顺风味', '东北黏糊麻辣拌（加丸子豆皮）', '小吃', 14.50, 130, 730, 4.86, '浓香麻酱配酸甜辣汁，东林人气夜宵'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '东北黏糊麻辣拌（加丸子豆皮）');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 7, '1F-东农乳品', '东农自产低温鲜奶酸奶杯', '饮品', 6.50, 200, 1180, 4.98, '东北农大校园牧场直供，浓稠醇香'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '东农自产低温鲜奶酸奶杯');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 7, '2F-龙江小炒', '招牌东北溜肉段套餐', '主食', 16.00, 100, 690, 4.91, '外焦里嫩咸香下饭，配青椒胡萝卜与米饭'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '招牌东北溜肉段套餐');

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`)
SELECT 8, '1F-韩式料理', '黑大招牌肥牛石锅拌饭', '主食', 17.50, 110, 765, 4.88, '滋滋锅巴配秘制韩式甜辣酱与溏心蛋'
WHERE NOT EXISTS (SELECT 1 FROM dish WHERE name = '黑大招牌肥牛石锅拌饭');

-- 6. 同步更新演示账号昵称与默认所属高校（哈尔滨工业大学）
UPDATE `sys_user` SET `university_id` = 1, `dorm_address` = '哈工大一校区 A01公寓 402室' WHERE `username` = 'student';
UPDATE `sys_user` SET `university_id` = 1, `nickname` = '哈工大·学苑楼食堂店长', `dorm_address` = '哈工大一校区学苑楼 1-3层' WHERE `username` = 'merchant';
