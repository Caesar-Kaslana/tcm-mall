-- 仅用于空库初始化。上线前请更换演示密码并移除不需要的演示数据。
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS tcm_mall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE tcm_mall;

CREATE TABLE `user` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    phone VARCHAR(20),
    email VARCHAR(100),
    avatar VARCHAR(255),
    status TINYINT NOT NULL DEFAULT 1,
    token_version BIGINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `role` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT uk_user_role UNIQUE (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES `role`(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    url VARCHAR(100),
    type TINYINT NOT NULL DEFAULT 1,
    parent_id BIGINT NOT NULL DEFAULT 0,
    sort INT NOT NULL DEFAULT 0,
    icon VARCHAR(50),
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE role_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    CONSTRAINT uk_role_permission UNIQUE (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES `role`(id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES permission(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    sort INT NOT NULL DEFAULT 0,
    icon VARCHAR(100),
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_category_parent ON category(parent_id, sort);

CREATE TABLE goods (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category_id BIGINT NOT NULL,
    category_name VARCHAR(50),
    cover VARCHAR(255),
    price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    stock INT NOT NULL DEFAULT 0,
    sales INT NOT NULL DEFAULT 0,
    description TEXT,
    effect TEXT,
    `usage` TEXT,
    contraindication TEXT,
    origin VARCHAR(60),
    nature VARCHAR(100),
    spec VARCHAR(60),
    tags VARCHAR(200),
    rating DECIMAL(3,2) NOT NULL DEFAULT 5.00,
    review_count INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CHECK (stock >= 0 AND sales >= 0 AND price >= 0),
    FOREIGN KEY (category_id) REFERENCES category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_goods_category ON goods(category_id, status);
CREATE INDEX idx_goods_stock ON goods(status, stock);
CREATE INDEX idx_goods_sales ON goods(status, sales);

CREATE TABLE cart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    goods_id BIGINT NOT NULL,
    goods_name VARCHAR(100),
    goods_cover VARCHAR(255),
    goods_price DECIMAL(10,2) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_cart_user_goods UNIQUE (user_id, goods_id),
    CHECK (quantity > 0),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (goods_id) REFERENCES goods(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- status 0待付款 1待发货 2待收货 3已完成 4已取消 5退款中 6已退款
-- refund_status 0无 1申请中 2已同意 3已拒绝
CREATE TABLE `order` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    receiver_name VARCHAR(50) NOT NULL,
    receiver_phone VARCHAR(20) NOT NULL,
    receiver_address VARCHAR(410) NOT NULL,
    goods_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    shipping_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    remark VARCHAR(255),
    status TINYINT NOT NULL DEFAULT 0,
    pay_method VARCHAR(30),
    tracking_no VARCHAR(64),
    refund_reason VARCHAR(255),
    refund_status TINYINT NOT NULL DEFAULT 0,
    refund_remark VARCHAR(255),
    refund_time DATETIME,
    pay_time DATETIME,
    ship_time DATETIME,
    receive_time DATETIME,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CHECK (status BETWEEN 0 AND 6 AND refund_status BETWEEN 0 AND 3),
    FOREIGN KEY (user_id) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_order_user ON `order`(user_id, create_time);
CREATE INDEX idx_order_time ON `order`(create_time);
CREATE INDEX idx_order_status_pay ON `order`(status, pay_time);

CREATE TABLE order_detail (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    goods_id BIGINT NOT NULL,
    goods_name VARCHAR(100) NOT NULL,
    goods_cover VARCHAR(255),
    goods_price DECIMAL(10,2) NOT NULL,
    quantity INT NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    CONSTRAINT uk_order_item UNIQUE (order_id, goods_id),
    CHECK (quantity > 0),
    FOREIGN KEY (order_id) REFERENCES `order`(id),
    FOREIGN KEY (goods_id) REFERENCES goods(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE purchase (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_no VARCHAR(50) NOT NULL UNIQUE,
    goods_id BIGINT NOT NULL,
    goods_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    total_price DECIMAL(12,2) NOT NULL,
    supplier VARCHAR(100),
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (quantity > 0 AND unit_price >= 0),
    FOREIGN KEY (goods_id) REFERENCES goods(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE address (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    receiver_name VARCHAR(50) NOT NULL,
    receiver_phone VARCHAR(20) NOT NULL,
    province VARCHAR(50),
    city VARCHAR(50),
    district VARCHAR(50),
    detail_address VARCHAR(255) NOT NULL,
    is_default TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE banner (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(100),
    image VARCHAR(255) NOT NULL,
    link_url VARCHAR(255),
    sort INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE notice (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    sort INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE review (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    username VARCHAR(50) NOT NULL,
    nickname VARCHAR(50),
    goods_id BIGINT NOT NULL,
    goods_name VARCHAR(100) NOT NULL,
    rating TINYINT NOT NULL,
    content TEXT NOT NULL,
    reply TEXT,
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT uk_review_item UNIQUE (order_id, goods_id),
    FOREIGN KEY (order_id, goods_id) REFERENCES order_detail(order_id, goods_id),
    FOREIGN KEY (user_id) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_review_goods ON review(goods_id, status, create_time);
CREATE INDEX idx_review_user ON review(user_id, create_time);

CREATE TABLE favorite (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    goods_id BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_goods UNIQUE (user_id, goods_id),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE,
    FOREIGN KEY (goods_id) REFERENCES goods(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO `role` (id, name, code, description) VALUES
(1, '系统管理员', 'admin', '管理商城与后台授权'),
(2, '商品管理员', 'goods_admin', '管理目录、商品、入库、轮播图和评价'),
(3, '订单管理员', 'order_admin', '管理订单、入库和公告'),
(4, '普通用户', 'user', '前台商城用户');

INSERT INTO permission (id, name, code, url, parent_id, sort, icon) VALUES
(1, '后台管理', 'admin', '/admin', 0, 1, 'Setting'),
(2, '仪表盘', 'dashboard:view', '/admin', 1, 1, 'Odometer'),
(3, '用户管理', 'user:manage', '/admin/user', 1, 2, 'User'),
(4, '角色管理', 'role:manage', '/admin/role', 1, 3, 'UserFilled'),
(5, '权限管理', 'permission:manage', '/admin/permission', 1, 4, 'Lock'),
(6, '商品分类', 'category:manage', '/admin/category', 1, 5, 'Grid'),
(7, '商品管理', 'goods:manage', '/admin/goods', 1, 6, 'Goods'),
(8, '订单管理', 'order:manage', '/admin/order', 1, 7, 'List'),
(9, '进销存管理', 'purchase:manage', '/admin/purchase', 1, 8, 'Box'),
(10, '轮播图管理', 'banner:manage', '/admin/banner', 1, 9, 'Picture'),
(11, '公告管理', 'notice:manage', '/admin/notice', 1, 10, 'Bell'),
(12, '评价管理', 'review:manage', '/admin/review', 1, 11, 'ChatLineRound');

INSERT INTO role_permission (role_id, permission_id) SELECT 1, id FROM permission;
INSERT INTO role_permission (role_id, permission_id) VALUES
(2, 1), (2, 2), (2, 6), (2, 7), (2, 9), (2, 10), (2, 12),
(3, 1), (3, 2), (3, 8), (3, 9), (3, 11);

-- 演示账号使用独立盐值的 BCrypt 哈希，初始密码均为 123456。
INSERT INTO `user` (id, username, password, nickname, phone, email) VALUES
(1, 'admin', '$2a$10$kqr80r.vZ4iPe1JzEp4EwO2Y18n5buWFMFApVB9i5PIsznq88haA2', '系统管理员', '13800138000', 'admin@tcmmall.com'),
(2, 'goodsadmin', '$2a$10$mqIN8sQHSCdCt86ap5HdOOIakPgGGvUUsLt9dhwg.zBOlhYcoDo5G', '商品管理员', '13800138001', 'goods@tcmmall.com'),
(3, 'orderadmin', '$2a$10$aMhc9lZz9c8/DcHCAfTZZugsp86TGb.yMl9M9I8Te4zrQQdWPCmWi', '订单管理员', '13800138002', 'order@tcmmall.com'),
(4, 'user', '$2a$10$NTCT.hh.1NnZrdg.8ULtPehGxkpYXubX3/Baa9mkytW5vB3kR86yW', '普通用户', '13800138003', 'user@tcmmall.com');

INSERT INTO user_role (user_id, role_id) VALUES (1, 1), (2, 2), (3, 3), (4, 4);

INSERT INTO address (user_id, receiver_name, receiver_phone, province, city, district, detail_address, is_default) VALUES
(4, '张三', '13800138003', '北京市', '北京市', '朝阳区', '建国路88号SOHO现代城1号楼', 1);

INSERT INTO category (id, name, parent_id, sort) VALUES
(1, '中药材', 0, 1), (2, '养生器材', 0, 2), (3, '药食同源', 0, 3),
(4, '人参', 1, 1), (5, '黄芪', 1, 2), (6, '当归', 1, 3), (7, '枸杞', 1, 4),
(8, '艾灸仪器', 2, 1), (9, '按摩器材', 2, 2), (10, '养生茶', 3, 1),
(11, '滋补汤料', 3, 2), (12, '三七', 1, 5);

INSERT INTO goods (id, name, category_id, category_name, cover, price, stock, sales, origin, nature, spec, tags, description, effect, `usage`, contraindication) VALUES
(1, '长白山野山参', 4, '人参', '/images/goods/ginseng.png', 299.00, 100, 15,
 '吉林长白山', '甘、微苦，微温；归脾、肺、心、肾经', '15g/礼盒装', '补气,安神,滋补,送礼',
 '完整参体，独立礼盒包装。', '传统用于补气、生津、安神。', '可在医师指导下炖服，具体用量遵医嘱。', '实热、湿热者慎用，正在服药者请先咨询医师。'),
(2, '特级黄芪片', 5, '黄芪', '/images/goods/astragalus.png', 68.00, 200, 42,
 '内蒙古固阳', '甘，微温；归脾、肺经', '250g/袋', '补气,气虚,固表',
 '切片均匀，色泽金黄，有淡淡豆香。', '传统用于补气升阳、固表止汗。', '煎汤或炖煮，用量由医师辨证确定。', '表实邪盛、湿阻或阴虚阳亢者慎用。'),
(3, '甘肃当归头片', 6, '当归', '/images/goods/angelica.png', 88.00, 150, 28,
 '甘肃岷县', '甘、辛，温；归肝、心、脾经', '100g/罐', '补血,活血,调经',
 '当归头切片，香气浓郁，罐装易保存。', '传统用于补血活血、调经。', '可遵医嘱煎煮或入汤，勿自行加量。', '大便溏泄者慎用，孕期或出血者请先就医。'),
(4, '宁夏特级枸杞', 7, '枸杞', '/images/goods/goji.png', 45.00, 300, 65,
 '宁夏中宁', '甘，平；归肝、肾经', '250g/袋', '明目,护眼,滋补',
 '果肉饱满，口味甘甜，适合泡水或煲汤。', '传统用于滋补肝肾、益精明目。', '按包装说明取适量泡水、煮粥或煲汤。', '脾虚泄泻者慎用，服药期间先咨询药师。'),
(5, '智能艾灸仪', 8, '艾灸仪器', '/images/goods/moxibustion.png', 399.00, 8, 12,
 '湖北蕲春', '器材，性味归经不适用', '主机及配件/套', '艾灸,温热,肩颈',
 '控温设计，多档调节，配有定时功能。', '提供局部温热体验，辅助日常放松。', '请按说明书低档试用，遵守时限并保持通风。', '皮肤破损、温度感觉异常者勿用，注意防烫。'),
(6, '颈椎按摩器', 9, '按摩器材', '/images/goods/massager.png', 199.00, 80, 23,
 '浙江宁波', '器材，性味归经不适用', '便携式/台', '肩颈,按摩,低头族,颈椎按摩仪',
 '多功能颈椎按摩器，仿真人手按摩，带热敷功能。', '用于日常肩颈肌肉放松。', '依说明书从低力度试用，不适即停。', '颈部外伤、感染、急性疼痛或麻木者先就医。'),
(7, '菊花枸杞养生茶', 10, '养生茶', '/images/goods/chrysanthemum-tea.png', 35.00, 250, 55,
 '浙江桐乡', '菊花甘、苦，微寒；归肺、肝经', '5g×20包/盒', '明目,护眼,菊花,花茶',
 '杭白菊搭配中宁枸杞，独立茶包。', '菊花传统用于清肝明目，茶汤清香。', '每次取1包，按包装说明冲泡。', '菊科过敏者勿饮，脾胃虚寒者不宜多饮。'),
(8, '四物汤料包', 11, '滋补汤料', '/images/goods/siwu-soup.png', 58.00, 120, 18,
 '四川成都', '复方汤料，性味随配伍而异', '4包/盒', '补血,和血,调经',
 '当归、川芎、白芍、熟地分装汤料。', '传统配伍思路为补血和血。', '由医师确认适用后按包装说明煎煮。', '孕期、发热或异常出血时请勿自行使用。'),
(9, '新会十年陈皮丝', 3, '药食同源', '/images/goods/chenpi.png', 128.00, 95, 36,
 '广东新会', '苦、辛，温；归脾、肺经', '50g/礼盒装', '理气,健脾,燥湿,化痰,送礼',
 '新会陈皮切丝，柑香醇厚，可入茶或汤。', '传统用于理气健脾、燥湿化痰。', '按包装说明取少量冲泡或煲汤。', '阴虚燥热、津液不足者慎用。'),
(10, '云南文山三七超细粉', 12, '三七', '/images/goods/sanqi.png', 168.00, 68, 30,
 '云南文山', '甘、微苦，温；归肝、胃经', '100g/罐', '三七粉,活血化瘀,送礼',
 '文山三七研磨，粉质细腻，密封罐装。', '传统用于散瘀止血、消肿定痛。', '仅在专业医师指导下按处方使用。', '孕期、服用抗凝药或有出血风险者不要自行服用。'),
(11, '蕲春三年陈艾柱礼盒', 8, '艾灸仪器', '/images/goods/moxa-sticks.png', 99.00, 6, 31,
 '湖北蕲春', '艾叶辛、苦，温；归肝、脾、肾经', '54柱/盒', '艾灸,温经,散寒',
 '蕲艾绒制成，独立分格，便于存放。', '用于艾灸时提供局部温热。', '仅供外用，由专业人员指导操作，使用后彻底熄灭。', '孕期、皮肤破损或对烟雾敏感者慎用，防火防烫。'),
(12, '红豆薏米芡实祛湿茶', 10, '养生茶', '/images/goods/dampness-tea.png', 39.00, 180, 47,
 '福建浦城', '薏苡仁甘、淡，凉；归脾、胃、肺经', '8g×20包/盒', '薏米,健脾,祛湿,谷物茶',
 '红豆、薏米和芡实搭配，烘焙谷物香。', '以健脾祛湿为传统搭配思路的谷物茶。', '每次取1包，按包装说明冲泡。', '孕期或对配料过敏者不宜自行饮用，水肿应就医排查。');

INSERT INTO banner (title, image, link_url, sort) VALUES
('道地本草精选', '/images/banners/banner-herbs.png', '/goods?categoryId=1', 1),
('四季茶饮', '/images/banners/banner-tea.png', '/goods?categoryId=10', 2),
('蕲艾温养', '/images/banners/banner-moxa.png', '/goods?categoryId=8', 3);

INSERT INTO notice (title, content, sort) VALUES
('满199元包邮', '单笔商品金额满199元免运费，未满收取12元运费。', 1),
('订单与售后', '待付款订单可取消，已支付订单可在我的订单申请退款。', 2),
('选购提示', '商品介绍仅供参考，涉及用药请咨询专业医师。', 3);

-- 下单时间以初始化当天为基准，订单号是固定的演示标识。
INSERT INTO `order` (id, order_no, user_id, receiver_name, receiver_phone, receiver_address,
 goods_amount, shipping_fee, total_amount, remark, status, pay_method, tracking_no,
 refund_reason, refund_status, refund_remark, refund_time, pay_time, ship_time, receive_time, create_time, update_time) VALUES
(1, 'TCM20260101101500100001', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 552.00, 0.00, 552.00, '礼盒请加防护', 3, 'WECHAT', 'SF815636592001',
 NULL, 0, NULL, NULL,
 CURRENT_TIMESTAMP - INTERVAL '6' DAY, CURRENT_TIMESTAMP - INTERVAL '5' DAY, CURRENT_TIMESTAMP - INTERVAL '3' DAY, CURRENT_TIMESTAMP - INTERVAL '6' DAY, CURRENT_TIMESTAMP - INTERVAL '3' DAY),
(2, 'TCM20260102101500100002', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 423.00, 0.00, 423.00, '工作日送达', 3, 'ALIPAY', 'SF815636592002',
 NULL, 0, NULL, NULL,
 CURRENT_TIMESTAMP - INTERVAL '5' DAY, CURRENT_TIMESTAMP - INTERVAL '4' DAY, CURRENT_TIMESTAMP - INTERVAL '2' DAY, CURRENT_TIMESTAMP - INTERVAL '5' DAY, CURRENT_TIMESTAMP - INTERVAL '2' DAY),
(3, 'TCM20260103101500100003', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 168.00, 12.00, 180.00, '', 6, 'BALANCE', NULL,
 '重复下单，申请退回', 2, '核实未发货，已退款', CURRENT_TIMESTAMP - INTERVAL '3' DAY,
 CURRENT_TIMESTAMP - INTERVAL '4' DAY, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '4' DAY, CURRENT_TIMESTAMP - INTERVAL '3' DAY),
(4, 'TCM20260104101500100004', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 498.00, 0.00, 498.00, '送货前请电话联系', 2, 'WECHAT', 'SF815636592004',
 NULL, 0, NULL, NULL,
 CURRENT_TIMESTAMP - INTERVAL '3' DAY, CURRENT_TIMESTAMP - INTERVAL '2' DAY, NULL, CURRENT_TIMESTAMP - INTERVAL '3' DAY, CURRENT_TIMESTAMP - INTERVAL '2' DAY),
(5, 'TCM20260105101500100005', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 155.00, 12.00, 167.00, '', 5, 'ALIPAY', NULL,
 '重复下单，申请退回', 1, NULL, CURRENT_TIMESTAMP - INTERVAL '1' DAY,
 CURRENT_TIMESTAMP - INTERVAL '2' DAY, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '2' DAY, CURRENT_TIMESTAMP - INTERVAL '1' DAY),
(6, 'TCM20260106101500100006', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 70.00, 12.00, 82.00, '', 4, NULL, NULL,
 NULL, 0, NULL, NULL,
 NULL, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '1' DAY, CURRENT_TIMESTAMP - INTERVAL '1' DAY),
(7, 'TCM20260107101500100007', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 296.00, 0.00, 296.00, '保留原包装', 1, 'WECHAT', NULL,
 NULL, 0, NULL, NULL,
 CURRENT_TIMESTAMP, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(8, 'TCM20260108101500100008', 4, '张三', '13800138003', '北京市朝阳区建国路88号SOHO现代城1号楼',
 123.00, 12.00, 135.00, '', 0, NULL, NULL,
 NULL, 0, NULL, NULL,
 NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 1, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 1;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 1, id, name, cover, price, 2, price * 2 FROM goods WHERE id = 4;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 1, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 7;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 1, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 9;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 2, id, name, cover, price, 2, price * 2 FROM goods WHERE id = 2;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 2, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 3;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 2, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 6;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 3, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 10;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 4, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 5;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 4, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 11;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 5, id, name, cover, price, 2, price * 2 FROM goods WHERE id = 8;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 5, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 12;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 6, id, name, cover, price, 2, price * 2 FROM goods WHERE id = 7;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 7, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 9;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 7, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 10;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 8, id, name, cover, price, 1, price * 1 FROM goods WHERE id = 4;
INSERT INTO order_detail (order_id, goods_id, goods_name, goods_cover, goods_price, quantity, subtotal)
SELECT 8, id, name, cover, price, 2, price * 2 FROM goods WHERE id = 12;

INSERT INTO purchase (purchase_no, goods_id, goods_name, quantity, unit_price, total_price, supplier, remark, create_time) VALUES
('CG202601010001', 2, '特级黄芪片', 100, 38.00, 3800.00, '固阳本草合作社', '切片验收入库', CURRENT_TIMESTAMP - INTERVAL '6' DAY),
('CG202601010002', 4, '宁夏特级枸杞', 150, 25.00, 3750.00, '中宁杞园', '新批次补货', CURRENT_TIMESTAMP - INTERVAL '4' DAY),
('CG202601010003', 6, '颈椎按摩器', 40, 110.00, 4400.00, '宁波康养器材厂', '外箱完好', CURRENT_TIMESTAMP - INTERVAL '2' DAY),
('CG202601010004', 12, '红豆薏米芡实祛湿茶', 80, 20.00, 1600.00, '浦城谷物茶坊', '茶饮补货', CURRENT_TIMESTAMP - INTERVAL '1' DAY);

INSERT INTO review (order_id, user_id, username, nickname, goods_id, goods_name, rating, content, reply, create_time) VALUES
(1, 4, 'user', '普通用户', 1, '长白山野山参', 5, '礼盒里有固定托，打开后参须还是完整的，送长辈很合适。', '谢谢反馈，开封后请按盒内说明保存。', CURRENT_TIMESTAMP - INTERVAL '2' DAY),
(1, 4, 'user', '普通用户', 4, '宁夏特级枸杞', 5, '泡水后果肉饱满，放在早上的燕麦粥里甜度正好。', NULL, CURRENT_TIMESTAMP - INTERVAL '2' DAY),
(1, 4, 'user', '普通用户', 7, '菊花枸杞养生茶', 4, '办公室冲泡很方便，能看见整朵菊花，希望出一款小盒装。', '小盒装建议已经记录，感谢您的分享。', CURRENT_TIMESTAMP - INTERVAL '2' DAY),
(1, 4, 'user', '普通用户', 9, '新会十年陈皮丝', 5, '开罐是清新的柑橘香，切丝均匀，煲汤取用很方便。', NULL, CURRENT_TIMESTAMP - INTERVAL '1' DAY),
(2, 4, 'user', '普通用户', 2, '特级黄芪片', 5, '切片干燥整齐，密封口结实，袋底几乎没有碎末。', NULL, CURRENT_TIMESTAMP - INTERVAL '1' DAY),
(2, 4, 'user', '普通用户', 3, '甘肃当归头片', 5, '罐体有封膜，产地和批次写得清楚，闻起来香气很足。', NULL, CURRENT_TIMESTAMP - INTERVAL '1' DAY),
(2, 4, 'user', '普通用户', 6, '颈椎按摩器', 4, '低档力度适合我，按键清楚，收纳袋如果再大一点就好了。', '谢谢建议，我们会把收纳体验反馈给供应商。', CURRENT_TIMESTAMP);

UPDATE goods SET
    rating = COALESCE((SELECT ROUND(AVG(r.rating), 2) FROM review r WHERE r.goods_id = goods.id AND r.status = 1), 5.00),
    review_count = (SELECT COUNT(*) FROM review r WHERE r.goods_id = goods.id AND r.status = 1);
