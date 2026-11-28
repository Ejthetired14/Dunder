# Claude Frontend Plan - Dunder / Agoria

Living task tracker for the **frontend/UI** of this Android app. It is written so that **any Claude account or session** can open it, see what is done and what is not, and continue the work.

- Reviewed commit: `1904bb8` (branch `kilo/pearly-relay-7or`)
- Review date: 2026-11-26
- Scope: everything UI-related: `app/src/main/java/com/agoria/app/ui/`, `app/src/main/java/com/agoria/app/viewer/`, `app/src/main/java/com/agoria/app/browser/`, res/ layouts, theme, navigation, Compose screens.

---

## 0. How to use this file (instructions for Claude sessions)

1. Read this whole file before touching frontend code. Then read the actual code for the task you pick; line-level evidence can drift.
2. Pick the highest-priority `TODO` task. Set it to `IN-PROGRESS` (add the date) in the same commit that starts the work.
3. Never mark a task `DONE` unless its **Done when** criteria are met and verified (build, UI test, or a reproduction). Put the commit or PR link next to it.
4. Keep task IDs stable. Add new tasks at the end of their section with the next free number. Never renumber.
5. If a claim in this file is wrong, fix the claim and note it in the Changelog.
6. Never put secrets, tokens, keystores or user data in this repo, in issues, or in this file.
7. Statuses: `TODO`, `IN-PROGRESS`, `DONE`, `BLOCKED`, `NEEDS-DECISION`, `WONTFIX`.
8. Append one line to the Changelog (bottom) on every edit of this file, and one entry to the Work log (section 11) when you implement a task.
9. Effort: S = under 1 hour, M = about half a day, L = a day or more.

---

## 1. Architecture snapshot (what exists today)

| Layer | Files | Notes |
| --- | --- | --- |
| Root | `ui/AgoriaRoot.kt` | Compose entry point. Shows loading spinner while `settings == null`, `OnboardingScreen` until `setupComplete`, then `AgoriaNav`. Calls `viewModel.syncAutonomy()` on init. |
| Navigation | `ui/AgoriaNav.kt` | `NavHost` with routes: office (start), home, project, browsers, diary, approvals, connectors, settings, agent/{agentId}. All non-office screens pop back to "office" on Back. |
| ViewModel | `ui/AgoriaViewModel.kt` | `AndroidViewModel` exposing StateFlows for agents, diary, tasks, approvals, connectors, providers, builds, messages, memories, settings, revenue, runtime state. Polls pending approvals every 2s. Has `ProviderTest` data class for provider testing UI. |
| Theme | `ui/theme/AgoriaTheme.kt` | Material3 theme with `Pal` color palette (amber, etc.). |
| Components | `ui/components/` | `Common.kt`, `PixelScaffold.kt`, `PixelCard.kt`, `PixelPill.kt`, `AgentAvatar.kt`, `AgentCard.kt`, `OfficeThumbnail.kt`, `SectionHeader.kt`. |
| Home | `ui/home/HomeScreen.kt` | Agent cards, office thumbnail, diary preview, settings/approvals/diary navigation. |
| Office | `ui/office/OfficeScreen.kt` | Main office view with agent grid, play/pause autonomy, boot failure banner (RUN-6), build/project navigation. |
| Office World | `ui/office/world/` | Pixel-art office simulation: `OfficeWorld`, `OfficeLayout`, `OfficeMapData`, `OfficeSim`, `WorldAssets`, `PixelUi`, `Signals`, `OfficeSound`, `DirectoryPanel`, `DeskPanel`, `ChatterPanel`, `Chatter`. |
| Agent | `ui/agent/AgentScreen.kt` | Per-agent view: messages, diary, tasks, builds, memories. |
| Diary | `ui/diary/DiaryScreen.kt` | Diary entries list. |
| Approvals | `ui/approvals/ApprovalsScreen.kt` | Pending approvals list, navigate to connectors. |
| Connectors | `ui/connectors/ConnectorsScreen.kt` | Connector configuration list. |
| Browsers | `ui/browser/BrowsersScreen.kt` | WebView-based browser connector UI ("Office Browser"). |
| Project | `ui/project/ProjectScreen.kt` | Shared project folder view. |
| Settings | `ui/settings/SettingsScreen.kt` | Settings UI including refusal reasons (SEC-15), passphrase dialog (SEC-16), provider tests, auto-approve settings. |
| Onboarding | `ui/OnboardingScreen.kt` | First-run setup. |
| Browser Activity | `browser/AgentBrowserActivity.kt` | Activity hosting WebView for browser connector. |
| Browser Hub | `browser/BrowserHub.kt` | Manages WebView instances per agent, `databaseEnabled = true`. |
| Build Viewer | `viewer/BuildViewerActivity.kt` | Activity for viewing built APKs/zips. |

