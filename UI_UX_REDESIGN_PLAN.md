# Rethink UI/UX Redesign — Development Plan

**Status:** Interactive prototyping underway. Native Android changes pending.  
**Date:** 2026-12-27  
**Repository:** wenli767/rethink-app (current main inspected)  
**Authority:** [CHARTER.md](CHARTER.md)

## 1. Objective and baseline

Redesign **the entire Android UI/UX**, not just Home, while retaining the existing RethinkDNS feature set and upstream networking behavior. Focus on an intuitive visual language, compact information-dense screens, predictable navigation, and actionable network diagnostics.

**Verified starting point:** This fork already includes Compose code under app/src/main/java/com/celzero/bravedns/ui/compose/ (including home/HomeContent.kt, home/HomePresentation.kt, RethinkTheme.kt, DNS, blocklists, app details, and network settings). HomeScreenFragment.kt still orchestrates considerable app/controller logic; BraveVPNService.kt and the network stack are separate. The Gradle build already declares full and tv variants. Do **not** plan as though the app were XML-only or assume a new flavor is needed.

**Unverified at plan creation:** A successful local build, how every current screen behaves on-device, compatibility of a separately signed fork with RPN purchases, and the reproducibility/root causes of reported UX and WireGuard problems.

### Prototype and contribution sequence

