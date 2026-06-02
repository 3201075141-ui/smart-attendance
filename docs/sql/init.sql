create table attendance_records
(
    id             int auto_increment comment '记录ID'
        primary key,
    user_id        int                                 not null comment '用户ID',
    record_date    date                                not null comment '打卡日期',
    clock_in_time  time                                null comment '上班打卡时间',
    clock_out_time time                                null comment '下班打卡时间',
    department     varchar(100)                        not null comment '部门',
    status         varchar(20)                         not null comment '考勤状态',
    create_time    timestamp default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time    timestamp default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间'
)
    comment '考勤记录表' engine = InnoDB;

create table attendance_rules
(
    id                int auto_increment comment '规则ID'
        primary key,
    rule_name         varchar(100) default '默认规则'        not null comment '规则名称',
    work_start_time   time                                   not null comment '上班时间',
    work_end_time     time                                   not null comment '下班时间',
    tolerance_minutes int          default 5                 not null comment '迟到宽容分钟数',
    status            int          default 0                 not null comment '状态',
    created_by        int                                    not null comment '创建人ID',
    create_time       timestamp    default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time       timestamp    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间'
)
    comment '考勤规则表' engine = InnoDB;

create table calendar_data
(
    id          int auto_increment
        primary key,
    date        date          not null comment '日期',
    is_workday  int           not null comment '是否是工作日',
    is_manual   int default 0 not null comment '是否手动调整',
    remark      varchar(20)   not null comment '原因',
    manual_by   int           null comment '调整人',
    update_time datetime      null,
    constraint calendar_pk_2
        unique (date)
)
    comment '日历' engine = InnoDB;

create table leave_applications
(
    id               int auto_increment comment '申请ID'
        primary key,
    user_id          int                                   not null comment '申请人ID',
    department       varchar(10)                           null,
    leave_type       varchar(10) default '事假'            not null comment '请假类型',
    start_time       datetime                              not null comment '请假开始时间',
    end_time         datetime                              not null comment '请假结束时间',
    reason           text                                  not null comment '请假事由',
    approver_id      int                                   null comment '审批人ID',
    status           varchar(10)                           not null comment '申请状态',
    approval_comment text                                  null comment '审批意见',
    approved_time    datetime                              null comment '审批时间',
    create_time      timestamp   default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time      timestamp   default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间'
)
    comment '请假申请表' engine = InnoDB;

create table users
(
    id               int auto_increment comment '用户ID'
        primary key,
    username         varchar(50)                                                                                                                 not null comment '用户名（登录账号）',
    password         varchar(255)                                         default '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK' not null comment '密码（加密存储）',
    real_name        varchar(50)                                                                                                                 not null comment '真实姓名',
    email            varchar(100)                                                                                                                not null comment '邮箱',
    phone            varchar(20)                                                                                                                 not null comment '手机号',
    department       varchar(100)                                                                                                                not null comment '所属部门',
    position         varchar(100)                                                                                                                not null comment '职位',
    role             enum ('employee', 'leader', 'hr', 'admin')           default 'employee'                                                     not null comment '用户角色',
    direct_leader_id int                                                                                                                         null comment '直属领导ID（指向本表id）',
    status           enum ('active', 'inactive', 'leave', 'work_resumed') default 'active'                                                       not null comment '账号状态',
    create_time      timestamp                                            default CURRENT_TIMESTAMP                                              not null comment '创建时间',
    update_time      timestamp                                            default CURRENT_TIMESTAMP                                              not null on update CURRENT_TIMESTAMP comment '更新时间',
    constraint username
        unique (username),
    constraint users_pk
        unique (username),
    constraint users_pk_2
        unique (email),
    constraint users_pk_3
        unique (phone),
    constraint users_pk_4
        unique (username)
)
    comment '用户表' engine = InnoDB;

INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (1, 'admin', '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK', '张三', 'admin@company.com', '13800000001', 'IT部', '系统管理员', 'admin', null, 'active', '2025-11-13 11:38:56', '2026-01-25 19:27:29');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (2, 'hr001', '$2a$10$ggTUgPzMdypZ04EvXkt8cuTxDHt59KqHBmFy4RKwMBVeTIGt4slvi', '李人事', 'hr001@company.com', '13800000002', '人事部', '人事经理', 'hr', null, 'active', '2025-11-13 11:38:56', '2026-01-28 17:36:51');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (3, 'tech_leader', '$2a$10$AstjwxHAdOVkkxreWBelNeQWGivPK.GRQ6d1n66LkJQLPeZclnRiy', '王技术总监', 'wang@company.com', '13800000003', '技术部', '技术总监', 'leader', 2, 'active', '2025-11-13 11:38:56', '2026-01-31 23:25:32');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (4, 'dev001', '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK', '赵开发', 'zhao@company.com', '13800000004', '技术部', '高级开发工程师', 'employee', 3, 'active', '2025-11-13 11:38:56', '2026-01-24 22:04:00');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (5, 'dev002', '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK', '钱前端', 'qian@company.com', '13800000005', '技术部', '前端开发工程师', 'employee', 3, 'active', '2025-11-13 11:38:56', '2026-01-21 15:03:58');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (6, 'dev003', '$2a$10$6Gdq09q1XfxpranQck1O1uuP2LrH2rcn8SGWW6ScPu0RZVmqBWFSq', '孙测试', 'sun@company.com', '13800000006', '技术部', '测试工程师', 'employee', 3, 'active', '2025-11-13 11:38:56', '2026-01-22 15:19:36');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (7, 'market_leader', '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK', '周市场总监', 'zhou@company.com', '13800000007', '市场部', '市场总监', 'leader', 2, 'active', '2025-11-13 11:38:56', '2026-01-22 14:30:05');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (8, 'market001', '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK', '吴市场', 'wu@company.com', '13800000008', '市场部', '市场专员', 'employee', 7, 'active', '2025-11-13 11:38:56', '2026-01-22 15:19:36');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (9, 'market002', '$2a$10$O8AeR7R2dcuFGmRtkck8zeI7Hhgz66XCXfQMHOtULoX190.mXLgmK', '郑策划', 'zheng@company.com', '13800000009', '市场部', '活动策划', 'employee', 7, 'active', '2025-11-13 11:38:56', '2026-01-24 22:04:00');
INSERT INTO smart_attendance.users (id, username, password, real_name, email, phone, department, position, role, direct_leader_id, status, create_time, update_time) VALUES (10, 'ceshi', '$2a$10$xpWdJVBYOlVvGfWQjZXweuZujj254sQ9K47H.gBFnMnp.pBVPu9ty', '李四', 'ceshi@company.com', '13800000010', '技术部', '测试工程师', 'employee', 3, 'active', '2025-12-09 16:51:18', '2026-05-10 14:29:11');

INSERT INTO smart_attendance.attendance_rules (id, rule_name, work_start_time, work_end_time, tolerance_minutes, status, created_by, create_time, update_time) VALUES (1, 'default', '08:00:00', '18:00:00', 10, 1, 1, '2025-11-13 11:38:56', '2026-05-25 00:44:43');
INSERT INTO smart_attendance.attendance_rules (id, rule_name, work_start_time, work_end_time, tolerance_minutes, status, created_by, create_time, update_time) VALUES (3, '测试', '08:00:00', '18:00:00', 10, 0, 3, '2026-01-15 15:15:43', '2026-05-25 00:44:43');
INSERT INTO smart_attendance.attendance_rules (id, rule_name, work_start_time, work_end_time, tolerance_minutes, status, created_by, create_time, update_time) VALUES (5, '测试1', '10:00:00', '18:00:00', 5, 0, 2, '2026-01-29 18:00:37', '2026-04-17 22:25:22');
