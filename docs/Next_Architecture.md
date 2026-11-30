# WABI Next Generation
## Enterprise Test Automation Framework — Playwright + TypeScript

面向 PTS 多业务项目的公共测试框架架构设计（建议稿）

## 1. Design Goals

目标不是将 Ruby 代码逐行翻译为 TypeScript，而是建立可独立交付、业务无关、易接入的企业级测试工程基础。业务团队关注 What to Test，公共框架负责 How to Test。

|目标|说明|
|---|---|
|Reusability / Business Agnostic|公共能力跨项目复用，不包含 Clearing、Settlement 业务逻辑|
|Easy Adoption / Extensibility|安装依赖、配置即可接入，支持可插拔认证及数据源|
|Maintainability / Scalability|独立维护、版本升级、并行与分布式执行|
|Observability / Isolation|统一日志、报告、Trace；隔离测试状态|
|Developer Experience / AI Readiness|降低编写门槛，支持未来 AI 辅助测试|

## 2. Technology Stack

|领域|建议技术|
|---|---|
|语言与运行时|TypeScript Strict Mode、Node.js LTS|
|执行、UI、API、断言|Playwright Test、Locator、APIRequestContext、expect|
|BDD（可选）|playwright-bdd / Gherkin|
|工程|pnpm Workspace、TypeScript Compiler、ESLint、Prettier|
|配置与日志|TypeScript + Zod、Pino|
|数据|JSON / CSV / Excel / Factory、可插拔数据库 Adapter|
|报告|Playwright HTML / JUnit / JSON，Allure 可选|
|框架测试|Vitest、Playwright integration tests|
|交付|GitLab CI / Jenkins、内部 npm Registry、Changesets|
|文档|Markdown / TypeDoc|

不重新实现 Test Runner、Browser Lifecycle、Retry、Assertion 或 Parallel Execution Engine。

## 3. Overall Architecture

```mermaid
flowchart TD
 A[Business Projects: Clearing / Settlement / OFP] --> B[Public SDK / Fixtures / Configuration]
 B --> C[Common Capabilities: UI / API / Auth / Data / DB / Reporting]
 C --> D[Playwright Test Foundation]
 D --> E[Infrastructure: CI / Docker / Registry / Secrets / Artifacts]
```

业务层拥有 Test Cases、Page Objects、Workflows、Domain Data。框架集成层提供稳定公共接口；公共能力层提供可复用模块；Playwright 提供执行基础；基础设施负责交付与治理。MVP 无需 Spring Boot 或独立后端，统一测试管理门户可在后续建设。

## 4. Repository Architecture

采用 Modular Monorepo + Independent Business Repositories。

```text
wabi-next/
├── packages/
│   ├── core/
│   ├── config/
│   ├── fixtures/
│   ├── ui/
│   ├── api/
│   ├── auth/
│   ├── data/
│   ├── database/
│   ├── reporting/
│   ├── utils/
│   ├── bdd/
│   ├── cli/
│   └── sdk/
├── adapters/        # eidp, hud-ui, oracle, postgres, jira
├── templates/       # basic, ui, api, bdd
├── examples/        # demo-ui, demo-api, demo-e2e
├── tests/           # integration, contract, compatibility
├── docs/            # getting-started, architecture, API, migration
├── scripts/
├── docker/
├── .gitlab-ci.yml
├── Jenkinsfile
├── pnpm-workspace.yaml
├── package.json
├── pnpm-lock.yaml
├── tsconfig.base.json
├── eslint.config.js
├── CHANGELOG.md
└── README.md
```

|Package|Responsibility|
|---|---|
|@wabi/core|公共类型、错误模型、扩展接口|
|@wabi/config|配置加载、环境管理、Schema Validation|
|@wabi/fixtures|依赖注入、生命周期、资源管理|
|@wabi/ui|公共组件及交互辅助|
|@wabi/api|HTTP 请求、认证集成、响应校验|
|@wabi/auth|认证抽象、Session 管理|
|@wabi/data|数据加载、生成、转换、校验|
|@wabi/database|数据库连接抽象及数据验证|
|@wabi/reporting|报告、日志、测试证据|
|@wabi/utils|文件、日期等工具|
|@wabi/bdd|可选 Gherkin 集成|
|@wabi/cli|项目初始化、环境检查|
|@wabi/sdk|公共接入入口|

依赖方向：Business → SDK → Fixtures → Capability Modules → Core / Config / Utilities。各模块按需依赖 Playwright。禁止循环依赖及 Core 反向依赖业务；Adapter 实现公共接口；消费者不得引用未公开内部文件。SDK 只聚合接口，不承载业务逻辑。以上是目标架构，MVP 可合并模块。

## 5. Business Project Architecture

```text
clearing-automation/
├── tests/           # ui, api, e2e, smoke
├── pages/           # trade, position, dashboard
├── components/      # trade-form
├── workflows/       # create-trade, settlement
├── services/        # trade, position
├── fixtures/        # clearing.fixture.ts
├── test-data/       # factories, templates, positive, negative
├── assertions/
├── config/          # sit.ts, uat.ts
├── playwright.config.ts
├── wabi.config.ts
├── package.json
└── README.md
```

