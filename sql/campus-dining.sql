-- =====================================================================
-- 校园用餐系统 (Campus Dining System) MySQL 8.0 初始化脚本
-- 对应 PPT 节点一 (node1.itcast.cn) 数据库初始化流程
-- 导入命令: mysql -uroot -pAa123456. < campus-dining.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS `campus_dining`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `campus_dining`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 用户表 (学生 / 配送员 / 商家 / 管理员)
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL UNIQUE,
  `password` VARCHAR(128) NOT NULL,
  `nickname` VARCHAR(64) NOT NULL,
  `role` VARCHAR(32) NOT NULL DEFAULT 'STUDENT' COMMENT 'STUDENT学生 / RIDER配送员 / MERCHANT商家 / ADMIN管理员',
  `phone` VARCHAR(32) DEFAULT NULL,
  `dorm_address` VARCHAR(255) DEFAULT NULL,
  `canteen_id` BIGINT DEFAULT NULL COMMENT '商家所属食堂ID',
  `rider_id` BIGINT DEFAULT NULL COMMENT '配送员关联rider表ID',
  `avatar` VARCHAR(512) DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 2. 食堂与档口表
DROP TABLE IF EXISTS `canteen`;
CREATE TABLE `canteen` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL COMMENT '食堂名称',
  `location` VARCHAR(200) NOT NULL COMMENT '位置',
  `open_hours` VARCHAR(64) NOT NULL DEFAULT '06:30-21:30',
  `description` VARCHAR(500) DEFAULT NULL,
  `rating` DECIMAL(3,2) NOT NULL DEFAULT 4.80,
  `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 2.00,
  `avg_delivery_min` INT NOT NULL DEFAULT 25,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1营业中 0休息中',
  `cover_url` VARCHAR(512) DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='校园食堂表';

-- 3. 菜品表
DROP TABLE IF EXISTS `dish`;
CREATE TABLE `dish` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `canteen_id` BIGINT NOT NULL,
  `stall_name` VARCHAR(100) NOT NULL COMMENT '档口名称',
  `name` VARCHAR(120) NOT NULL COMMENT '菜品名称',
  `category` VARCHAR(64) NOT NULL COMMENT '分类: 主食/面食/轻食/饮品/小吃',
  `price` DECIMAL(10,2) NOT NULL,
  `stock` INT NOT NULL DEFAULT 100,
  `monthly_sales` INT NOT NULL DEFAULT 0,
  `rating` DECIMAL(3,2) NOT NULL DEFAULT 4.80,
  `description` VARCHAR(500) DEFAULT NULL,
  `image_url` VARCHAR(512) DEFAULT NULL,
  `is_available` TINYINT NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_dish_canteen` (`canteen_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食堂菜品表';

-- 4. 配送骑手表
DROP TABLE IF EXISTS `rider`;
CREATE TABLE `rider` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(64) NOT NULL,
  `phone` VARCHAR(32) NOT NULL,
  `zone` VARCHAR(64) NOT NULL COMMENT '负责区域: 东区宿舍/西区宿舍/教学楼',
  `status` VARCHAR(32) NOT NULL DEFAULT 'IDLE' COMMENT 'IDLE空闲 / BUSY配送中 / OFFLINE离线',
  `completed_orders` INT NOT NULL DEFAULT 0,
  `rating` DECIMAL(3,2) NOT NULL DEFAULT 4.90,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='校园外卖配送员表';

-- 5. 外卖订单表
DROP TABLE IF EXISTS `dining_order`;
CREATE TABLE `dining_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(64) NOT NULL UNIQUE,
  `user_id` BIGINT NOT NULL,
  `student_name` VARCHAR(64) NOT NULL,
  `student_phone` VARCHAR(32) NOT NULL,
  `canteen_id` BIGINT NOT NULL,
  `canteen_name` VARCHAR(100) NOT NULL,
  `delivery_type` VARCHAR(32) NOT NULL DEFAULT 'DELIVERY' COMMENT 'DELIVERY外卖配送 / PICKUP到店自取',
  `delivery_address` VARCHAR(255) NOT NULL,
  `rider_id` BIGINT DEFAULT NULL,
  `rider_name` VARCHAR(64) DEFAULT NULL,
  `rider_phone` VARCHAR(32) DEFAULT NULL,
  `total_amount` DECIMAL(10,2) NOT NULL,
  `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 2.00,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待接单 / PREPARING制作中 / DELIVERING配送中 / COMPLETED已完成 / CANCELLED已取消',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_user` (`user_id`),
  KEY `idx_order_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='校园外卖与点餐订单表';

-- 6. 订单明细表
DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `dish_id` BIGINT NOT NULL,
  `dish_name` VARCHAR(120) NOT NULL,
  `unit_price` DECIMAL(10,2) NOT NULL,
  `quantity` INT NOT NULL DEFAULT 1,
  `subtotal` DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_item_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单菜品明细表';

-- 7. 食堂与菜品点评表
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT DEFAULT NULL,
  `canteen_id` BIGINT NOT NULL,
  `canteen_name` VARCHAR(100) NOT NULL,
  `dish_id` BIGINT DEFAULT NULL,
  `dish_name` VARCHAR(120) DEFAULT NULL,
  `user_id` BIGINT NOT NULL,
  `user_nickname` VARCHAR(64) NOT NULL,
  `rating` INT NOT NULL DEFAULT 5 COMMENT '1-5星',
  `taste_score` INT NOT NULL DEFAULT 5,
  `delivery_score` INT NOT NULL DEFAULT 5,
  `content` TEXT NOT NULL,
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT 'OSS图片地址',
  `reply` VARCHAR(500) DEFAULT NULL COMMENT '食堂管理员回复',
  `status` VARCHAR(32) NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED已发布 / HIDDEN已隐藏',
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_review_canteen` (`canteen_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食堂点评表';

-- 8. AI 运营与食安分析报告表 (对应 PPT 百度千帆大模型报告分析)
DROP TABLE IF EXISTS `ai_report`;
CREATE TABLE `ai_report` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(200) NOT NULL,
  `provider` VARCHAR(64) NOT NULL DEFAULT 'baidu-qianfan',
  `summary` TEXT NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI智能运营分析报告表';

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
-- 初始演示数据
-- =====================================================================

INSERT INTO `sys_user` (`username`, `password`, `nickname`, `role`, `phone`, `dorm_address`, `canteen_id`, `rider_id`) VALUES
('admin', 'admin123', '后勤处-王主管', 'ADMIN', '13800000001', '行政楼 204', NULL, NULL),
('student', '123456', '计算机学院-李明', 'STUDENT', '13800001001', '东区学生公寓 5号楼 402室', NULL, NULL),
('student2', '123456', '经管学院-张雨', 'STUDENT', '13800001002', '西区学生公寓 2号楼 315室', NULL, NULL),
('rider', '123456', '陈飞（勤工助学）', 'RIDER', '13910002001', '东区学生公寓片区', NULL, 1),
('merchant', '123456', '第一食堂·味央食府店长', 'MERCHANT', '13700003001', '东区生活广场 1-2层', 1, NULL);

INSERT INTO `canteen` (`name`, `location`, `open_hours`, `description`, `rating`, `delivery_fee`, `avg_delivery_min`, `status`) VALUES
('第一食堂 · 味央食府', '东区生活广场 1-2层', '06:30-21:30', '主打川湘风味、自选快餐、现拉牛肉面与广式烧腊，出餐快分量足。', 4.85, 2.00, 20, 1),
('第二食堂 · 禾风小筑', '西区教学楼北侧', '07:00-22:00', '特色轻食沙拉、铁板烤肉拌饭、日式咖喱与现磨茶饮，环境清新。', 4.90, 2.00, 22, 1),
('第三食堂 · 夜市食集', '南区体育馆旁', '10:30-23:30', '麻辣烫、烤冷面、砂锅米线与宵夜烧烤，支持宿舍楼直达配送。', 4.75, 2.50, 28, 1);

INSERT INTO `dish` (`canteen_id`, `stall_name`, `name`, `category`, `price`, `stock`, `monthly_sales`, `rating`, `description`) VALUES
(1, '1F-川湘小炒', '招牌农家小炒肉盖饭', '主食', 15.00, 120, 682, 4.90, '现炒五花肉配青红椒，附赠每日例汤'),
(1, '1F-广式烧腊', '蜜汁叉烧拼脆皮烧鸭饭', '主食', 18.00, 85, 534, 4.88, '双拼烧味配清炒时蔬与特调葱油汁'),
(1, '2F-西北面馆', '秘制大块牛肉拉面', '面食', 14.00, 150, 790, 4.85, '手工现拉面条，大块卤牛肉配白萝卜'),
(1, '2F-川湘小炒', '麻辣水煮肉片套餐', '主食', 17.50, 60, 412, 4.82, '嫩滑里脊配豆芽生菜，麻辣鲜香'),
(2, '1F-轻食能量站', '炙烤鸡胸肉藜麦沙拉碗', '轻食', 19.00, 75, 468, 4.92, '低脂高蛋白，搭配油醋汁或焙煎芝麻酱'),
(2, '1F-铁板厨房', '黑椒肥牛铁板拌饭', '主食', 18.50, 90, 615, 4.90, '滋滋铁板现煎肥牛，配溏心蛋与玉米粒'),
(2, '2F-校园茶咖', '生椰拿铁 / 满杯鲜橙', '饮品', 9.90, 200, 920, 4.95, '每日新鲜冷萃与鲜果现榨，支持少冰去糖'),
(3, '1F-滇味砂锅', '过桥肥牛砂锅米线', '面食', 16.00, 110, 540, 4.80, '浓白骨汤现煮，配肥牛卷、鹌鹑蛋与豆皮'),
(3, '1F-炭火夜宵', '秘制烤冷面加肠加蛋', '小吃', 10.50, 140, 835, 4.78, '酸甜微辣酱汁，校园夜宵人气王');

INSERT INTO `rider` (`name`, `phone`, `zone`, `status`, `completed_orders`, `rating`) VALUES
('陈飞（勤工助学）', '13910002001', '东区学生公寓', 'IDLE', 328, 4.96),
('林浩（勤工助学）', '13910002002', '西区学生公寓', 'BUSY', 274, 4.92),
('赵晨（校园专送）', '13910002003', '教学楼与图书馆', 'IDLE', 415, 4.95);

INSERT INTO `dining_order` (`order_no`, `user_id`, `student_name`, `student_phone`, `canteen_id`, `canteen_name`, `delivery_type`, `delivery_address`, `rider_id`, `rider_name`, `rider_phone`, `total_amount`, `delivery_fee`, `status`, `remark`) VALUES
('CD202612210001', 2, '计算机学院-李明', '13800001001', 1, '第一食堂 · 味央食府', 'DELIVERY', '东区学生公寓 5号楼 402室', 1, '陈飞（勤工助学）', '13910002001', 35.00, 2.00, 'COMPLETED', '微辣，多加米饭'),
('CD202612210002', 3, '经管学院-张雨', '13800001002', 2, '第二食堂 · 禾风小筑', 'DELIVERY', '西区学生公寓 2号楼 315室', 2, '林浩（勤工助学）', '13910002002', 30.40, 2.00, 'DELIVERING', '沙拉酱分开放，放宿管阿姨门口货架即可'),
('CD202612210003', 2, '计算机学院-李明', '13800001001', 3, '第三食堂 · 夜市食集', 'DELIVERY', '东区学生公寓 5号楼 402室', NULL, NULL, NULL, 29.00, 2.50, 'PREPARING', '不要香菜');

INSERT INTO `order_item` (`order_id`, `dish_id`, `dish_name`, `unit_price`, `quantity`, `subtotal`) VALUES
(1, 1, '招牌农家小炒肉盖饭', 15.00, 1, 15.00),
(1, 2, '蜜汁叉烧拼脆皮烧鸭饭', 18.00, 1, 18.00),
(2, 6, '黑椒肥牛铁板拌饭', 18.50, 1, 18.50),
(2, 7, '生椰拿铁 / 满杯鲜橙', 9.90, 1, 9.90),
(3, 8, '过桥肥牛砂锅米线', 16.00, 1, 16.00),
(3, 9, '秘制烤冷面加肠加蛋', 10.50, 1, 10.50);

INSERT INTO `review` (`order_id`, `canteen_id`, `canteen_name`, `dish_id`, `dish_name`, `user_id`, `user_nickname`, `rating`, `taste_score`, `delivery_score`, `content`, `reply`, `status`) VALUES
(1, 1, '第一食堂 · 味央食府', 1, '招牌农家小炒肉盖饭', 2, '计算机学院-李明', 5, 5, 5, '小炒肉锅气很足，米饭分量也很够！骑手同学18分钟就送到宿舍楼下了，保温袋很赞。', '感谢同学好评，第一食堂会继续保持现炒品质与配送时效！', 'PUBLISHED'),
(NULL, 2, '第二食堂 · 禾风小筑', 5, '炙烤鸡胸肉藜麦沙拉碗', 3, '经管学院-张雨', 5, 5, 5, '减脂期宝藏窗口！鸡胸肉一点都不柴，藜麦和牛油果很新鲜，生椰拿铁也很好喝。', NULL, 'PUBLISHED'),
(NULL, 3, '第三食堂 · 夜市食集', 8, '过桥肥牛砂锅米线', 2, '计算机学院-李明', 4, 5, 4, '米线汤底很浓郁，晚上十点半下晚自习来一碗太爽了，就是高峰期配送稍微慢了5分钟。', '收到反馈，我们已在晚高峰增加第三食堂专送骑手班次！', 'PUBLISHED');

INSERT INTO `ai_report` (`title`, `provider`, `summary`) VALUES
('校园食堂周度运营与食安口碑分析报告', 'baidu-qianfan', '1. 热门品类洞察：第一食堂川湘小炒与第二食堂茶饮/轻食复购率最高，午高峰 11:45-12:25 订单占比 52%。\n2. 配送时效评估：平均送达时长 21.6 分钟，东区公寓履约率 98.4%；建议 21:00-22:30 宵夜时段在第三食堂增派 1 名勤工助学骑手。\n3. 口碑与食安监测：本周整体评分 4.85/5.0，未出现食安负面预警，学生普遍对现炒锅气与低脂轻食反馈积极。');
