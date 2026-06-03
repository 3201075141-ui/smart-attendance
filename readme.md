# 智慧考勤系统 | Smart Attendance System

![Java](https://img.shields.io/badge/Java-11-blue.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.3-brightgreen.svg)
![MySQL](https://img.shields.io/badge/MySQL-8.0-orange.svg)
![Redis](https://img.shields.io/badge/Redis-7.0-red.svg)

> 基于 RBAC 权限模型的考勤与请假审批系统，支持员工/领导/HR 三角色权限隔离，具备完整的请假审批流、考勤打卡、日历管理与 WebSocket 实时通知能力。

## 项目背景

传统考勤系统普遍存在以下痛点：

- 请假状态与员工考勤状态不同步
- 审批流程不透明，缺乏实时通知
- 请假结束后员工无法正常打卡的边界问题

本系统针对上述问题设计了**状态机联动机制**，并通过 **WebSocket 实时推送**、**定时任务状态同步**、**复工中间态**等方案完整覆盖考勤业务全场景。

## 核心亮点

- **状态机联动 + 复工中间态**：请假生效 → 员工状态自动变更为"请假"；请假结束 → 员工进入"复工中间态"，提供30分钟窗口期完成打卡；定时任务 + 双向校验保证状态最终一致性

- **RBAC 权限控制**：Spring Security + JWT 实现员工/领导/HR 接口级权限隔离

- **WebSocket 实时推送**：请假申请、审批结果、请假结束延迟提醒实时触达用户，附带 Token 认证 + 心跳保活机制

- **高可用日历数据**：节假日 API 调用失败时自动重试（支持指数退避）

- **性能测试**：JMeter 模拟 100 人同时打卡，打卡接口平均响应 40ms

## 技术栈

| 类别       | 技术                                       |
|----------|------------------------------------------|
| 后端框架     | Spring Boot 2.7.3 + MyBatis-Plus 3.5.3.1 |
| 安全与权限    | Spring Security + JWT（HS512）             |
| 数据库      | MySQL 8.0 + Redis（缓存）                    |
| 实时通信     | WebSocket + 心跳保活 + Token 认证              |
| 定时任务     | Spring Schedule（支持状态双向修复）                |
| API 文档   | Knife4j（Swagger 增强）                      |
| HTTP 客户端 | OkHttp 4.12.0（节假日 API 调用 + 重试机制）         |
| 工具库      | Hutool、Lombok、Jackson                    |
| 部署       | 阿里云 ECS + Nginx                          |

## 关键设计

### 状态机联动 + 复工中间态
定时任务（10分钟轮询）实现状态同步，业务允许延迟，成本最低。同时提供双向校验修复。

**请假状态转移表**

| 当前状态 | 触发事件     | 目标状态 | 附加动作           |
|------|----------|------|----------------|
| 无    | 员工提交请假申请 | 待审批  | WebSocket通知审批人 |
| 待审批  | 员工取消请假申请 | 取消   | 无              |
| 待审批  | 领导审批拒绝   | 拒绝   | WebSocket通知申请人 |
| 待审批  | 领导审批通过   | 批准   | WebSocket通知申请人 |
| 批准   | 到达请假开始时间 | 生效   | 修改员工状态为请假      |
| 生效   | 到达请假结束时间 | 完成   | 修改员工状态为复工/活跃   |
| 生效   | 员工提前结束请假 | 完成   | 修改员工状态为复工      |

**员工状态转移表**

| 当前状态 | 触发事件          | 目标状态 | 触发来源 |
|------|---------------|------|------|
| 活跃   | 请假生效          | 请假中  | 定时任务 |
| 请假中  | 请假结束且当前为工作时间  | 复工   | 定时任务 |
| 请假中  | 请假结束且当前为非工作时间 | 活跃   | 定时任务 |
| 复工   | 完成复工打卡        | 活跃   | 员工操作 |
| 复工   | 次日早晨仍未打卡      | 活跃   | 定时任务 |

定时任务（10分钟轮询）实现状态同步，业务允许延迟，成本最低。同时提供双向校验修复：

生效中的请假 → 员工状态必须是 LEAVE

状态为 LEAVE 的员工 → 必须有生效中的请假

## 性能测试

| 测试场景 | 并发数    | 平均响应速度 | 错误率 |
|------|--------|--------|-----|
| 登录   | 100    | 189ms  | 0%  |
| 上班打卡 | 100    | 40ms   | 0%  |
| 测试工具 | JMeter |

## 项目结构

```text
src/main/java/com/qingyi/smartattendance
├── config               # Security、JWT、WebSocket、Redis、定时任务配置
├── controller/api       # 考勤、请假、日历、规则、用户接口
├── service              # 业务逻辑 + 批量查询优化 + WebSocket 推送
├── mapper               # MyBatis-Plus Mapper
├── domain               # DTO / VO / PO
├── common               # 常量、自定义异常
└── utils                # JWT 工具、Security 工具、Bean 拷贝增强
```
API 文档
启动项目后访问：http://localhost:8080/doc.html#/home

## 主要模块：

| 模块   | 路径                     | 角色     |
|------|------------------------|--------|
| 用户登录 | /api/user/auth/login   | 无限制    |
| 考勤打卡 | /api/attendance/emp/** | 员工     |
| 请假申请 | /api/leave/emp         | 员工     |
| 请假审批 | /api/leave/approval    | 领导/ HR |
| 考勤规则 | /api/rule/hr/**        | HR     |
| 日历管理 | /api/calendar/hr/**    | HR     |

## 未来优化
- [ ] 定时任务改为 Redis ZSET 延迟队列，实现秒级状态同步
- [ ] 引入 RabbitMQ 解耦通知模块，支持多渠道推送（邮件、钉钉）
- [ ] 添加 Guava RateLimiter 接口限流
- [ ] 补充 JUnit + Mockito 单元测试
- [ ] 提供 docker-compose.yml 一键启动

## 关于作者
- 何泽涛 | 江西财经大学 · 软件工程 | 2026 届

- GitHub：https://github.com/3201075141-ui

- 邮箱：3201075141@qq.com

- 职位意向：Java 开发工程师（实习/校招）

本系统为毕业设计，已独立完成设计、开发、测试、部署全流程。

## 快速启动

### 1. 环境要求

- JDK 11+
- MySQL 8.0+
- Redis 6.x+
- Maven 3.6+

### 2. 克隆项目

```bash
git clone https://github.com/3201075141-ui/smart-attendance.git
cd smart-attendance
```
### 3. 配置文件
修改 application.yml 中的jwt密钥、数据库、Redis 和节假日 API 配置：

```yaml
server:
  port: 8080

jwt:
  secret: 请设置一个密钥
  expiration: 86400000

spring:
  main:
    allow-circular-references: true
  mvc:
    pathmatch:
      matching-strategy: ant_path_matcher

  datasource:
    url: your_database_url
    username: your_database_username
    password: your_database_password
    driver-class-name: com.mysql.cj.jdbc.Driver

  redis:
    host: your_redis_host
    port: your_redis_port
    password: your_redis_password
    database: your_redis_database

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl

knife4j:
  enable: true

holiday:
  api:
    base-url: 找一个可以查找法定节假日的api
    timeout-seconds: 30

calendar:
  keep-years: 1

attendance:
  clock-window: 30

app:
  default:
    hr:
      id: 2
  ```

### 4. 初始化数据库
```sql
CREATE DATABASE smart_attendance;
USE smart_attendance;
```

sql脚本位置：docs/sql/init.sql
默认密码均为123456
### 5. 运行项目
```bash
mvn clean spring-boot:run
访问 API 文档：http://localhost:8080/doc.html
```