1. Iterate in [rethink-ui-prototype](https://github.com/wenli767/rethink-ui-prototype/blob/main/UI_UX_REDESIGN_PLAN.md). Use the accepted v0.1.0 simulation as a control. The first experiment is the v1.5 Home activity list and graph. Review it with the owner before translating it into Kotlin.
2. Measure identical tasks in both versions, starting with finding a blocked app, tracing a DNS decision and undoing a temporary exception. Record the starting state, taps, errors and return path. Identify any simulated behavior that needs Android support.
3. When ready and approved, publish a GitHub Pages comparison with a version switch, matched fictional data and separate saved state. Link it from one focused [upstream issue](https://github.com/celzero/rethink-app/issues) after checking for duplicates. Explain the problem and ask which improvements the maintainers would consider. Keep the proposal usable without an APK. No automatic screenshot publication is needed.
4. Use feedback to choose the first native slice. Verify available state and APIs first, especially time windows and temporary blocks. Keep fork-specific choices independent. For contributions, branch from current upstream, reference the open issue in every commit and submit one agreed change per pull request with targeted device evidence. Track decisions here, including any changes retained only in the fork.

## 2. Non-negotiable constraints

- Keep the upstream VPN service, Firestack integration, DNS and firewall engines, persisted policies, WireGuard behavior, and routing code unchanged for UI-only work.
- Preserve access to existing functions. Keep the current implementation reachable while replacing screens; don't silently drop rare or advanced controls.
- Treat loss of internet, tunnel failure, DNS timeout, and blocked-by-rule as distinct states. Don't infer “healthy” from a toggle.
- Do not disguise an upstream engine defect as solved by a new screen; report it separately.
- No AI-generated concept images by default. Use structured UI mockups, native/HTML code previews, and real screenshots.
- Avoid massive test suites, full rewrites, or new architecture layers without demonstrated need; use targeted validation per changed flow.
- Review upstream licensing/attribution, signing, package ID, backup/restore compatibility, and RPN entitlements before shipping a custom APK.

## 3. UX direction

### Information architecture

Use **Firewall, DNS, VPN & Proxy, and Network** as the four primary control domains. Treat **activity, logs, and diagnostics as cross-domain** capabilities—not an isolated pile of graphs. App-level settings and global rules should link to relevant domains without duplicating their underlying policy.

Do not decide the final home-screen layout in advance. The current layout already offers a protection header, DNS information, firewall and proxy summaries, log/activity pages, and app counts. The redesign must outperform that baseline in real tasks rather than simply repackage the same numbers.

### Visual and interaction principles

- **One-glance health:** show the actual connection/protection condition, including the difference between tunnel configured, active, and passing traffic.
- **Meaningful visuals:** use spatial grouping, restrained colors, expressive icons, state indicators, traffic paths, and small charts only when they make a condition easier to understand.
- **Compact, not cramped:** avoid giant cards and redundant labels; prioritize information density, hit targets, and text scaling.
- **Action from evidence:** blocked item → decision/reason → responsible rule or blocklist → scoped exception; failing tunnel → cause/context → safe reconnect action.
- **State-dependent interface:** healthy conditions stay quiet; warning/error states explain the concrete failure and next action.
- **Safety of controls:** destructive or privacy-reducing actions show consequences (e.g., direct-IP fallback, universal bypass, disabling filtering) and don't enable them silently.
- **Accessible by design:** labels, semantics, contrast, screen-reader announcements, and touch targets; no color-only statuses.

### Representative user journeys

1. Diagnose a Proton WireGuard tunnel that is marked enabled but failing; identify stale DNS and decide whether to reconnect or investigate.
2. Inspect a surge of Instagram blocks; distinguish DNS blocklist decisions, firewall/background restrictions, retries, and unrelated connectivity errors.
3. Enable “Block any app not in use”; exempt WhatsApp or watch synchronization deliberately, without accidentally disabling other policies.
4. Select a DNS resolver and malware blocklist; understand false positives and add a narrow, app-specific allow rule.
5. Configure Advanced / Per-app WireGuard, Split DNS, lockdown, and routing coverage without confusing these with Android Always-on VPN.

These are evaluation scenarios derived from observed user tasks, not a claim that a redesigned UI fixes the underlying network engine.

## 4. Technical strategy

**Preferred starting approach: Refactor and restyle the existing Compose presentation, not an Android overlay and not a networking fork.**

- Map the Compose screen implementations, navigation, persistent state, controller calls, and remaining legacy screens. Pay special attention to HomeScreenFragment and its Compose HomePresentation bridge.
- Create reusable visual primitives/tokens (spacing, typography, color semantics, status, errors, controls, charts) within the UI layer; preserve system dynamic/light/dark behaviors where practical.
- Expose an **effective-state contract** for each domain using existing app data: status, reason, key metrics, and permitted actions. Where a reliable signal is absent, render “unknown/unverified” rather than inventing one. Keep controller/storage ownership with upstream components.
- Incrementally implement new Compose screens and navigation, keeping existing screens as fallback until parity is proven. Do not create a duplicate engine, service, database, or state store.
- Only evaluate a dedicated UI product flavor/source set if it materially reduces upstream merge conflicts. The source currently has full/tv variants and extensive migrated Compose code; an additional flavor is a trade-off, not a prerequisite.

## 5. Work plan and gates

| Stage | Work | Completion evidence |
|---|---|---|
| 0. Baseline | Build the current fork unchanged. Use existing Android references and document the route map, feature inventory and behavior of DNS/firewall/WireGuard and app settings. Identify the actual build/dependency blockers. | Reproducible debug build or an explicitly documented blocker; comparison baseline established. |
| 1. Whole-app UX audit | Review each active screen and task end-to-end, including tablet layouts, dialogs, errors, scrolling, back behavior, access to logs, and settings discoverability. Separate defects from preferences; prioritize consequential failures. | One consolidated, prioritized issue inventory and functionality-parity checklist. |
| 2. Interaction/design system | Prototype distinct structured layout patterns, test density and information hierarchy, and specify visual state meanings, screen transitions, and shared components. Use actual app data or clearly labeled illustrative data. | Approved design direction; no speculative visual-only implementation. |
| 3. Operational shell | Build the home/nav structure with trustworthy VPN/DNS/firewall/network summaries and direct entry points. Reuse existing actions and retained screens. | Start/stop, status accuracy, back navigation, and critical routes demonstrated on-device. |
| 4. Critical workflows | Redesign VPN/WireGuard, DNS, firewall/app controls, and network settings in priority order. Include direct rule inspection and scoped exceptions. | Each replaced screen passes parity checklist; old screen remains available until then. |
| 5. Monitoring/diagnostics | Integrate logs, statistics, block reasons, and connectivity-failure explanations across domains, with event-to-action navigation. | Real failures and blocks are distinguished, traceable, and actionable without false success claims. |
| 6. Stabilize and release | Check phone/tablet layouts, dark/light, text scaling, accessibility, essential end-to-end cases, battery/performance regressions, installation/migration and signing, and upstream diff. | Verified installable artifact and documented remaining risks; no silent loss of functionality. |

Stage order may change only when evidence justifies it. Changes can ship in small increments; no need to finish all stages for the first usable build.

## 6. Required functional parity matrix

Track each current capability as **unchanged / redesigned-and-verified / retained in legacy UI / deferred with approval / blocked**:

- Start/stop/pause, Android VPN permission, always-on/lockdown behavior, service status, and background operation.
- DNS resolvers, Split DNS, on-device/remote blocklists, allow/trust rules, DNS logs and failures.
- Firewall universal/per-app rules, isolated/bypassed/excluded apps, network-type/background policies, IP/domain rules, import/export.
- WireGuard Simple/Advanced modes, per-app routing, relay/multi-hop where supported, tunnel health, reconnect, fallback/lockdown, and other proxies.
- Network settings, connectivity/captive portal handling, IPv4/IPv6, and anti-censorship options.
- App details, connection history, statistics, logs, alerts, settings, onboarding, and accessibility.
- RPN account/configuration and subscription-related screens **if their upstream services actually work in a forked build**; document constraints rather than claiming parity unverified.

## 7. Validation strategy (proportionate)

At each stage, compile the affected Android variant and execute a few representative real-device workflows. Keep automated checks focused on high-risk state transitions (running vs. failing tunnel, DNS unreachable, blocked vs. allowed, policy exception scope), navigation, and state persistence. Inspect compact phone and tablet layouts on device and check text scaling and TalkBack before release.

Do not require tests unrelated to the changed code. Do not treat a green build or an attractive mockup as proof that networking behavior was preserved.

**Failure-handling acceptance examples:** A failing Proton tunnel must not display a healthy VPN status; a deliberately blocked DNS domain must not be labeled as a resolver timeout; an app-specific exception must not become a global bypass; disabling a proxy must not silently imply direct fallback is safe.

## 8. Upstream sync and distribution

- Keep an upstream remote and a documented pinned starting commit. Review changes to Compose, navigation, state interfaces, Gradle variants, and VPN/DNS/firewall dependencies before merging updates.
- Favor UI-local changes and explicit, narrow adapter changes to reduce merge conflicts. Never automatically overwrite fork UI with upstream UI.
- Decide the release package/application ID and signing before installations. A separately signed APK cannot simply update the official installation; plan backup/restore and test any new application ID.
- Keep Apache-2.0 notices, third-party licenses, and attribution. Do not imply the fork is the official app.
- Verify builds, install paths, and service entitlements instead of assuming upstream store subscriptions or RPN purchase flows carry over.

## 9. Next decision

Review the Home prototype against the accepted simulation. Before substantial native implementation, discuss the proposal upstream with owner approval and complete the native baseline and workflow audit. Prioritize a small Home change with real state and intact navigation. An upstream decision is optional for the independent fork.

This plan does not authorize changes to the networking engine, signing, distribution, deployments or external submissions.