```bash
pnpm add -D @wabi/sdk @playwright/test
pnpm add -D @wabi/eidp @wabi/hud-ui
```

第二条命令为可选 Adapter。业务项目独立管理测试代码及版本，通过内部 Registry 消费框架，不需要修改框架源码。

## 6. Core Module Design

### 6.1 Fixture-driven Architecture

Business Test → Business Fixtures → WABI Common Fixtures → Playwright Native Fixtures。避免全局可变状态，使用 test-scoped fixtures；昂贵且安全共享的资源可采用 worker scope。

```typescript
import { test as base } from '@playwright/test';
type WabiFixtures = {
  api: ApiClient;
  logger: Logger;
  testData: TestDataManager;
};
export const test = base.extend<WabiFixtures>({
  api: async ({ request }, use) => {
    await use(new ApiClient(request));
  },
  logger: async ({}, use, testInfo) => {
    await use(createLogger(testInfo.testId));
  },
  testData: async ({}, use) => {
    await use(new TestDataManager());
  },
});
export { expect } from '@playwright/test';
```

业务项目扩展：

```typescript
import { test as base } from '@wabi/sdk';
export const test = base.extend<{
  tradePage: TradePage;
  tradeService: TradeService;
}>({
  tradePage: async ({ page }, use) => {
    await use(new TradePage(page));
  },
  tradeService: async ({ api }, use) => {
    await use(new TradeService(api));
  },
});
```

```typescript
test('Create a clearing trade', async ({
  tradePage, tradeService, testData,
}) => {
  const trade = testData.create('trade');
  await tradePage.createTrade(trade);
  const result = await tradeService.getTrade(trade.id);
  expect(result.status).toBe('CREATED');
});
```

代码为接口设计示例，省略具体 import、类型实现及 Factory 注册，并非完整可运行项目。

### 6.2 Configuration Management

```typescript
export default defineWabiConfig({
  projectName: 'clearing',
  environment: process.env.TEST_ENV ?? 'sit',
  ui: { baseURL: process.env.UI_BASE_URL },
  api: { baseURL: process.env.API_BASE_URL, timeout: 30_000 },
  auth: { provider: 'eidp' },
  reporting: {
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
});
```

优先级从高到低：CLI 显式覆盖 → 环境变量 → 环境配置 → 项目配置 → 框架默认值。Zod 启动校验；凭证通过 CI Secret 注入。避免固定路径、硬编码业务日期及全局配置污染。

### 6.3 UI Automation

Test Case → Business Workflow → Page Object → Component Object → Playwright Locator。公共 UI 包提供 Table、Dialog、Dropdown、Date Picker、Pagination、File Upload 等实际可复用组件。HudUI 专属实现放入 @wabi/hud-ui。避免巨大 BasePage 和对 click/fill/locator 的无价值二次封装。

### 6.4 API Automation

基于 APIRequestContext，提供 request options、response validation、auth handler、request ID、error handling。业务 Endpoint 由业务 Service 管理。

```typescript
export class TradeService {
  constructor(private readonly api: ApiClient) {}
  createTrade(data: TradeRequest) {
    return this.api.post('/trades', data);
  }
  getTrade(id: string) {
    return this.api.get(`/trades/${id}`);
  }
}
```

每次请求返回独立响应，不使用模块级 last_response_headers。对于创建交易等有副作用请求，禁止无条件自动重试。

### 6.5 Authentication

```typescript
export interface AuthProvider {
  authenticate(context: BrowserContext): Promise<void>;
}
```

支持 eIDP、OIDC、Basic Auth、Custom Adapter。角色、Session、Token 生命周期及并行账号隔离需要明确设计。上述接口仅为 UI 认证起点，API 认证可另设接口。storageState 不得提交 Git。

### 6.6 Test Data Management

|能力|职责|
|---|---|
|Data Loader|CSV / JSON / Excel|
|Data Factory|动态生成|
|Data Resolver|变量、日期、模板替换|
|Data Validator|Schema 与字段校验|
|Data Lifecycle|准备、隔离、清理|
|Data Comparison|文件及结构化数据比较|

保留现有 WABI 的数据资产价值；TradeFactory、PositionFactory、SettlementFactory 留在业务项目。

## 7. Test Execution Lifecycle

1. Configuration Initialization：加载、校验配置及执行依赖。
2. Setup Project / Worker Initialization：准备认证及可共享资源。
3. Test Fixture Initialization：隔离 Context、API Client、Logger。
4. Test Data Preparation：准备业务数据与前置条件。
5. Test Execution：UI / API / DB / E2E Validation。
6. Evidence Collection：Screenshot、Trace、日志、附件。
7. Test Teardown：清理业务数据、释放资源。
8. Reporting & Publishing：HTML、JUnit、CI Artifacts、Jira。

