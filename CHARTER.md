# Rethink UI Fork — Project Charter

**Status:** Independent fork and upstream design proposal · 2026-12-27  
**Repository:** wenli767/rethink-app  
**Upstream:** celzero/rethink-app  
**Project focus:** Android UI and user experience, not a replacement networking engine.

## Mission
Make RethinkDNS understandable, reliable to operate, and visually intuitive without sacrificing its unusually powerful firewall, DNS, VPN/proxy, and network controls.

Preserve the upstream application's working capabilities while improving how users discover, understand, configure, and diagnose them. This is an independently maintained UI-focused fork, not an official RethinkDNS release.

## Independent fork and upstream proposal

The [interactive prototype](https://github.com/wenli767/rethink-ui-prototype) owns design experiments and comparison with its approved [v0.1.0 baseline](https://github.com/wenli767/rethink-ui-prototype/releases/tag/v0.1.0). This repository owns native Android implementation and device validation. A prototype release does not establish Android parity.

Keep the fork independently usable. Offer improvements to [celzero/rethink-app](https://github.com/celzero/rethink-app) in small, reviewable pieces, even if the maintainers only want some of the design. Favor existing Compose and Material conventions. Once the design is convincing, seek feedback before investing heavily in Android changes. A maintainer declining a proposal does not block independent work.

With owner approval, share a versioned, interactive comparison and a concise account of the user problem, observed steps, tradeoffs and retained capabilities. Follow the [upstream development guidance](https://github.com/celzero/rethink-app#development). Check existing issues, discuss feature work in an open issue first, and reference it in each upstream commit. Keep fork branding, build differences and unrelated work out of proposed patches. The owner authorizes publication and upstream contact separately.

## Governing principles

1. **Functionality first.** Preserve existing settings, policies, firewall behavior, DNS routing, WireGuard and proxy modes, logs, imports/exports, and other supported workflows. Do not remove a function merely to simplify a screen.
2. **Networking remains upstream-owned.** Reuse the existing VPN service, Firestack integration, DNS implementation, policy engine, and data stores. Do not change packet processing or security-sensitive behavior without a separately approved, verified fix.
3. **Truthful operational state.** Distinguish service running, connectivity verified, VPN handshake, DNS health, traffic blocked by policy, and genuine connection failures. Never label a setup “Protected” solely because its switch is on.
4. **Visual meaning over explanatory text.** Make hierarchy, icons, layout, state, and meaningful graphics carry information. Use clear labels and accessible descriptions; never depend on color or iconography alone.
5. **High information value, low clutter.** Every prominent item should answer a real user question or support an action. No decorative graphs, redundant status cards, oversized empty space, or statistics without context.
6. **Task-centered UX.** Organize the product around setting protections, understanding traffic, handling exceptions, and recovering failures. Firewall, DNS, VPN/Proxy, and Network are functional domains; logs and activity span them. This does not require four permanent home-screen cards.
7. **Progressive disclosure without hiding essentials.** Keep essential health and meaningful activity visible; make advanced details available when needed. Maintain direct paths from a problem to its cause, setting, and safe action.
8. **Accessibility and device fit.** Support compact phones and tablets, light/dark modes, readable typography, scalable text, usable touch targets, screen readers, and reduced-motion expectations.
9. **Reuse before rewriting.** Prefer adapting the existing Jetpack Compose UI and presentation-state layers. Keep changes concentrated in UI files, with carefully bounded integration changes where necessary. Preserve legacy paths until replacements have verified parity.
10. **Upstream compatibility.** Track upstream releases and security fixes, review merges, and minimize unnecessary conflicts. The fork must not become an unmaintainable full copy of the engine.
11. **Evidence before expansion.** Base work on actual screens, code, reproducible problems, and user-tested tasks. Treat unverified observations as hypotheses. Prefer small coherent releases over an all-at-once rewrite.

## Scope

**In scope**
- Navigation, screen layouts, design system, visual language, interaction patterns, onboarding, and error feedback across the Android app.
- Home, configuration, apps/firewall rules, DNS and blocklists, VPN/Proxy and WireGuard, network settings, logs/statistics, dialogs, and related workflows.
- Clear connection diagnostics and recovery actions that existing APIs safely support.
- UI-layer accessibility, responsive layouts, documentation, and targeted behavior/parity checks.

**Out of scope unless separately authorized**
- A new VPN, DNS resolver, firewall, or network interception engine.
- New paid-service infrastructure, subscription promises, or reimplementation of RPN.
- Security or networking fixes disguised as cosmetic work.
- Altering privacy guarantees or bypassing Android VPN restrictions.
- Claiming an upstream WireGuard or DNS reliability bug is fixed by changing its presentation.

## Design and engineering decisions

- Native Android UI is the implementation target. Use real Compose components and deterministic code-rendered previews; use genuine screenshots for references. Do not use AI-generated images unless explicitly requested.
- The currently migrated Compose architecture is the starting point. A dedicated UI build flavor is an **option to evaluate**, not an assumed requirement.
- Prefer a consistent presentation/state interface between UI and existing controllers, repositories, and policies. Avoid duplicating firewall/VPN state or creating a second source of truth.
- Keep all previously supported actions reachable while migrating screens. A replacement may remove an old path only after functional parity is demonstrated.
- Make the source repository, authorship, and license attribution clear. Fork signing, package identity, installation/migration, and entitlement compatibility require explicit review before distribution.

## Success criteria

The redesign succeeds when people can:
1. Recognize the actual operational condition of the VPN, DNS, firewall, and underlying network without searching through unrelated screens.
2. Identify what blocked a request, distinguish intended blocking from connectivity failure, and reach the relevant rule or safe recovery action directly.
3. Configure and inspect existing advanced capabilities without losing controls or creating ambiguous routing behavior.
4. Complete common tasks in fewer, clearer steps, with no material functionality regressions.
5. Update the fork with upstream engine/security changes without repeatedly rebuilding the interface.

Acceptance requires demonstrated behavior on real Android builds; screenshots and passing compilation alone are insufficient.

## Change authority and review

This charter defines project direction, not blanket permission to alter networking code or publish releases. Substantive scope changes and security-sensitive modifications need explicit owner approval. Record consequential design decisions and verification outcomes in the owning repository; keep project status here, not in Hedwig.

The implementation roadmap is in [UI_UX_REDESIGN_PLAN.md](UI_UX_REDESIGN_PLAN.md). Reassess the roadmap when the upstream UI architecture changes.
