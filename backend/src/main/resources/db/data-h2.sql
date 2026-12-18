-- 开发库种子数据：水库主数据 + 少量调查记录（用户由 DataInitializer 用 BCrypt 创建）
INSERT INTO reservoir(code, name, basin, district) VALUES
 ('SZ','深圳水库','深圳河流域','罗湖区'),
 ('XL','西丽水库','深圳湾流域','南山区'),
 ('TG','铁岗水库','珠江口流域','宝安区'),
 ('SY','石岩水库','珠江口流域','宝安区'),
 ('ML','梅林水库','深圳河流域','福田区'),
 ('QLJ','清林径水库','龙岗河流域','龙岗区'),
 ('LT','罗田水库','茅洲河流域','宝安区'),
 ('GM','公明水库','茅洲河流域','光明区'),
 ('ZKT','三洲田水库','盐田河流域','盐田区'),
 ('GK','甘坑水库','龙岗河流域','龙岗区'),
 ('ZQ','正坑水库','深圳湾流域','南山区'),
 ('HX','横坑水库','坪山河流域','坪山区'),
 ('DC','东涌水库',NULL,'大鹏新区'),
 ('DML','打马坜水库',NULL,'大鹏新区'),
 ('SZK','松子坑水库',NULL,'坪山区'),
 ('LWT','罗屋田水库',NULL,'大鹏新区'),
 ('QK','茜坑水库',NULL,'龙华区'),
 ('CA','赤坳水库',NULL,'坪山区'),
 ('TLJ','铜锣径水库',NULL,'龙岗区'),
 ('XC','香车水库',NULL,'大鹏新区'),
 ('EJ','鹅颈水库',NULL,'光明区'),
 ('LK','龙口水库',NULL,'龙岗区');

-- 示例记录：payload_json 依 category 而定
INSERT INTO survey_record(reservoir_id, category, sample_date, year, period, basin, site, seq_no, payload_json, created_by) VALUES
 (1,'phytoplankton','2024-07-12',2024,'丰水期','深圳河流域','库心 S1',1,'{"order":"硅藻门","family":"舟形藻科","genus":"舟形藻属","species":"舟形藻","latin":"Navicula sp.","count":320,"biomass":1.25,"totalCount":2560,"totalBiomass":10.0}',1),
 (1,'phytoplankton','2024-01-18',2024,'枯水期','深圳河流域','库湾 S2',1,'{"order":"绿藻门","family":"栅藻科","genus":"栅藻属","species":"斜生栅藻","latin":"Scenedesmus obliquus","count":180,"biomass":0.86,"totalCount":1440,"totalBiomass":6.88}',1),
 (1,'fish','2024-07-15',2024,'丰水期','深圳河流域','坝前 S3',1,'{"order":"鲤形目","family":"鲤科","genus":"鲫属","species":"鲫鱼","latin":"Carassius auratus","count":56,"biomass":12.5,"totalCount":448,"totalBiomass":100.0}',1),
 (1,'water','2024-07-12',2024,'丰水期','深圳河流域','库心 S1',1,'{"item":"溶解氧","value":7.8,"unit":"mg/L","grade":"Ⅱ类","compliance":"达标"}',1),
 (1,'littoral','2024-07-12',2024,'丰水期','深圳河流域','岸带 A1',1,'{"zoneType":"自然岸带","width":18,"coverage":76,"dominant":"香根草","disturbance":"低"}',1),
 (1,'buffer','2024-07-12',2024,'丰水期','深圳河流域','缓冲带 B1',1,'{"bufferType":"林地缓冲带","area":5.2,"ratio":42,"landUse":"林地","source":"遥感解译"}',1),
 (2,'zooplankton','2023-08-09',2023,'丰水期','深圳湾流域','库心 S1',1,'{"order":"枝角目","family":"溞科","genus":"溞属","species":"大型溞","latin":"Daphnia magna","count":210,"biomass":2.1,"totalCount":1680,"totalBiomass":16.8}',1),
 (2,'fish','2023-08-09',2023,'丰水期','深圳湾流域','库心 S1',1,'{"order":"鲈形目","family":"丽鱼科","genus":"罗非鱼属","species":"尼罗罗非鱼","latin":"Oreochromis niloticus","count":88,"biomass":20.3,"totalCount":704,"totalBiomass":162.4}',1),
 (3,'water','2025-01-20',2025,'枯水期','珠江口流域','入库口 S4',1,'{"item":"总磷","value":0.05,"unit":"mg/L","grade":"Ⅲ类","compliance":"达标"}',1);
