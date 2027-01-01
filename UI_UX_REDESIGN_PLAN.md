# Android redesign plan

## Current handoff

**2027-01-01 · Native implementation pending.** The [proposal was submitted](https://github.com/celzero/rethink-app/issues/3381). The fork still has the stock phone and TV variants. No custom variant, RPN shutdown, signed redesign APK, device result or sync automation is established. [Charter](CHARTER.md) · [Pinned baseline and upgrades](UPSTREAM_SYNC.md)

**Next action** — Build the unchanged phone baseline from this repository with JDK 17, the Android SDK and the Gradle wrapper, following [Android CI](.github/workflows/android.yml). Record the source SHA, toolchain, task and artifact or exact blocker here.

```sh
./gradlew :app:assembleFdroidFullDebug
```

If dependency resolution fails, check the Firestack repository and revision in [gradle.properties](gradle.properties) against [settings.gradle.kts](settings.gradle.kts). Keep the pinned engine for this comparison.

The stock debug APK can share the official package ID. Use an isolated device or emulator for baseline checks. Preserve the official installation and its data.

## Design reference

Use the [pinned interaction specification](https://github.com/wenli767/rethink-ui-prototype/blob/6ab799db3523c70d48175bd315a40a938a577e91/proposal/INTERACTION_SPEC.md) and [interactive preview](https://wenli767.github.io/rethink-ui-prototype/). The [prototype handoff](https://github.com/wenli767/rethink-ui-prototype/blob/main/CHECKLIST.md) tracks web review separately. The following Android decisions take precedence.

- Omit the RPN tab, offers, account flows and RPN-only metrics. Keep Home, Stats, Configure and About. Each tab tap returns to its root. Back closes the top overlay first, then returns one level. Guard unsaved drafts on either path.
- Show protection and uptime above compact DNS, apps, universal rules and active routing summaries. Render actual transports and failures. Keep ordinary proxy controls available without an RPN account.
- Start Home activity with blocked apps over one hour. Keep Allowed/Blocked, category, list/graph and 10m/1h/24h/1w controls in view. Fit the graph on a normal handset. Scroll results independently and allow page scrolling when text or screen size requires it.
- Apply the [one-tap logs design](https://github.com/celzero/rethink-app/issues/3381#issuecomment-8228066441). A category label opens matching logs. Its count selects the category on Home. Give each action a separate accessible target.
- Apply filters consistently to the list and its corresponding graph series. Use the same clock for both views. Count distinct apps or domains across the whole interval, and count connection and DNS events separately. Indicate disabled logging or incomplete history. Never fill gaps with prototype data.

## Native integration

| Boundary | Implementation target |
|---|---|
| Build | Add `redesign` alongside `full` and `tv` in the existing `releaseType` dimension of [app/build.gradle.kts](app/build.gradle.kts). Start with the F-Droid channel. Share the phone dependency and code generation configuration explicitly. The planned task `:app:assembleFdroidRedesignDebug` does not exist yet. |
| Fork code | Own Compose screens, state mapping, navigation, resources and tests separately. Use `app/src/redesign/` for production code and `app/src/testRedesign/` for focused unit tests. No duplicate classes in shared sources. |
| Phone integration | Reuse the [phone manifest](app/src/full/AndroidManifest.xml) where possible. Check launcher aliases, app lock, backup handlers, notifications, provider authorities, phone dependencies and code generation. Inspect the merged manifest. Keep stock outputs unchanged. |
| State and actions | Trace [HomeScreenFragment](app/src/main/java/com/celzero/bravedns/ui/fragment/HomeScreenFragment.kt) and [HomePresentation](app/src/main/java/com/celzero/bravedns/ui/compose/home/HomePresentation.kt). Map existing observations to screen state. Send actions through existing controllers. Use one narrow entry point for the new shell and keep non-RPN legacy screens reachable. |
| Networking | Reuse Firestack, BraveVPNService, firewall rules, DNS, WireGuard, proxy managers and Room. Keep fork policy checks at the smallest necessary boundaries. No second VPN, database or independent copy of policy state. |

**Shared changes to review on every upgrade** — None implemented yet. When introducing a shared change, record the file, purpose, affected variants and focused regression check here. Include Gradle wiring, any launch hook and any RPN guard.

### RPN exclusion

The alpha tab check alone leaves other paths to inspect. Use one variant-specific capability flag. Check [RpnProxyManager](app/src/main/java/com/celzero/bravedns/rpnproxy/RpnProxyManager.kt), [the VPN service](app/src/main/java/com/celzero/bravedns/service/BraveVPNService.kt), [worker scheduling](app/src/main/java/com/celzero/bravedns/scheduler/RpnProxyUpdateWorker.kt), purchase checks, routes, intents and restore. Prevent activation, registration, purchase, subscription checks, automatic reconnect and RPN-specific background traffic. Cancel stale RPN work. Reject an incompatible restore before applying routes if it would weaken protection. Preserve unrelated DNS and proxy settings.

### Installation and updates

Choose and record a unique fork application ID and label before the first persistent install. Keep the Kotlin namespace stable where possible. Check package-dependent authorities, intents, file access and self-exclusion. Use a dedicated stable release signing key held outside Git and a distinct debug identity. Record only the public certificate fingerprint. Increase the effective version code for each supported APK output, accounting for ABI offsets. Test a clean install alongside official Rethink and an in-place fork upgrade with settings intact. Verify backup compatibility separately.

## Delivery and evidence

| Milestone | Completion evidence |
|---|---|
| 1. Baseline | Build the unmodified phone app. Map existing routes and record representative behavior with disposable data. Document unavailable hardware or failing dependencies. |
| 2. First working fork | Build and install the isolated variant. Verify app lock, VPN consent, start/stop/pause, live traffic, one enforced block and its reversal, persistent settings, no RPN activity and access to retained controls. |
| 3. Home and navigation | Verify root tabs, child Back, protected drafts, status, time filters, list/graph totals and one-tap logs against actual events. Test rotation, keyboard, large text and TalkBack on phone and tablet layouts. |
| 4. Remaining workflows | Replace screens incrementally. Record each capability below as retained, verified, blocked or explicitly deferred. Keep a working route during migration. |
| 5. Upgrade and release | Rehearse the [stable update procedure](UPSTREAM_SYNC.md), verify signing and in-place migration, then record the tested APK, revision, device, observed results and remaining limitations. |

### Functional checks

- **VPN and network** — Verify background operation, restart, Always-on/lockdown, IPv4/IPv6, captive portal handling and anti-censorship controls. Distinguish stopped, offline and partially failing routes.
- **DNS** — Exercise resolver selection, Split DNS, local/remote blocklists, trust rules and logs. Distinguish a deliberate block from an unreachable resolver.
- **Firewall** — Exercise universal, app, network-type, background, domain and IP rules, isolation, bypass and exclusion. Verify a scoped exception leaves other apps blocked. Check expiry and undo where supported.
- **Routing** — Exercise simple/advanced and per-app WireGuard, relay, reconnect, lockdown and fallback, SOCKS5, HTTP and Orbot. A failed tunnel must remain distinguishable from an active but idle one.
- **Recovery and diagnosis** — Trace a recorded decision to the current rule. Check histories, statistics, alerts, onboarding, settings, backup and restore. Verify RPN remains inactive after cold start, restart, upgrade and attempted RPN import.

Use real behavior for acceptance. Record untested cases explicitly. Never commit personal traffic, production backups, tunnel credentials or signing secrets.
