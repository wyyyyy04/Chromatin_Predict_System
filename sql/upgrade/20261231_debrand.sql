-- 去品牌化增量脚本（2026-12-31）
-- 适用于已导入 sql/ry_20260417.sql 的现有 ry-vue 库
START TRANSACTION;

-- 部门树：平台 -> 管理端 / 用户端
UPDATE sys_dept SET dept_name='染色质相互作用预测平台', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=0 WHERE dept_id=100;
UPDATE sys_dept SET dept_name='管理端', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=1 WHERE dept_id=101;
UPDATE sys_dept SET dept_name='用户端', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=2 WHERE dept_id=102;
UPDATE sys_dept SET dept_name='平台管理组', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=1 WHERE dept_id=103;
UPDATE sys_dept SET dept_name='模型管理组', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=2 WHERE dept_id=104;
UPDATE sys_dept SET dept_name='用户与权限组', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=3 WHERE dept_id=105;
UPDATE sys_dept SET dept_name='数据管理组', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=4 WHERE dept_id=106;
UPDATE sys_dept SET dept_name='系统运维组', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=5 WHERE dept_id=107;
UPDATE sys_dept SET dept_name='实验室成员', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=1 WHERE dept_id=108;
UPDATE sys_dept SET dept_name='访客用户', leader='wuyuan', phone='00000000000', email='wuyuan@example.com', order_num=2 WHERE dept_id=109;

-- 公告：替换若依官方初始化公告
DELETE FROM sys_notice WHERE notice_id IN (1, 2, 3);
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark) VALUES (1, '平台上线公告：染色质相互作用预测平台正式上线', '2', '染色质相互作用预测平台已正式上线，面向实验室成员开放使用。平台基于 SDP-ChroNet 模型提供染色质相互作用预测服务，欢迎各位老师和同学使用。', '0', 'admin', NOW(), '', NULL, '管理员');
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark) VALUES (2, '维护通知：平台例行维护安排', '1', '平台每周日凌晨 00:00-02:00 进行例行维护，期间可能短暂无法访问，请提前保存预测任务。', '0', 'admin', NOW(), '', NULL, '管理员');
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark) VALUES (3, '平台使用指南', '1', '<p><strong>平台简介：</strong>染色质相互作用预测平台面向实验室科研需求，提供基于 SDP-ChroNet 模型的染色质相互作用预测服务。</p><p><strong>使用说明：</strong>登录后可在预测模块提交任务并查看结果；如遇问题请联系平台管理员。</p>', '0', 'admin', NOW(), '', NULL, '管理员');

-- 移除“若依官网”外链菜单（menu_id=4）及其角色授权
DELETE FROM sys_role_menu WHERE menu_id = 4;
DELETE FROM sys_menu WHERE menu_id = 4;

-- 用户昵称
UPDATE sys_user SET nick_name='管理员' WHERE user_id=1;
UPDATE sys_user SET nick_name='演示用户' WHERE user_id=2;

COMMIT;
