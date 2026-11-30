# WABI Common Test Framework — High-Level Gap Analysis

## 1. Executive Summary

当前 WABI 项目已经具备 BDD、UI Automation、API Automation、Test Data Management、并行执行及报告相关能力，并通过 `wabi-core` 和 `wabi-web` 引入已有基础组件。

然而，当前 Repository 更接近一个基于 WABI 的业务自动化测试解决方案，而不是可直接被多个独立项目消费的公共测试框架。主要差距不在于测试功能数量，而在于架构解耦、模块化、标准化、可扩展性及框架产品化（Framework Productization）。

**Assessment scope:** 本报告基于已提供的目录及部分源码截图，不包含完整源码审计、依赖分析或运行验证。未展示的能力不能认定为不存在。现有 wabi-core / wabi-web 的内部能力及发布机制需要进一步确认。

## 2. High-Level Gap Overview

| ID | Gap | 核心问题 | Priority | Evidence |
|---|---|---|---|---|
| G01 | Architecture Decoupling | 框架与业务实现未充分分离 | P0 | 已观察 |
| G02 | Modularity & Reusability | 独立消费边界不清晰 | P0 | 部分观察 |
| G03 | Configuration Management | 配置、环境及业务数据混合 | P0 | 已观察 |
| G04 | State & Lifecycle Management | 共享状态及测试隔离风险 | P0 | 部分观察 |
| G05 | Extensibility | 标准扩展契约尚未验证 | P1 | 部分观察 |
| G06 | Runtime & Portability | 默认运行路径依赖项目结构 | P1 | 已观察 |
| G07 | Packaging & Distribution | 增量公共能力的独立分发尚未确认 | P0 | 待验证 |
| G08 | Standardization | 技术栈及公共接口治理 | P1 | 部分观察 |
| G09 | Engineering & Quality | 框架自身质量保障 | P1 | 待验证 |
| G10 | Developer Experience | 跨项目快速接入能力 | P1 | 待验证 |
| G11 | Governance & Maintenance | 版本、兼容性与维护机制 | P1 | 待验证 |
| G12 | Security & Compliance | 安全默认配置及凭证治理 | P1 | 部分观察 |

P0 为公共框架落地的关键事项；P1 为规模化推广前应解决或验证的事项。优先级为建议，并非生产缺陷等级。

## 3. Detailed High-Level Gaps

### G01 — Architecture Decoupling
- Current: Env.rb 同时加载公共 Gem、ClearingBusinessObject、RefDataObject、DeliveryUtil 等业务模块；LoadConfig.rb 依赖 Clearing 登录实现。
- Impact: 其他项目复用当前初始化逻辑时可能被迫引入无关业务依赖。
- Target: Framework 与 Application 分层，业务依赖框架，框架不依赖具体业务。

### G02 — Modularity & Reusability
- Current: Playwright Session、Runtime、API Client、Utilities 与业务代码共存；已有部分良好封装，但独立消费能力尚未验证。
- Impact: 新项目可能需要复制代码或引入不必要的依赖，形成维护分支。
- Target: 提供明确的公共 API 和可选能力模块，支持 UI-only、API-only 等接入方式；优先复用已有 WABI Gem。

### G03 — Configuration Management
- Current: LoadConfig.rb 混合 CSV 解析、业务日期、交易方向及全局状态；Env.rb 强制设置 MODE 和 BROWSER；Playwright Settings 已出现统一配置优先级的设计。
- Impact: 不同项目、环境及 CI 执行方式难以独立配置。
- Target: 分离 Framework、Environment、Application Configuration 与 Test Data；统一配置优先级、校验和错误提示。

### G04 — State & Lifecycle Management
- Current: LoadConfig.rb 使用 Ruby 全局变量；RestApiClient 保存模块级 last_response_headers。完整 Hooks、World 和资源清理实现未展示。
- Impact: 同进程 Scenario 状态污染、交错调用覆盖及资源清理风险；不能据此认定多进程并行已发生冲突。
- Target: Scenario-scoped Context、明确的 Browser/API 生命周期及异常清理；验证串行与并行隔离。

### G05 — Extensibility
- Current: Request ID 使用特定用户、日期和序列号规则；Playwright Session 支持构造参数注入，已有扩展基础。
- Impact: 新项目采用不同认证、请求规范或报告方式时可能需要修改公共源码。
- Target: 为认证、请求头、Request ID、报告及运行时提供稳定扩展契约；具体业务策略由消费者提供。

### G06 — Runtime & Portability
- Current: PlaywrightRuntime 默认查找 Tools/ui_playwright；配置读取依赖 Dir.pwd。已观察到 CLI 环境变量覆盖能力。
- Impact: 不同目录、CI Runner、离线环境下的部署可能需要额外调整。
- Target: 可配置路径、统一运行时分发、版本兼容检查及环境诊断。

