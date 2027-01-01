# Updating the Android fork

**Status** — Manual procedure and automation design. No scheduled sync or redesigned APK is implemented. Use this guide for [stable Rethink releases](https://github.com/celzero/rethink-app/releases). The [development plan](UI_UX_REDESIGN_PLAN.md) owns variant details and the shared changes to inspect.

## Accepted upstream baseline

| Reference | Revision |
|---|---|
| Stable release already included | [v0.5.9](https://github.com/celzero/rethink-app/releases/tag/v0.5.9) at `cc822c8c14f72f994e5df4291ca7d6e13418c2bf` |
| Upstream commit actually inherited | [26c9c49d](https://github.com/celzero/rethink-app/commit/26c9c49df39617f378b284c0c9338b05ddb6f79a) · `26c9c49df39617f378b284c0c9338b05ddb6f79a` |
| Last tested fork upgrade | None yet |

The inherited commit already includes the post-release Compose migration and build fixes. Preserve those commits. A v0.5.9 sync should do nothing. Update this table in the accepted upgrade PR with the release, resolved commit, any extra upstream fixes and a link to validation evidence. Git history preserves prior baselines.

## Select and merge a candidate

1. Use a clean checkout with full history. Confirm `origin` is `wenli767/rethink-app` and `upstream` is `https://github.com/celzero/rethink-app.git`. Add the latter with `git remote add upstream https://github.com/celzero/rethink-app.git` only if absent.
2. Select a newer published stable release. Exclude drafts, prereleases, nightly builds and rolling branches. Resolve the tag from upstream, record the full commit and review the release notes. Stop on an unexpected tag change or divergent history. Review urgent upstream fixes separately.
3. In Bash, set `TAG` to that release tag and `BASE` to the full inherited upstream commit in the table. Run the following in the clean checkout. It creates a local candidate only when there is new work. Confirm the printed upstream SHA matches the reviewed commit before using the result.

```bash
(
  set -eu
  test -z "$(git status --porcelain)" || exit 1
  git fetch --no-tags origin refs/heads/main
  fork=$(git rev-parse FETCH_HEAD)
  git fetch --no-tags upstream "refs/tags/${TAG:?set TAG}"
  target=$(git rev-parse 'FETCH_HEAD^{commit}')
  printf 'Fork %s\nUpstream %s\n' "$fork" "$target"
  git merge-base --is-ancestor "${BASE:?set BASE}" "$fork"
  if git merge-base --is-ancestor "$target" "$fork"
  then
    echo "Already included"
    exit 0
  fi
  git merge-base --is-ancestor "$BASE" "$target"
  git switch -c "sync/$TAG" "$fork"
  git merge --no-ff --no-edit "$target"
)
```

4. If a candidate already exists, inspect it and continue there. Never reset a contributor's branch. On conflict, inspect `git status` and the upstream change. Preserve the fork UI and adapt the integration point to the new upstream behavior. Review shared files individually. Avoid blanket conflict resolution. Use `git merge --abort` to abandon an in-progress merge.
5. Review the diff against both parents. Include any compatibility fixes as separate commits. Open a PR into the fork's `main` after reviewing the candidate. Use a merge commit to preserve ancestry when integrating it so later syncs recognize the upstream commit. If the base moves, retest the combined result.

## Checks before accepting

- Inspect upstream changes to Gradle, manifest merging, launcher aliases, generated code, persistence and database migrations, Firestack, service APIs, new entry points and RPN workers. Check that new non-RPN controls are reachable. A clean merge alone proves little.
- Compile the stock F-Droid phone build and the redesigned variant once available. Check TV when shared wiring changes. Until the redesign variant exists, report its checks as pending. Run focused regression tests. Inspect the final APK's identity, version, signature, startup path and permissions. Verify the intended UI actually launches.
- Install over the last good fork build on a test device. Confirm preserved settings and rules, live DNS and logs, real allow/block decisions, WireGuard and proxy routing, and no RPN activation or background work. Use the detailed [functional checks](UI_UX_REDESIGN_PLAN.md#functional-checks). Record any missing evidence.
- Keep the last good build available. On failure, hold the update and fix the candidate. For a regression after merge, revert the affected changes through review, record the affected tag and explicitly track the fix. Reverting a merge retains its ancestry. Do not assume an older APK can read a migrated database.

## Automation to implement

Check stable releases weekly and on demand. Skip included commits and reuse an existing candidate for the same tag. Open a review PR or report the exact conflict, affected paths and candidate SHA. Run the build and tests explicitly on the merged candidate, with no release credentials. Attach a test APK and results for device checks. Keep merge and publication separate from detection.

Validate the built variant and its behavior. The [TV fork's sync script](https://github.com/ezelab/rethink-tv/blob/main/scripts/sync-upstream.sh) checked hard-coded file paths. Its [November 30 run](https://github.com/ezelab/rethink-tv/actions/runs/46426871793) merged successfully and then stopped when those files disappeared. Investigate lost capabilities and intentional upstream moves before changing a check.
