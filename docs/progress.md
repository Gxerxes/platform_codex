# Palette 开发进度

## 当前阶段

**Step 9 — Authorization**

状态：角色到权限映射、端点认证保护和方法级权限校验已实现，等待提交与下一阶段确认。

## Step 9 已完成

- 增加配置驱动角色权限契约。
- 增加后端权限服务和方法级 `@PreAuthorize`。
- 未认证保持 `401`，无权限保持 `403`。
- 普通用户不能访问管理员权限契约。
- 管理员角色可通过配置获得业务权限。
- 不依赖前端权限控制。

## 未实施

- Redis / Spring Session 分布式存储。
- Access/Refresh Token 生命周期。
- OIDC 远程 Logout。
- 企业多实例部署验证。

## 下一步

经确认后进入 **Step 7 — Logout & Authentication Lifecycle**。
