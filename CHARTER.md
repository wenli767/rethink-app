# Rethink UI fork charter

Build an independently installable Android app that helps people see whether protection is working, understand a blocked request and safely change the responsible setting. Preserve Rethink's networking behavior and advanced controls across upstream releases.

## Product commitments

- **Working protection.** Use real VPN, DNS, firewall, WireGuard and proxy services, live logs and persisted rules. Distinguish a running service, passing traffic, policy blocks, timeouts and partial failures. Show an unknown state when evidence is missing.
- **Complete access.** Keep existing non-RPN workflows reachable during migration. Preserve onboarding, app lock, advanced settings, per-app routing, diagnostics, backups and recovery. Retain an upstream screen until its replacement demonstrates equivalent behavior.
- **RPN is excluded.** The redesign must prevent Rethink Proxy Network activation, subscriptions, registration, routing and background updates. Keep independent HTTP, SOCKS5, Orbot, WireGuard and DNS options. A restored RPN dependency must be visible and resolved without silently allowing direct traffic.
- **Predictable navigation.** A tab opens its root. Back returns within a task. Protect unsaved edits and keep actions usable with the keyboard open. Prioritize readable, compact layouts on phones and tablets, accessible labels, scalable text, adequate touch targets, light and dark themes and reduced motion.
- **Safe decisions.** Show recorded reasons separately from current settings. Make the scope, consequences and duration of an exception clear before changing protection. Do not present a UI change as a networking fix.

## Architecture and ownership

Use a separate Compose source set and Android build variant, following the separation already used for [TV](app/src/tv). Keep the stock phone and TV variants intact. Connect the redesign through small adapters to the existing engine, controllers, repositories and database. Keep a single owner for every setting and traffic decision. Changes to packet handling, privacy or routing policy require separate review and explicit approval.

This repository owns native implementation, build evidence and device validation. The [web prototype](https://github.com/wenli767/rethink-ui-prototype) owns design experiments. The [upstream discussion](https://github.com/celzero/rethink-app/issues/3381) is open to feedback. Independent development can proceed without a maintainer response.

## Acceptance and maintenance

Demonstrate real traffic, correct enforcement and persistence, useful failure states and safe upgrades on an installed build. Verify that every retained capability remains reachable. Ship in small increments and disclose unverified behavior. Preserve Apache-2.0 licensing, notices, attribution and distinct fork branding.

Track stable upstream releases and review security fixes. Keep a reproducible record of the upstream revision and shared changes. Publication and upstream submissions require separate owner authorization. For an upstream contribution, follow its development guidance, reference the relevant issue and keep fork packaging outside the patch.

[Implementation and device checks](UI_UX_REDESIGN_PLAN.md) · [Upgrade procedure](UPSTREAM_SYNC.md)