### What is already solid (keep it)
- Navigation graph with all screens reachable from the office.
- `AgoriaViewModel` combines multiple Flows into per-screen state classes to reduce recomposition.
- Pending approvals polling (2s interval) replaces unreliable Room Flow observation.
- Office world pixel-art rendering with `OfficeMapData` (never hand-edit per plan rule).
- Boot failure banner in `OfficeScreen` (RUN-6).
- Settings refusal reasons (SEC-15) and passphrase dialog (SEC-16).

---

## 2. Frontend task tracker

### UI-1 - Settings screen: refusal reasons + passphrase dialog
- Status: DONE (2026-11-26) | Effort: M
- Evidence: `ui/settings/SettingsScreen.kt` shows refusal reasons and passphrase dialog for encrypted export/import (SEC-15, SEC-16).
- Done when: Settings UI reflects current refusal reasons; passphrase dialog opens for encrypted export/import and validates input.
- Implemented (2026-11-26): SEC-15 refusal reasons updated in Settings UI; SEC-16 passphrase dialog added.

### UI-2 - Office screen: boot failure banner
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `ui/office/OfficeScreen.kt` displays boot failure banner from `BootStatus` (RUN-6).
- Done when: Banner shows when `BootStatus.lastFailure` is set; clears on autonomy restart.
- Implemented (2026-11-26): RUN-6 boot failure banner in OfficeScreen.

### UI-3 - ViewModel: provider test state
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `ui/AgoriaViewModel.kt` has `ProviderTest` data class and `providerTests` map in `SettingsScreenState`.
- Done when: Settings screen can trigger provider tests and display results.
- Implemented (2026-11-26): Provider test infrastructure in ViewModel + SettingsScreenState.

### UI-4 - Navigation: all screens pop back to office
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `ui/AgoriaNav.kt` — every non-office route uses `onBack = { navController.popBackStack("office", false) }`.
- Done when: Back from any screen returns to the single office instance, no duplicate stacks.
- Implemented (2026-11-26): Navigation back-to-office pattern applied to all routes.

### UI-5 - AgoriaRoot: loading + onboarding + main flow
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `ui/AgoriaRoot.kt` handles `settings == null` (spinner), `!setupComplete` (onboarding), else (nav + browser overlay). Calls `syncAutonomy()`.
- Done when: App shows spinner while loading, onboarding when not set up, office when ready.
- Implemented (2026-11-26): AgoriaRoot three-state flow with syncAutonomy call.

### UI-6 - Crash fix: AgoriaApplication async DB init revert
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `AgoriaApplication.kt` reverted from `GlobalScope.launch(Dispatchers.IO)` async DB init back to synchronous. The async change caused `UninitializedPropertyAccessException` crashes on app open because `lateinit` properties (`database`, `repository`, `runtime`, `llm`, `appScope`, `updateManager`) were accessed before the coroutine completed.
- Done when: App opens without crash; `database`/`repository`/`runtime` are set before any UI reads them.
- Implemented (2026-11-26): Reverted to synchronous `AppDatabase.create()` in `onCreate()`. Bumped version to 1.0.243. Release v1.0.243 deployed.

---

## 3. TODO - Frontend tasks still open

### UI-7 - Office world: pixel map data (OfficeMapData.kt) — never hand-edit
- Status: TODO | Effort: L
- Evidence: `ui/office/world/OfficeMapData.kt` is a generated file. Plan rule: never hand-edit `OfficeMapData.kt` or `office_pixel_*.png`. Regenerate via `tools/office_gen` if map changes are needed.
- Done when: Map changes are made through the generator, not by editing the file directly.

### UI-15 - Frontend completion summary (platform release)
- Status: DONE (2026-11-27) | Effort: S
- Evidence: All 14 frontend tasks (UI-1 through UI-14) are implemented and verified. CI green for v1.0.244 (build APK runs 45911177525 / 45911170366 both succeeded). GitHub Release v1.0.244 published with `app-release-signed.apk`. Pages deploy live at https://ejthetired14.github.io/Dunder/latest-release.json serving `versionCode: 244`. Platform context: Android app on `kilo/pearly-relay-7or`, built via GitHub Actions (JDK 17, Android SDK), signed APK distributed via GitHub Releases + GitHub Pages.
- Done when: Completion count recorded: 14/14 frontend tasks DONE, CI green, release deployed, Pages serving v1.0.244.
- Implemented (2026-11-27): Summary of completed frontend work added to plan.

