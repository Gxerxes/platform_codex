# WABI Next Generation
## Enterprise Test Automation Framework — Playwright + TypeScript

Architecture design proposal for a common test framework serving multiple PTS applications.

## 1. Design Goals

The objective is not to translate Ruby code line by line into TypeScript, but to establish an independently deliverable, business-agnostic enterprise testing foundation that is easy to adopt. Business teams focus on **What to Test**, while the common framework addresses **How to Test**.

| Goal | Description |
|---|---|
| Reusability / Business Agnostic | Reuse common capabilities across projects without embedding Clearing or Settlement logic. |
| Easy Adoption / Extensibility | Adopt through dependency installation and configuration, with pluggable authentication and data sources. |
| Maintainability / Scalability | Support independent maintenance, upgrades, parallel and distributed execution. |
| Observability / Isolation | Standardize logs, reports and traces; isolate test state. |
| Developer Experience / AI Readiness | Reduce test authoring complexity and enable future AI-assisted testing. |

## 2. Technology Stack

| Area | Recommended Technology |
|---|---|
| Language and runtime | TypeScript Strict Mode, Node.js LTS |
| Execution, UI, API and assertions | Playwright Test, Locator, APIRequestContext, expect |
| Optional BDD | playwright-bdd / Gherkin |
| Engineering | pnpm Workspace, TypeScript Compiler, ESLint, Prettier |
| Configuration and logging | TypeScript + Zod, Pino |
| Data | JSON / CSV / Excel / Factory, pluggable database adapters |
| Reporting | Playwright HTML / JUnit / JSON, optional Allure |
| Framework testing | Vitest, Playwright integration tests |
| Delivery | GitLab CI / Jenkins, internal npm registry, Changesets |
| Documentation | Markdown / TypeDoc |

Do not reimplement the test runner, browser lifecycle, retry mechanism, assertion engine or parallel execution engine.

## 3. Overall Architecture

```mermaid
flowchart TD
 A[Business Projects: Clearing / Settlement / OFP] --> B[Public SDK / Fixtures / Configuration]
 B --> C[Common Capabilities: UI / API / Auth / Data / DB / Reporting]
 C --> D[Playwright Test Foundation]
 D --> E[Infrastructure: CI / Docker / Registry / Secrets / Artifacts]
```

The business layer owns test cases, page objects, workflows and domain data. The integration layer exposes stable public interfaces. The capability layer provides reusable modules. Playwright provides the execution foundation, while infrastructure supports delivery and governance. The MVP does not require Spring Boot or a separate backend; a centralized test management portal can be introduced later.

## 4. Repository Architecture

Adopt a modular monorepo with independent business repositories.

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

| Package | Responsibility |
|---|---|
| @wabi/core | Common types, error model, extension interfaces |
| @wabi/config | Configuration loading, environment management, schema validation |
| @wabi/fixtures | Dependency injection, lifecycle and resource management |
| @wabi/ui | Reusable components and interaction helpers |
| @wabi/api | HTTP requests, authentication integration, response validation |
| @wabi/auth | Authentication abstraction and session management |
| @wabi/data | Data loading, generation, transformation and validation |
| @wabi/database | Database connection abstraction and data validation |
| @wabi/reporting | Reports, logs and test evidence |
| @wabi/utils | File, date and other utilities |
| @wabi/bdd | Optional Gherkin integration |
| @wabi/cli | Project initialization and environment diagnostics |
| @wabi/sdk | Public framework entry point |

Dependency direction: Business → SDK → Fixtures → Capability Modules → Core / Config / Utilities. Modules depend on Playwright as needed. Circular dependencies and dependencies from Core to business code are prohibited. Adapters implement public interfaces; consumers must not import private implementation files. The SDK aggregates interfaces without carrying business logic. This is the target architecture; modules may be consolidated for the MVP.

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

