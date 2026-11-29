# Palette 开发进度

## 当前阶段

**Step 6 — Token Lifecycle Management**

状态：令牌状态、过期判定、刷新提前量和并发锁骨架已实现，等待验证与提交。

本 Step 不暴露 Access、Refresh 或 ID Token 值。

## Step 5 已完成

- 配置 Servlet Session 超时，支持环境变量覆盖。
- 配置 HttpOnly、Secure 可配置、SameSite=Lax 和自定义 Cookie 名称。
- 启用 Session Fixation 的 migrate-session 策略。
- 限制一个用户最多保持一个并发会话，不阻止新登录。
- 配置本地 Logout：失效 Session、清除认证和会话 Cookie。
- 会话状态接口要求认证且不暴露 Session ID 或 Cookie。
- 为认证、未认证、Logout 和会话脱敏增加测试。

## Step 5 验证结果

- `./gradlew clean test`：成功。
- `/api/auth/session` 未认证访问返回 `401`。
- 认证用户可读取脱敏会话状态。
- Logout 测试中 Mock Session 被失效。
- 本地会话未暴露令牌或会话标识。

## 未实施

- Redis / Spring Session 分布式存储。
- Access/Refresh Token 生命周期。
- OIDC 远程 Logout。
- 企业多实例部署验证。

## 下一步

经确认后进入 **Step 7 — Logout & Authentication Lifecycle**。