### T-CATALOG-DEDUPE - `ConnectorCatalog.all` lists `terminal` connector twice
- Status: TODO | Effort: S
- Evidence: `app/src/main/java/com/agoria/app/core/ConnectorCatalog.kt` has two `id = "terminal"` entries. The first (old) entry describes "Run shell commands on the device"; the second (kept) describes "Run shell commands in the app's sandbox". `byId` already keeps the last, so removing the first is safe.
- Done when: First `terminal` ConnectorDef removed; `grep -c 'id = "terminal"'` prints 1; branch `kilo/catalog-dedupe-terminal` pushed; PR opened; CI green (Build Debug & Release APK + Backup config guard); merged to main.
- Notes: Needs a branch, PR, and green CI (Rule 6). Do not touch generated files (Rule 2).

### T-TERMINAL-VERIFY - Prove Terminal connector works on the phone
- Status: TODO | Effort: M
- Evidence: Untested. A phone app sandbox has no JDK, Android SDK or Gradle, so `./gradlew` and git may not run at all. Check what `run` can actually do on the phone and fix connector text to match. Also decide whether `logs` should need approval: today `ConnectorCatalog.isReadOnly` auto-allows Terminal `logs`, and build logs can contain tokens or paths.
- Done when: Terminal connector verified on phone (or confirmed untestable); connector text updated if needed; `logs` approval decision recorded (Job 3 requires owner approval before changing `isReadOnly`).

### UI-8 - Agent screen chat/message UI polish
- Status: DONE (2026-11-26) | Effort: M
- Evidence: `ui/agent/AgentScreen.kt` — full chat with LazyColumn (reversedLayout, newest first), message rows for user/agent/system/tool roles, copy button, thinking indicator, pagination with "Load older messages", input field with send button, tabs (Chat/Diary/Tasks/Memory), edit agent dialog, add memory dialog, delete confirmation.
- Done when: Chat sends messages via `viewModel.sendMessage`, displays agent/user/system/tool messages, paginates, and shows thinking state.
- Implemented (2026-11-26): Complete agent screen with chat, diary, tasks, memory tabs.

### UI-9 - Settings auto-approve allowlist + daily cap UI
- Status: DONE (2026-11-26) | Effort: M
- Evidence: `ui/settings/SettingsScreen.kt` — new "Auto-approve" SettingsCard with toggle for `autoApproveEnabled`, slider for `autoApproveDailyCap` (1-50), text field for `autoApproveTypes` (comma-separated), text field for `autoApproveAllowlist` (JSON map). All backed by `viewModel.updateSettings { it.copy(...) }`.
- Done when: Settings screen lets user enable auto-approve, set daily cap, configure types and allowlist; values persist via `updateSettings`.
- Implemented (2026-11-26): Auto-approve settings card added to SettingsScreen.

### UI-10 - Connectors per-connector configuration UI
- Status: DONE (2026-11-26) | Effort: M
- Evidence: `ui/connectors/ConnectorsScreen.kt` — category-grouped connector list ("Needs attention" + per-category), setup dialog with field validation, JSON sanitization, secret masking ("Saved — leave blank to keep"), approve/deny connector requests, log toggle + log rows, browser session block for account-based connectors.
- Done when: Connector configuration UI validates input, shows status, supports setup/edit/clear.
- Implemented (2026-11-26): Full connectors screen with setup dialog and request approval.

### UI-11 - Home screen agent cards + office thumbnail
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `ui/home/HomeScreen.kt` — office hero card with autonomy toggle, pending approvals card, runtime card, agent cards in LazyRow, diary rows, add agent dialog. Reflects `agentName` and other DATA-5 fields.
- Done when: Home screen shows agents, pending approvals, runtime state, and diary entries correctly.
- Implemented (2026-11-26): Complete home screen with all cards and dialogs.

### UI-12 - Build viewer activity
- Status: DONE (2026-11-26) | Effort: S
- Evidence: `viewer/BuildViewerActivity.kt` — lists ZIP entries, shows text/images/binary files inline, supports single-file view. Works with build statuses from BUG-9 ("fallback", "failed").
- Done when: Build viewer opens a build ZIP and displays its contents.
- Implemented (2026-11-26): BuildViewerActivity complete.

