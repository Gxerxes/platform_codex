# Palette BFF API 合约（Step 0 草案）

> 以下为 MVP 候选接口，企业真实接口与安全策略确认前不得视为最终契约。

## Hello API

### GET /api/hello

用途：验证应用启动和基础请求链路。

成功响应：`200 OK`

```json
{
  "message": "Hello, Palette"
}
```

## 健康端点

由 Spring Boot Actuator 提供：

- `/actuator/health`
- `/actuator/health/liveness`
- `/actuator/health/readiness`

生产暴露范围需在安全配置中确认。

## 可观测性端点

- `/actuator/metrics`
- `/actuator/prometheus`

指标端点应由生产安全策略限制。

## 标准错误响应（Step 2 已实现）

服务端使用 `application/problem+json`，并携带关联 ID：

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "The requested resource was not found.",
  "instance": "/api/not-found",
  "correlationId": "请求提供或系统生成的关联 ID"
}
```

每个响应也会包含 `X-Correlation-ID` 响应头。客户端提供的安全关联 ID 会原样保留，否则服务端生成 UUID。

## 候选认证接口

- `GET /oauth2/authorization/{registration-id}`：发起登录，由 Spring Security 原生实现。
- `GET /login/oauth2/code/{registration-id}`：OIDC 回调，由 Spring Security 原生处理。
- `POST /api/auth/logout`：本地及 OIDC 退出候选接口。
- `GET /api/auth/session`：返回脱敏的认证状态，不暴露令牌。

## 认证接口（Step 4 已实现骨架）

### GET /api/auth/session

返回脱敏认证状态，不暴露令牌：

```json
{
  "authenticated": true,
  "subject": "keycloak-user-id",
  "preferredUsername": "palette.user"
}
```

### OAuth2/OIDC 端点

仅启用 `oauth2` Profile 时可用：

- `GET /oauth2/authorization/keycloak`
- `GET /login/oauth2/code/keycloak`

## 候选受控代理接口

形式待确认，原则上禁止任意目标参数：

```text
GET /api/downstream/{registered-service}/{path}
```

实现前必须确认：路径、方法、Header、限流、超时、重试和错误映射。

## 下游代理接口（Step 8 已实现骨架）

### GET /api/downstream/{registered-service}/{path}

- 服务名必须存在于 `palette.downstream.services` 注册表。
- 路径禁止 `..`、绝外部目标参数或查询代理覆盖。
- 下游目标地址只来自配置。
- 请求只转发相关受控 Header 和关联 ID。
- 未注册服务返回 `404`。
- 下游超时返回 `504`。
- 下游不可用返回 `502`。

## 状态码约定

- `401 Unauthorized`：未登录、Session 失效或令牌失效。
- `403 Forbidden`：已认证但角色或权限不足。
- `502 Bad Gateway`：受控下游不可用且无可接受降级。
- `504 Gateway Timeout`：受控下游超时。

## 会话接口（Step 5 已实现）

- `GET /api/auth/session`：要求认证，返回脱敏身份与认证状态，不返回 Session ID、Cookie 或令牌。
- `POST /api/auth/logout`：启用 CSRF 后失效本地 Session、清除认证和会话 Cookie。

Logout 响应：

```json
{
  "logout": true
}
```

## 令牌状态接口（Step 6 已实现骨架）

### GET /api/auth/tokens/status

参数：`registrationId`，默认 `keycloak`。

响应不包含令牌值：

```json
{
  "hasAccessToken": true,
  "hasRefreshToken": true,
  "accessTokenExpired": false,
  "refreshRequired": false,
  "accessTokenExpiresAt": "2026-11-29T12:00:00Z",
  "registrationId": "keycloak"
}
```

## 登出契约（Step 7 已实现）

### POST /api/auth/logout

请求需要启用 CSRF。成功响应：

```json
{
  "logout": true,
  "oidcLogout": false
}
```

可选参数 `post_logout_redirect_uri` 仅在该地址存在于 `palette.logout.allowed-post-logout-redirect-uris` 中时允许重定向。

未配置 OIDC Logout 时始终执行本地 Session 清理，不暴露 OIDC 或令牌信息。

## 权限契约（Step 9 已实现）

### GET /api/permissions/admin

需要认证且具备配置权限 `palette.admin.view`。

- 未认证：`401 Unauthorized`
- 已认证但无权限：`403 Forbidden`
- 配置了 `ROLE_ADMIN` 或等价权限：`200 OK`

权限映射来自 `palette.authorization.role-permissions`，后端始终执行校验；前端权限仅用于界面展示。