The second command installs optional adapters. Business projects independently manage their tests and versions, consuming the framework through the internal registry without modifying framework source code.

## 6. Core Module Design

### 6.1 Fixture-driven Architecture

Business Test → Business Fixtures → WABI Common Fixtures → Playwright Native Fixtures. Avoid global mutable state by using test-scoped fixtures. Expensive resources that can safely be shared may use worker scope.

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

Business project extension:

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

The code illustrates the proposed interfaces. Specific imports, type implementations and factory registration are omitted; this is not a complete runnable project.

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

Configuration precedence, highest to lowest: explicit CLI overrides → environment variables → environment configuration → project configuration → framework defaults. Validate configuration at startup using Zod. Inject credentials through CI secrets. Avoid fixed paths, hardcoded business dates and global configuration pollution.

### 6.3 UI Automation

Test Case → Business Workflow → Page Object → Component Object → Playwright Locator. The common UI package provides genuinely reusable components such as tables, dialogs, dropdowns, date pickers, pagination and file uploads. HudUI-specific implementations belong in `@wabi/hud-ui`. Avoid oversized BasePage classes and unnecessary wrappers around click, fill and locator.

### 6.4 API Automation

Build on APIRequestContext, providing request options, response validation, authentication handlers, request IDs and error handling. Business services own domain-specific endpoints.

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

Return an independent response for each request instead of maintaining module-level `last_response_headers`. Do not unconditionally retry requests with side effects, such as trade creation.

### 6.5 Authentication

```typescript
export interface AuthProvider {
  authenticate(context: BrowserContext): Promise<void>;
}
```

Support eIDP, OIDC, Basic Auth and custom adapters. Explicitly design role handling, session and token lifecycles, and parallel account isolation. This interface is only a starting point for UI authentication; API authentication may have a separate interface. Never commit storageState to Git.

### 6.6 Test Data Management

| Capability | Responsibility |
|---|---|
| Data Loader | CSV / JSON / Excel |
| Data Factory | Dynamic data generation |
| Data Resolver | Variable, date and template substitution |
| Data Validator | Schema and field validation |
| Data Lifecycle | Preparation, isolation and cleanup |
| Data Comparison | File and structured data comparison |

Preserve the value of existing WABI data assets. TradeFactory, PositionFactory and SettlementFactory remain in business projects.

## 7. Test Execution Lifecycle

1. **Configuration Initialization:** Load and validate configuration and execution dependencies.
2. **Setup Project / Worker Initialization:** Prepare authentication and safely shared resources.
3. **Test Fixture Initialization:** Isolate context, API client and logger.
4. **Test Data Preparation:** Prepare business data and prerequisites.
5. **Test Execution:** UI / API / DB / E2E validation.
6. **Evidence Collection:** Screenshots, traces, logs and attachments.
7. **Test Teardown:** Clean up business data and release resources.
8. **Reporting & Publishing:** HTML, JUnit, CI artifacts and Jira.

Financial systems require particular attention to business dates, transaction identifiers, accounts and shared environment conflicts. Browser isolation does not guarantee business data isolation.

## 8. Optional BDD

Use Playwright Test as the sole core execution engine, with playwright-bdd as an optional extension. Native tests serve UI, API and regression testing; Gherkin serves business acceptance and cross-team collaboration. Both share fixtures, reporting and parallel execution. Validate compatibility of existing features, hooks, tags and step definitions before migration; direct migration cannot be assumed.

## 9. Reporting & Observability

Prioritize native HTML, JUnit and JSON reports, extending them with standardized test IDs, failure classification and evidence management. Evidence includes screenshots, Trace Viewer, video, test logs, API details and data diffs. A centralized dashboard can be introduced later to display passed, failed, skipped and flaky tests, module pass rates and failure evidence. It is not required for the MVP. Reports should be redacted and subject to retention policies.

## 10. Engineering & Distribution