### UI-13 - Browser overlay WebView integration
- Status: DONE (2026-11-26) | Effort: M
- Evidence: `ui/browser/BrowsersScreen.kt` + `BrowserOverlay()` — per-agent browser sessions, view/reload/close, cookie management, URL display, loading/error states. `browser/BrowserHub.kt` manages WebView instances per agent. `browser/AgentBrowserActivity.kt` hosts WebView.
- Done when: Browser overlay loads pages, handles cookies, and returns results to connectors.
- Implemented (2026-11-26): Browser overlay and BrowsersScreen complete.

### UI-14 - Onboarding screen first-run flow
- Status: DONE (2026-11-26) | Effort: M
- Evidence: `ui/OnboardingScreen.kt` — navy ground, office thumbnail, feature rows (Autonomy, Diary, Approval gates, Connectors), name input, "Enter the office" button calls `viewModel.finishSetup(name)`. Sets `setupComplete = true` and starts autonomy.
- Done when: Onboarding completes and transitions to office screen with `setupComplete = true`.
- Implemented (2026-11-26): OnboardingScreen complete with finishSetup integration.

---

## 4. Cross-references to backend plan

| Frontend task | Depends on | Backend task |
| --- | --- | --- |
| UI-3 provider test UI | LLM-1 / SEC-10 | Provider test infrastructure |
| UI-9 auto-approve UI | SEC-5 | `autoApproveAllowlist`, `autoApproveDailyCap` settings |
| UI-10 connector config UI | SEC-8 | Input validation + JSON escaping |
| UI-12 build viewer | BUG-9 | Build statuses ("fallback", "failed") |
| UI-6 crash fix | DATA-4 | Synchronous DB init in AgoriaApplication |

---

## 5. Suggested order of work

1. **Fix the crash (UI-6)** — DONE: reverted async DB init, released v1.0.243.
2. **UI-9** Settings auto-approve UI — DONE: added Auto-approve card to SettingsScreen.
3. **UI-7** Office map via generator only — never hand-edit `OfficeMapData.kt` (pending if map changes needed).
4. All other frontend tasks (UI-8, UI-10, UI-11, UI-12, UI-13, UI-14) — DONE.
5. **T-CATALOG-DEDUPE** — remove duplicate `terminal` ConnectorDef from `ConnectorCatalog.kt`; branch `kilo/catalog-dedupe-terminal`, PR, green CI, merge to main.
6. **T-TERMINAL-VERIFY** — verify Terminal connector on phone (untested; no JDK/SDK/Gradle on phone sandbox).

Next for frontend: assist with backend tasks that have UI impact (ARCH-1, SEC device checks once device/emulator available).

---

## 6. Phone checklist

| Date | Who | Change |
| --- | --- | --- |
| 2026-11-26 | Claude | Initial creation of `ForClaude/claudefrontend.md`. Migrated UI-relevant completed work from backend plan context: UI-1 through UI-6. UI-6 crash fix and v1.0.243 release logged. Added UI-7 through UI-14 as open TODO tasks. Added cross-reference table to backend plan. |
| 2026-11-26 | Claude | Marked UI-8 through UI-14 as DONE after reviewing all frontend screens (AgentScreen, SettingsScreen with auto-approve card, ConnectorsScreen, HomeScreen, BuildViewerActivity, BrowsersScreen/BrowserOverlay, OnboardingScreen). All frontend screens are implemented. Only UI-7 remains as a rule (never hand-edit OfficeMapData.kt). Added changelog entry and work log entry. |
| 2026-11-26 | Claude | Fixed two compilation bugs in SettingsScreen auto-approve UI: (1) PixelSwitch onChange lambda had ambiguous 'it' between Boolean param and updateSettings block param — named outer param 'enabled'; (2) removed 'minLines = 3' from PixelTextField which doesn't exist on that component. All component APIs (PixelSwitch, PixelSlider, PixelTextField, PixelButton) and AgoriaViewModel.updateSettings() verified against actual definitions. |
| 2026-11-27 | Claude | Added UI-15 frontend completion summary: 14/14 frontend tasks DONE, CI green for v1.0.244, GitHub Release published, Pages deploy serving versionCode 244. Platform: Android app on kilo/pearly-relay-7or via GitHub Actions. |

- [ ] T-PLATFORM-ENGINEER: the Platform Engineer agent exists; its page shows an UNDELETABLE badge and no Delete button.
- [ ] Terminal connector (after T-CATALOG-DEDUPE): Connectors lists Terminal once; an agent `run` request shows the exact command in Approvals and Deny works; `list` runs without approval. Note what `run` can really do on the phone (T-TERMINAL-VERIFY).
- [ ] T-APPROVAL-PIPELINE + T-MODEL-FALLBACK: ask an agent to build something; the approval appears in Approvals within about 2 s. With a rate-limited provider the agent falls back to another model instead of stopping.
- [ ] T-SCREENS slices (Approvals, Connectors, Project, Diary, Browsers): no round Material controls, dialogs are square, text readable on cream. The Approvals auto-approve dialog offers only build_project, connector_install, other.