### G07 — Packaging & Distribution
- Current: 已观察到 wabi-core、wabi-web 的 require 及 Gemfile/Gemfile.lock；当前工程新增公共能力是否独立发布尚未确认。
- Impact: 如果只能通过复制 Repository 接入，将增加升级和维护成本。
- Target: 在现有 Gem 体系中发布可版本化的公共能力，通过内部制品库或批准的分发方式安装；避免重复建设已有组件。

### G08 — Standardization
- Current: Ruby/Python/Shell 工具共存，Selenium 与 Playwright 双依赖，目录包含历史版本和迁移文档。
- Impact: 如果缺少统一规范，消费者的实现方式和维护成本可能出现分化。
- Target: 统一目录约定、命名、公共 API、错误处理、日志及报告契约；明确新旧浏览器技术栈的支持策略。多语言或双技术栈本身并非缺陷。

### G09 — Engineering & Quality
- Current: 已有 GitLab CI、Jenkinsfile、Rakefile、parallel_tests 等相关组件；未验证公共模块的独立测试及质量门禁。
- Impact: 公共组件变更可能影响多个消费者，回归风险随推广范围增加。
- Target: Framework Unit/Integration Tests、兼容性测试、可复用 CI 模板及发布质量门禁。

### G10 — Developer Experience
- Current: 已看到 README 和部分设计文档，但未验证独立项目的 Quick Start、Starter Template 或接入耗时。
- Impact: 新团队可能需要熟悉现有业务工程才能开始使用框架。
- Target: 提供最小示例、接入指南、配置模板、故障诊断及清晰的公共 API 文档。

### G11 — Governance & Maintenance
- Current: 已有依赖版本锁定；公共组件所有权、发布周期、兼容性和弃用机制未确认。
- Impact: 多项目使用后可能出现版本分叉、升级困难及责任边界不清。
- Target: 明确 Owner、Semantic Versioning、Release Notes、兼容性政策及支持流程。

### G12 — Security & Compliance
- Current: PlaywrightSession 默认 ignore_https_errors: true，并定义 --no-sandbox 启动参数；实际启用范围和凭证管理未验证。
- Impact: 不安全默认值可能被其他项目继承；日志、截图、Trace 可能包含敏感数据，需检查现有控制。
- Target: 安全默认值、显式环境例外、Secrets Management、证据脱敏与访问控制。

## 4. Target Architecture

```text
Project A          Project B          Project C
(Business Tests)   (Business Tests)   (Business Tests)
       |                 |                 |
       +-----------------+-----------------+
                         |
            Public API / Configuration
                         |
          WABI Common Test Capabilities
  +-------------------------------------------+
  | UI / API / Context / Lifecycle / Config   |
  | Authentication / Data / Reporting / Utils  |
  +-------------------------------------------+
                         |
              Existing WABI Foundation
             wabi-core / wabi-web / Libraries

Cross-cutting: CI/CD, Distribution, Quality,
Documentation, Security, Versioning, Governance
```

此为逻辑架构，不预设必须新建 Gem 或 Repository。应先确认已有公共组件能力，再决定扩展或提取方式。

## 5. Recommended Roadmap

| Phase | Focus | Deliverable |
|---|---|---|
| 1 | Foundation Assessment | 现有 WABI 能力清单、依赖边界、目标范围 |
| 2 | Architecture Decoupling | 独立 Bootstrap、配置和 Scenario Context |
| 3 | Common Capability Extraction | 可独立消费的 UI/API 等公共模块 |
| 4 | Framework Productization | 分发、版本、文档、CI、质量及安全机制 |
| 5 | Cross-project POC | 非 Clearing 项目独立接入及回归验证 |

建议采用渐进式改造，不进行无必要的整体重写，也不将 Selenium 向 Playwright 的全面迁移设为公共框架落地的必然前提。

## 6. Success Criteria

- [ ] 新项目无需复制现有业务 Repository 即可接入。
- [ ] 公共框架不强制加载 Clearing 等业务模块。
- [ ] 消费者可独立配置环境、认证和测试数据。
- [ ] API-only 消费者不必安装浏览器运行环境。
- [ ] Scenario 状态隔离及资源清理经过验证。
- [ ] 公共组件可独立测试、发布、升级。
- [ ] 具备标准接入文档、示例及 CI 执行方式。
- [ ] 安全默认值及例外策略得到确认。
- [ ] 至少一个非 Clearing 项目通过独立接入 POC。
- [ ] 现有业务测试通过必要的回归验证。

## 7. Conclusion

当前 Repository 不宜未经改造直接作为跨项目公共测试框架推广，但已经具备可演进的技术基础。建议优先评审并复用 wabi-core / wabi-web，将现有增量公共能力从业务工程中解耦，建立稳定的消费边界及工程治理机制。

**The primary gap is not test automation capability, but framework productization: transforming existing capabilities into a reusable, extensible, independently consumable and maintainable enterprise test framework.**
