# WABI Common Test Framework — High-Level Gap Analysis

## 1. Executive Summary

The current WABI project already provides capabilities related to BDD, UI automation, API automation, test data management, parallel execution and reporting. It also leverages existing foundation components through `wabi-core` and `wabi-web`.

However, the current repository is closer to a business-specific automation solution built on top of WABI than a common test framework that can be directly consumed by multiple independent projects. The primary gaps are not in the number of testing features, but in architectural decoupling, modularity, standardization, extensibility and framework productization.

**Assessment scope:** This report is based on the supplied directory structure and partial source code screenshots. It does not constitute a complete source code audit, dependency analysis or runtime validation. Capabilities not shown in the screenshots should not be assumed to be absent. The internal capabilities and release mechanisms of `wabi-core` and `wabi-web` require further assessment.

## 2. High-Level Gap Overview

| ID | Gap | Key Issue | Priority | Evidence |
|---|---|---|---|---|
| G01 | Architecture Decoupling | Insufficient separation between framework and business implementation | P0 | Observed |
| G02 | Modularity & Reusability | Unclear boundaries for independent consumption | P0 | Partially observed |
| G03 | Configuration Management | Configuration, environment and business data are mixed | P0 | Observed |
| G04 | State & Lifecycle Management | Shared state and test isolation risks | P0 | Partially observed |
| G05 | Extensibility | Standard extension contracts have not been validated | P1 | Partially observed |
| G06 | Runtime & Portability | Default runtime paths depend on repository structure | P1 | Observed |
| G07 | Packaging & Distribution | Independent distribution of additional common capabilities is unconfirmed | P0 | To be validated |
| G08 | Standardization | Technology stack and public interface governance | P1 | Partially observed |
| G09 | Engineering & Quality | Quality assurance for the framework itself | P1 | To be validated |
| G10 | Developer Experience | Rapid cross-project onboarding | P1 | To be validated |
| G11 | Governance & Maintenance | Versioning, compatibility and maintenance mechanisms | P1 | To be validated |
| G12 | Security & Compliance | Secure defaults and credential governance | P1 | Partially observed |

P0 indicates critical items for establishing a common framework. P1 indicates items to address or validate before wider adoption. These are recommended priorities, not production defect severity levels.

## 3. Detailed High-Level Gaps

### G01 — Architecture Decoupling
- **Current:** `Env.rb` loads both common gems and business-specific modules such as `ClearingBusinessObject`, `RefDataObject` and `DeliveryUtil`. `LoadConfig.rb` depends on the Clearing login implementation.
- **Impact:** Other projects reusing the current initialization logic may be forced to introduce unrelated business dependencies.
- **Target:** Establish clear framework and application layers. Business applications depend on the framework, while the framework remains independent of specific business applications.

### G02 — Modularity & Reusability
- **Current:** Playwright Session, Runtime, API Client and utilities coexist with business code. Some capabilities are already well encapsulated, but independent consumption has not been validated.
- **Impact:** New projects may need to copy code or introduce unnecessary dependencies, resulting in divergent maintenance branches.
- **Target:** Provide well-defined public APIs and optional capability modules supporting UI-only and API-only adoption. Prioritize reuse of existing WABI gems.

### G03 — Configuration Management
- **Current:** `LoadConfig.rb` mixes CSV parsing, business dates, trade sides and global state. `Env.rb` explicitly overrides `MODE` and `BROWSER`. Playwright Settings already demonstrates a unified configuration precedence design.
- **Impact:** Different projects, environments and CI execution modes may be difficult to configure independently.
- **Target:** Separate framework, environment and application configuration from test data. Standardize configuration precedence, validation and error messages.

### G04 — State & Lifecycle Management
- **Current:** `LoadConfig.rb` uses Ruby global variables, while `RestApiClient` stores module-level `last_response_headers`. Complete Hooks, World and resource cleanup implementations were not shown.
- **Impact:** Potential state leakage between scenarios within the same process, overwritten state during interleaved calls and resource cleanup risks. This does not establish that conflicts have occurred during multi-process parallel execution.
- **Target:** Introduce scenario-scoped context, explicit browser and API lifecycles, and reliable cleanup on exceptions. Validate both sequential and parallel test isolation.

### G05 — Extensibility
- **Current:** Request ID generation follows a specific user, date and serial number convention. Playwright Session supports constructor parameter injection, providing an existing foundation for extensibility.
- **Impact:** Projects with different authentication, request conventions or reporting requirements may need to modify common source code.
- **Target:** Define stable extension contracts for authentication, request headers, request IDs, reporting and runtime behavior. Allow consumers to supply business-specific strategies.

