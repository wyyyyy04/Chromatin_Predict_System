-- 预测任务模块增量脚本（2026-12-31）
-- 适用于已导入 sql/ry_20260417.sql 的现有 ry-vue 库
START TRANSACTION;

-- 1. 预测模型表
CREATE TABLE IF NOT EXISTS cp_model (
  model_id      bigint       NOT NULL AUTO_INCREMENT COMMENT '模型ID',
  model_name    varchar(100) NOT NULL                COMMENT '模型名称',
  model_path    varchar(500) DEFAULT ''              COMMENT '模型路径',
  status        char(1)      DEFAULT '0'             COMMENT '状态（0正常 1停用）',
  order_num     int          DEFAULT 0               COMMENT '显示顺序',
  create_by     varchar(64)  DEFAULT ''              COMMENT '创建者',
  create_time   datetime     DEFAULT NULL            COMMENT '创建时间',
  update_by     varchar(64)  DEFAULT ''              COMMENT '更新者',
  update_time   datetime     DEFAULT NULL            COMMENT '更新时间',
  remark        varchar(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (model_id),
  UNIQUE KEY uk_cp_model_name (model_name)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COMMENT='预测模型表';

INSERT INTO cp_model (model_id, model_name, model_path, status, order_num, create_by, create_time, remark)
VALUES
  (1, 'SDP-ChroNet', '/models/sdp-chronet', '0', 1, 'admin', NOW(), '默认模型'),
  (2, 'SDP-BERT',    '/models/sdp-bert',    '0', 2, 'admin', NOW(), ''),
  (3, 'SDP-MATT',    '/models/sdp-matt',    '0', 3, 'admin', NOW(), '')
ON DUPLICATE KEY UPDATE model_path = VALUES(model_path), status = VALUES(status), order_num = VALUES(order_num);

-- 2. 预测任务表
CREATE TABLE IF NOT EXISTS cp_predict_task (
  task_id       varchar(32)  NOT NULL                COMMENT '任务ID（16位UUID，形如 abcd-ccdc-ju8a-bbde）',
  task_name     varchar(120) NOT NULL                COMMENT '任务名称',
  cell_line     varchar(32)  NOT NULL                COMMENT '细胞系',
  model_id      bigint       DEFAULT NULL            COMMENT '模型ID',
  model_name    varchar(100) DEFAULT ''              COMMENT '模型名称',
  file_name     varchar(255) DEFAULT ''              COMMENT '上传文件名',
  file_url      varchar(500) DEFAULT ''              COMMENT '上传文件地址',
  status        char(1)      NOT NULL DEFAULT '0'    COMMENT '状态（0待执行 1进行中 2已完成 3已取消）',
  acc           decimal(8,4) DEFAULT NULL            COMMENT '准确率 ACC',
  mcc           decimal(8,4) DEFAULT NULL            COMMENT '马修斯相关系数 MCC',
  f1            decimal(8,4) DEFAULT NULL            COMMENT 'F1 分数',
  auprc         decimal(8,4) DEFAULT NULL            COMMENT 'AUPRC',
  create_by     varchar(64)  DEFAULT ''              COMMENT '创建者',
  create_time   datetime     DEFAULT NULL            COMMENT '创建时间',
  update_by     varchar(64)  DEFAULT ''              COMMENT '更新者',
  update_time   datetime     DEFAULT NULL            COMMENT '更新时间',
  remark        varchar(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (task_id),
  KEY idx_cp_task_status (status),
  KEY idx_cp_task_create_by (create_by),
  KEY idx_cp_task_cell_line (cell_line),
  KEY idx_cp_task_model_name (model_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预测任务表';

-- 3. 菜单调整：系统管理改名系统工作台，日志管理拆出为一级日志中心
UPDATE sys_menu SET menu_name = '系统工作台' WHERE menu_id = 1;
UPDATE sys_menu SET menu_name = '日志中心', parent_id = '0', order_num = 4 WHERE menu_id = 108;

-- 清理旧版草稿中已废弃的独立预测工作台菜单（menu_id=2002）
DELETE FROM sys_role_menu WHERE menu_id = 2002;
DELETE FROM sys_menu WHERE menu_id = 2002;

-- 4. 新增一级菜单：预测任务、服务器节点、系统公告
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES
  (2000, '预测任务',   '0', '5', 'predict',      NULL, '', '', 1, 0, 'M', '0', '0', '', 'list',    'admin', NOW(), '', NULL, '预测任务目录'),
  (2003, '服务器节点', '0', '6', 'node',         NULL, '', '', 1, 0, 'M', '0', '0', '', 'server',  'admin', NOW(), '', NULL, '服务器节点目录'),
  (2005, '系统公告',   '0', '7', 'announcement', NULL, '', '', 1, 0, 'M', '0', '0', '', 'message', 'admin', NOW(), '', NULL, '系统公告目录')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), order_num = VALUES(order_num), path = VALUES(path), icon = VALUES(icon);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES
  (2001, '预测工作台', '2000', '1', 'task',  'predict/task/index',   '', '', 1, 0, 'C', '0', '0', 'chromatin:task:list',  'list',    'admin', NOW(), '', NULL, '预测工作台菜单（任务列表）'),
  (2004, '服务器节点', '2003', '1', 'index', 'predict/node/index',   '', '', 1, 0, 'C', '0', '0', 'chromatin:node:list',  'server',  'admin', NOW(), '', NULL, '服务器节点菜单'),
  (2006, '系统公告',   '2005', '1', 'index', 'system/notice/index',  '', '', 1, 0, 'C', '0', '0', 'system:notice:list',   'message', 'admin', NOW(), '', NULL, '系统公告菜单（复用通知公告）')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), order_num = VALUES(order_num), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), icon = VALUES(icon);

-- 5. 预测任务按钮权限
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES
  (2007, '任务查询', '2001', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'chromatin:task:query',   '#', 'admin', NOW(), '', NULL, ''),
  (2008, '任务新增', '2001', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'chromatin:task:add',     '#', 'admin', NOW(), '', NULL, ''),
  (2009, '任务修改', '2001', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'chromatin:task:edit',    '#', 'admin', NOW(), '', NULL, ''),
  (2010, '任务删除', '2001', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'chromatin:task:remove',  '#', 'admin', NOW(), '', NULL, ''),
  (2011, '任务执行', '2001', '5', '', '', '', '', 1, 0, 'F', '0', '0', 'chromatin:task:execute', '#', 'admin', NOW(), '', NULL, ''),
  (2012, '任务终止', '2001', '6', '', '', '', '', 1, 0, 'F', '0', '0', 'chromatin:task:cancel',  '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), order_num = VALUES(order_num), perms = VALUES(perms);

-- 6. 普通角色（role_id=2）仅保留预测任务、服务器节点、系统公告三个一级菜单及其子菜单/按钮权限
DELETE FROM sys_role_menu WHERE role_id = 2;
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
  (2, 2000), (2, 2001), (2, 2003), (2, 2004), (2, 2005), (2, 2006),
  (2, 2007), (2, 2008), (2, 2009), (2, 2010), (2, 2011), (2, 2012);

-- 7. 管理员角色（role_id=1）补充新菜单授权（admin 拥有全部权限，此处保证菜单树可见）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
  (1, 2000), (1, 2001), (1, 2003), (1, 2004), (1, 2005), (1, 2006),
  (1, 2007), (1, 2008), (1, 2009), (1, 2010), (1, 2011), (1, 2012);

COMMIT;
