# Android redesign plan

## Current handoff

**2027-01-02 · Rethink UI 0.5.9-ui.1** based on fork `0ce3055a3fd71609e70028fcaafe0b41f0985c7a`, including the [post-0.5.9 Compose migration](UPSTREAM_SYNC.md). [Charter](CHARTER.md) · [Upstream discussion](https://github.com/celzero/rethink-app/issues/3381)

Home and root navigation are native Compose. Tap RETHINK for the original Home or Firewall Assist. Other screens reuse stock controls. Activity shows up to 100 recent results from stored logs. App counts use distinct connection UIDs and domains use distinct normalized DNS names. Event totals and the graph cover the selected window of available records. Logging gaps and retention can shorten the history.

**Build** — JDK 17, Gradle 9.6.0, Android SDK 37, Firestack `390ee9e6a7`. Reproduce using the pinned wrapper.

```sh
./gradlew :app:assembleFdroidRedesignDebug
./gradlew :app:testFdroidRedesignDebugUnitTest --tests '*HomeRenderTest*'
./gradlew :app:assembleFdroidFullDebug
```

**Evidence** — App source tree `0b180cc6d3c09551c6bf99678290a0593dca6217`. The local build used Gradle at the wrapper version, a local dependency cache and the matching AAPT2 binary (15978811).

- `assembleFdroidRedesignDebug` succeeded. Universal APK `Rethink-UI-0.5.9-ui.1-universal.apk`, code 30000076, SHA-256 `d10edc3b68c4c9821bcc3db73f69b47143b9aac150d4797881a4b22edfd0043b`. Android debug certificate SHA-256 `6b2af1598e77fa02d79a2ad154171c4ed67a09d2ced8e0278377db3a18ebb3da`. Keep signing keys out of the source tree.
- Verified v1/v2 signatures, 16 KB ZIP alignment, archive integrity, exported launcher alias, unique authorities, VPN service permission and four native Firestack libraries byte-for-byte against the pinned AAR. Checked the APK for the redesign classes and absence of the Home fixture.
- Both `HomeRenderTest` tests passed. Robolectric API 35 rendered 390 × 780 list and graph with test-only values and exercised view switching and the Stop callback. The Room test checked grouped counts, event counts, half-open time boundaries and all four lists. The native view retains four tabs and uses installed app icons with letter fallbacks. The prototype retains its sample RPN tab.
- Unmodified fork tree 10bb3cd78f09b71eec74b191ac1feabd1e2a29bf built with assembleFdroidFullDebug. Its local git-describe label was baseline-059. All four packaged libgojni.so files matched. The only permission name difference was the package-scoped dynamic receiver permission.
- No attached test device. Installation, real VPN protection, RPN network silence, imports, expiry, updates, large text, tablet and TV behavior remain unverified. No release signing or publication.

**Next action** — Install the debug preview alongside official Rethink on a test phone. Verify consent, live traffic, block and undo, restart and no RPN activity against the checks below. Keep the original installation intact. The stock debug baseline must be tested separately because it shares the official app ID.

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
| Build | Add `redesign` alongside `full` and `tv` in the existing `releaseType` dimension of [app/build.gradle.kts](app/build.gradle.kts). Start with the F-Droid channel. Share the phone dependency and code generation configuration explicitly. Use `:app:assembleFdroidRedesignDebug` for a private test APK. |
| Fork code | Own Compose screens, state mapping, navigation, resources and tests separately. Use `app/src/redesign/` for production code and `app/src/testRedesign/` for focused unit tests. No duplicate classes in shared sources. |
| Phone integration | Reuse the [phone manifest](app/src/full/AndroidManifest.xml) where possible. Check launcher aliases, app lock, backup handlers, notifications, provider authorities, phone dependencies and code generation. Inspect the merged manifest. Keep stock outputs unchanged. |
| State and actions | Trace [HomeScreenFragment](app/src/main/java/com/celzero/bravedns/ui/fragment/HomeScreenFragment.kt) and [HomePresentation](app/src/main/java/com/celzero/bravedns/ui/compose/home/HomePresentation.kt). Map existing observations to screen state. Send actions through existing controllers. Use one narrow entry point for the new shell and keep non-RPN legacy screens reachable. |
| Networking | Reuse Firestack, BraveVPNService, firewall rules, DNS, WireGuard, proxy managers and Room. Keep fork policy checks at the smallest necessary boundaries. No second VPN, database or independent copy of policy state. |

### Shared changes to review on every upgrade

| Files | Purpose and regression check |
|---|---|
| `app/build.gradle.kts`, `VariantPolicy.kt`, `src/stock/` | Share the phone manifest, dependencies and KSP. Compile full, TV and F-Droid redesign. Only redesign should suppress RPN. |
| `HomeScreenFragment.kt`, `HomeChromeLayout.kt` | Dispatch to variant-specific Home and navigation. Confirm stock renders original screens. |
| `HomeChrome.kt`, `HomeScreenActivity.kt`, `GuidedTourManager.kt`, `NotificationHandlerActivity.kt` | Exclude RPN tabs, tour targets, selections and old notification entry points in redesign. Check four tabs and non-RPN alerts. |
| `Constants.kt`, `AppLockActivity.kt` | Resolve the preview's own UID and merged alias names. Check app lock on/off, launcher and self-exclusion alongside stock. |
| `RethinkDnsApplication.kt`, `RpnProxyUpdateWorker.kt`, `BraveVPNService.kt`, `RpnProxyManager.kt` | Suppress RPN state, registration, billing and worker activity. Check cold start, reboot, VPN restart and independent proxies. |
| `RestoreAgent.kt` | Reject RPN-dependent settings or staged app mappings before applying. Verify failed imports leave existing rules unchanged. |

### RPN exclusion

The alpha tab check alone leaves other paths to inspect. Use one variant-specific capability flag. Check [RpnProxyManager](app/src/main/java/com/celzero/bravedns/rpnproxy/RpnProxyManager.kt), [the VPN service](app/src/main/java/com/celzero/bravedns/service/BraveVPNService.kt), [worker scheduling](app/src/main/java/com/celzero/bravedns/scheduler/RpnProxyUpdateWorker.kt), purchase checks, routes, intents and restore. Prevent activation, registration, purchase, subscription checks, automatic reconnect and RPN-specific background traffic. Cancel stale RPN work. Reject an incompatible restore before applying routes if it would weaken protection. Preserve unrelated DNS and proxy settings.

### Installation and updates

The debug preview uses `com.wenli767.rethink.preview` and the label Rethink UI. The reserved release ID is `com.wenli767.rethink`. A release will install separately. Keep the Kotlin namespace stable where possible. Check package-dependent authorities, intents, file access and self-exclusion. Use a dedicated stable release signing key held outside Git and a distinct debug identity. Record only the public certificate fingerprint. Increase the effective version code for each supported APK output, accounting for ABI offsets. Test a clean install alongside official Rethink and an in-place fork upgrade with settings intact. Verify backup compatibility separately.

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
