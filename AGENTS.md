# Working on the Android fork

Read [CHARTER.md](CHARTER.md) and the **Current handoff** in [UI_UX_REDESIGN_PLAN.md](UI_UX_REDESIGN_PLAN.md) first. Use [UPSTREAM_SYNC.md](UPSTREAM_SYNC.md) for upgrades. The owner's current request determines scope.

- This repository owns the working Kotlin/Compose app. The linked web prototype supplies interaction references only. Keep sample traffic and simulated protection states out of production.
- Keep fork screens, navigation and adapters in `app/src/redesign/`. Keep shared changes small and list each exception and its reason in the plan. Preserve upstream phone and TV behavior. Reuse upstream controllers, settings and storage.
- Disable RPN throughout the redesign variant, including activation after restore and scheduled work. Keep ordinary WireGuard, proxies and DNS independent. Never silently reroute affected traffic.
- Follow the current milestone. Compare relevant behavior with the baseline, run focused checks and record actual results. Separate build, installation and device evidence. Redact real traffic, account details and keys.
- For a handoff, update the plan in place with the revision tested, remaining gaps and one next action. Keep upgrade provenance in the sync guide. Avoid duplicating status in other documents.
- Do not publish APKs, contact upstream or change networking policy as a side effect of UI work. Keep signing material out of the repository.