### G06 — Runtime & Portability
- **Current:** `PlaywrightRuntime` searches `Tools/ui_playwright` by default. Configuration loading depends on `Dir.pwd`. A CLI environment variable override is already present.
- **Impact:** Deployment across different directory structures, CI runners and offline environments may require additional adjustments.
- **Target:** Support configurable paths, standardized runtime distribution, version compatibility checks and environment diagnostics.

### G07 — Packaging & Distribution
- **Current:** References to `wabi-core` and `wabi-web`, together with `Gemfile` and `Gemfile.lock`, are visible. Independent publication of additional common capabilities in the current repository remains unconfirmed.
- **Impact:** If adoption requires copying the repository, upgrade and maintenance costs will increase.
- **Target:** Publish versioned common capabilities within the existing gem ecosystem, using an internal artifact repository or another approved distribution mechanism. Avoid duplicating existing components.

### G08 — Standardization
- **Current:** Ruby, Python and Shell tools coexist. Both Selenium and Playwright dependencies are present, alongside legacy directories and migration documentation.
- **Impact:** Without shared standards, implementation practices and maintenance costs may diverge across consumers.
- **Target:** Standardize directory conventions, naming, public APIs, error handling, logging and reporting contracts. Define support policies for legacy and newer browser automation technologies. Multiple languages or browser automation technologies are not inherently defects.

### G09 — Engineering & Quality
- **Current:** GitLab CI, Jenkinsfile, Rakefile and `parallel_tests` are present. Independent tests and quality gates for common modules have not been validated.
- **Impact:** Changes to shared components may affect multiple consumers, increasing regression risk as adoption expands.
- **Target:** Establish framework unit and integration tests, compatibility testing, reusable CI templates and release quality gates.

### G10 — Developer Experience
- **Current:** A README and some design documentation are visible, but independent-project quick starts, starter templates and onboarding effort have not been validated.
- **Impact:** New teams may need to understand the existing business repository before they can start using the framework.
- **Target:** Provide minimal working examples, onboarding guides, configuration templates, troubleshooting guidance and clear public API documentation.

### G11 — Governance & Maintenance
- **Current:** Dependency versions are locked. Shared component ownership, release cadence, compatibility and deprecation mechanisms remain unconfirmed.
- **Impact:** Cross-project adoption may lead to version fragmentation, difficult upgrades and unclear ownership.
- **Target:** Define component owners, semantic versioning, release notes, compatibility policies and support processes.

### G12 — Security & Compliance
- **Current:** `PlaywrightSession` defaults to `ignore_https_errors: true` and defines `--no-sandbox` launch arguments. Their actual usage scope and credential management have not been validated.
- **Impact:** Insecure defaults may be inherited by other projects. Logs, screenshots and traces may contain sensitive data; existing controls require review.
- **Target:** Establish secure defaults, explicit environment-specific exceptions, secrets management, evidence redaction and access controls.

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

This is a logical architecture and does not prescribe the creation of a new gem or repository. Existing common component capabilities should be assessed before deciding whether to extend or extract functionality.

## 5. Recommended Roadmap

| Phase | Focus | Deliverable |
|---|---|---|
| 1 | Foundation Assessment | Inventory of existing WABI capabilities, dependency boundaries and target scope |
| 2 | Architecture Decoupling | Independent bootstrap, configuration and scenario context |
| 3 | Common Capability Extraction | Independently consumable UI, API and other common modules |
| 4 | Framework Productization | Distribution, versioning, documentation, CI, quality and security mechanisms |
| 5 | Cross-project POC | Independent onboarding of a non-Clearing project and regression validation |

An incremental enhancement approach is recommended. Avoid unnecessary wholesale rewrites, and do not make a complete Selenium-to-Playwright migration a mandatory prerequisite for establishing the common framework.

## 6. Success Criteria

- [ ] New projects can adopt the framework without copying the existing business repository.
- [ ] The common framework does not forcibly load Clearing or other business-specific modules.
- [ ] Consumers can independently configure environments, authentication and test data.
- [ ] API-only consumers do not need to install a browser runtime.
- [ ] Scenario state isolation and resource cleanup are validated.
- [ ] Common components can be independently tested, released and upgraded.
- [ ] Standard onboarding documentation, examples and CI execution mechanisms are available.
- [ ] Secure defaults and exception policies are confirmed.
- [ ] At least one non-Clearing project successfully completes an independent onboarding POC.
- [ ] Existing business tests pass the necessary regression validation.

## 7. Conclusion

The current repository should not be promoted directly as a cross-project common test framework without further enhancement. Nevertheless, it provides a viable technical foundation for incremental evolution. The recommended approach is to assess and reuse `wabi-core` and `wabi-web`, decouple additional common capabilities from the business repository, and establish stable consumption boundaries and engineering governance mechanisms.

**The primary gap is not test automation capability, but framework productization: transforming existing capabilities into a reusable, extensible, independently consumable and maintainable enterprise test framework.**