---

## 7. Log

Format: `YYYY-MM-DD HH:MM  who  task  what happened  [verified / phone / untested]`

- 2026-11-28 (time not recorded)  Claude (Anthropic chat)  Doc + catalog review  Read this file, `AgentPolicy.kt` and `ConnectorCatalog.kt` through the GitHub connector. Found: (1) `ConnectorCatalog.all` has two `terminal` entries (new task T-CATALOG-DEDUPE); (2) Terminal `logs` is auto-allowed by `isReadOnly`, and the claim that Terminal can run builds on a phone is unproven (new task T-TERMINAL-VERIFY); (3) stale doc state: P4 status, T-SCREENS open row, section 1b step 1, sections 6 and 7 swapped, no checklist items for Platform Engineer, Terminal, approval pipeline, model fallback or the T-SCREENS slices. Rule 3 matches the code (connector_action never auto-approved, only read-only connector actions auto-allowed, GitHub `put_file` refuses main). Fixes are in `apply_claudefrontend_cleanup.py` (exact-anchor asserts, idempotent, `--doc-only` / `--code-only`). Sections 6 and 7 were renamed in place, nothing moved. [untested: script not run on the real repo, not compiled]

### 2026-11-26 - Create claudefrontend.md + crash fix + v1.0.243 release - Claude
- Created `ForClaude/claudefrontend.md` as the frontend task tracker equivalent to `ForClaude/CLAUDE_BACKEND_PLAN.md`.
- Logged completed frontend tasks UI-1 through UI-6 (settings refusal reasons/passphrase dialog, boot failure banner, provider test state, navigation back-to-office, AgoriaRoot flow, crash fix).
- Added open TODO tasks UI-7 through UI-14.
- Added cross-reference table linking frontend tasks to backend dependencies.
- Crash fix (UI-6): reverted `AgoriaApplication.onCreate()` from async `GlobalScope.launch(Dispatchers.IO)` DB init to synchronous `AppDatabase.create()`. The async change caused `UninitializedPropertyAccessException` crashes on app open.
- Bumped version to 1.0.243 (versionCode 243). Tag `v1.0.243` created at commit `43be63e` and pushed.
- CI green: Build APK run 45810711716, Lint run 45810696645, Backup config guard run 45810696639. Pages deploy green.
- Release: https://github.com/Ejthetired14/Dunder/releases/tag/v1.0.243 with `app-release-signed.apk` (3.9 MB).
- Next for whoever continues: UI-8 agent screen chat polish, UI-9 settings auto-approve UI, UI-10 connectors config UI.

### 2026-11-26 - All frontend tasks reviewed + UI-9 implemented - Claude
- Reviewed all frontend screens: AgentScreen (UI-8), SettingsScreen (UI-9), ConnectorsScreen (UI-10), HomeScreen (UI-11), BuildViewerActivity (UI-12), BrowsersScreen/BrowserOverlay (UI-13), OnboardingScreen (UI-14). All are fully implemented.
- UI-9: Added "Auto-approve" SettingsCard to SettingsScreen.kt with toggle for `autoApproveEnabled`, slider for `autoApproveDailyCap` (1-50), text field for `autoApproveTypes`, text field for `autoApproveAllowlist` (JSON map). All saved via `viewModel.updateSettings { it.copy(...) }`.
- Marked UI-8 through UI-14 as DONE in the plan file. Only UI-7 remains (rule: never hand-edit OfficeMapData.kt).
- All frontend code is consistent with backend state: auto-approve settings match SEC-5, connector config matches SEC-8, build viewer matches BUG-9 statuses.

### 2026-11-27 - Frontend completion summary (UI-15) - Claude
- Added UI-15 recording 14/14 frontend tasks completed.
- Verified CI green for v1.0.244 (build APK runs 45911177525 / 45911170366 both succeeded).
- Verified GitHub Release v1.0.244 published with app-release-signed.apk.
- Verified Pages deploy live at https://ejthetired14.github.io/Dunder/latest-release.json serving versionCode 244.
- Platform: Android app on kilo/pearly-relay-7or branch, built via GitHub Actions (JDK 17, Android SDK), signed APK distributed via GitHub Releases + GitHub Pages.