Process: Development → Quality Gate → Integration Test → Consumer Compatibility Test → Build & Release → Internal npm Registry → Business Adoption.

| Capability | Approach |
|---|---|
| Versioning and releases | SemVer, Changesets, Changelog |
| Quality | Lint, Type Check, Vitest, Playwright, Contract Tests |
| Runtime | Version-pinned Docker image or internal environment |
| Onboarding | Getting Started, API Reference, create-wabi CLI |
| Security and governance | Dependency Scan, Secret Scan, Code Owners, Deprecation Policy |

Validate internal mirrors and offline installation for Node.js, npm packages, browser binaries and Docker images in restricted networks early in the project.

## 11. Current WABI vs. Next Generation

| Dimension | Current WABI (Screenshot Observations) | Next Generation |
|---|---|---|
| Language | Ruby + Python | Primarily TypeScript |
| Execution | Cucumber | Playwright Test |
| UI | Selenium + Playwright | Playwright |
| Architecture | Mixed business and common capabilities | Modular layered architecture |
| Configuration | CSV / YAML / global variables | Typed configuration |
| State | Some global state | Scoped fixtures |
| Business isolation | Mixed within one repository | Independent business repositories |
| API | Ruby module | Instance-based client |
| Authentication | Partially coupled to business initialization | Auth adapter |
| Data | Files and utility scripts | Data management |
| Runtime | Some fixed directory dependencies | Standardized runtime |
| Distribution | Common package mechanism requires validation | Versioned npm packages |
| BDD | Core execution model | Optional extension |
| Reporting | Custom utilities | Native reporter + extension |
| Onboarding and governance | Require further validation | CLI, templates, release lifecycle |

The screenshots already show common dependencies such as `wabi-core` and `wabi-web`. It cannot be concluded that the original framework lacks modularity or distribution capabilities. This assessment concerns only the observable business repository; the complete source code has not been reviewed.

## 12. Implementation Roadmap

| Phase | Estimated Timeline | Deliverables |
|---|---|---|
| Foundation | Week 1–2 | Monorepo, config, fixtures, SDK, basic UI/API |
| Common Capabilities | Week 3–4 | Auth, API client, UI, data, logging |
| Enterprise Integration | Week 5–6 | eIDP, HudUI, DB, CI, registry, evidence |
| Cross-project POC | Week 7–8 | Two independent projects validating adoption, isolation and upgrades |
| Migration & Productization | Week 9+ | Existing test migration, BDD, documentation, CLI and governance |

The MVP requires only core, config, fixtures, ui, api and sdk, together with two example projects, templates, documentation and basic engineering configuration. The timeline assumes engineers familiar with TypeScript and Playwright and excludes migration of the entire existing test suite.

## 13. Success Criteria

| Metric | Proposed Target |
|---|---|
| New Project Onboarding | Complete basic onboarding within 30 minutes |
| Cross-project Adoption | At least two independent projects |
| Business Dependency in Core | 0 |
| Core Global Mutable State | 0 |
| Package Distribution | Independent installation and upgrades |
| Parallel Execution | Verified business data isolation |
| Failure Evidence | Automatically generate necessary evidence on failure |
| Core Unit Test Coverage | ≥80% |
| Configuration Validation | Completed at startup |
| Consumer Source Modification | No framework source changes required for adoption |

These are proposed acceptance targets, not achieved metrics.

## 14. Framework vs. Platform

**Level 1 — Common Test Framework:** SDK, fixtures, UI/API, configuration, authentication and test data.

**Level 2 — Test Automation Platform:** Job scheduling, centralized reporting, execution nodes and dashboard. A portal may be built using Palette UI Framework + Spring Boot BFF.

**Level 3 — Intelligent Testing Platform:** AI test generation, failure analysis, impact analysis and intelligent regression testing.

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

**Do not reinvent Playwright on top of Playwright. Build enterprise testing engineering standards and reusable common capabilities on its foundation.**