金融系统特别关注业务日期、流水号、账号及共享环境冲突。浏览器隔离不等于业务数据隔离。

## 8. Optional BDD

Playwright Test 作为唯一核心执行引擎，playwright-bdd 作为可选扩展。Native Tests 用于 UI/API/Regression；Gherkin 用于业务验收及跨团队协作。两者共享 Fixtures、Reporting、Parallel Execution。迁移前验证现有 Feature、Hooks、Tags、Step Definitions 的兼容性，不能假设直接迁移。

## 9. Reporting & Observability

优先原生 HTML、JUnit、JSON 报告，扩展统一测试 ID、失败分类及 Evidence Management。证据包括 Screenshot、Trace Viewer、Video、Test Logs、API Details、Data Diff。统一 Dashboard 可后续建设，展示 Passed/Failed/Skipped/Flaky、模块通过率及失败证据；不属于 MVP 必需功能。报告应脱敏并设置保留期限。

## 10. Engineering & Distribution

流程：Development → Quality Gate → Integration Test → Consumer Compatibility Test → Build & Release → Internal npm Registry → Business Adoption。

|能力|方案|
|---|---|
|版本与发布|SemVer、Changesets、Changelog|
|质量|Lint、Type Check、Vitest、Playwright、Contract Tests|
|运行环境|版本固定的 Docker Image 或内部环境|
|接入|Getting Started、API Reference、create-wabi CLI|
|安全与治理|Dependency Scan、Secret Scan、Code Owners、Deprecation Policy|

提前验证隔离网络中的 Node.js、npm packages、浏览器二进制及 Docker 镜像的内部镜像和离线安装能力。

## 11. Current WABI vs. Next Generation

|维度|Current WABI（截图观察）|Next Generation|
|---|---|---|
|语言|Ruby + Python|TypeScript 为主|
|执行|Cucumber|Playwright Test|
|UI|Selenium + Playwright|Playwright|
|架构|业务与公共能力混合|模块化分层|
|配置|CSV / YAML / 全局变量|Typed Configuration|
|状态|部分全局状态|Scoped Fixtures|
|业务隔离|同一 Repository 混合|独立业务 Repository|
|API|Ruby Module|Instance-based Client|
|认证|部分与业务初始化耦合|Auth Adapter|
|数据|文件及工具脚本|Data Management|
|Runtime|部分固定目录依赖|标准化运行环境|
|分发|公共包机制需验证|Versioned npm Packages|
|BDD|核心执行模式|Optional Extension|
|报告|自定义工具|Native Reporter + Extension|
|接入与治理|尚需验证|CLI、Template、Release Lifecycle|

截图已经显示 wabi-core、wabi-web 等公共依赖，不能断言原框架没有模块化或分发能力。评审仅针对可观察到的业务 Repository，未审查完整源码。

## 12. Implementation Roadmap

|阶段|时间（估算）|交付|
|---|---|---|
|Foundation|Week 1–2|Monorepo、Config、Fixtures、SDK、基础 UI/API|
|Common Capabilities|Week 3–4|Auth、API Client、UI、Data、Logging|
|Enterprise Integration|Week 5–6|eIDP、HudUI、DB、CI、Registry、Evidence|
|Cross-project POC|Week 7–8|两个独立业务项目验证接入、隔离、升级|
|Migration & Productization|Week 9+|存量迁移、BDD、文档、CLI、治理|

MVP 仅需 core、config、fixtures、ui、api、sdk，以及两个示例项目、模板、文档和基础工程配置。时间假设有熟悉 TypeScript/Playwright 的工程人员，不含全部存量用例迁移。

## 13. Success Criteria

|指标|建议目标|
|---|---|
|New Project Onboarding|30 分钟内完成基础接入|
|Cross-project Adoption|至少两个独立项目|
|Business Dependency in Core|0|
|Core Global Mutable State|0|
|Package Distribution|独立安装及升级|
|Parallel Execution|验证业务数据隔离|
|Failure Evidence|失败自动生成必要证据|
|Core Unit Test Coverage|≥80%|
|Configuration Validation|启动时完成|
|Consumer Source Modification|接入无需修改框架源码|

以上为建议验收目标，非已实现指标。

## 14. Framework vs. Platform

Level 1 — Common Test Framework：SDK、Fixtures、UI/API、配置、认证、测试数据。

Level 2 — Test Automation Platform：任务调度、统一报告、执行节点、Dashboard。可采用 Palette UI Framework + Spring Boot BFF 建设门户。

Level 3 — Intelligent Testing Platform：AI Test Generation、Failure Analysis、Impact Analysis、智能回归。

## 15. Architecture Principles

- Playwright Native First
- Fixture-driven Architecture
- Modular Monorepo
- Business-independent Core
- Adapter-based Extension
- Independent Business Repositories
- Package-based Distribution
- Optional BDD
- Progressive Migration

**不要在 Playwright 上面再造一个 Playwright，而是基于 Playwright 构建企业级测试工程标准和可复用的公共能力。**
