# Copy-paste prompt for the next AI (Kilo, Claude Code, Codex...)

You work on the Android app in GitHub repo Ejthetired14/Dunder. You can push with the owner's git credentials. The tracker is the repo-root `claudefrontend.md` (not `ForClaude/claudefrontend.md`, which is a stale second copy). Read its sections 2 (Rules) and 4 (Task board) first.

Goal: make `main` compile again, then unblock PR #47. Do these in order, keep each step small, and tell the truth in the log about what was and was not compiled.

0. The owner gives you `dunder-t-main-build-fix.zip`. Unzip it to a temp folder; you only need its `ForClaude/patches/` folder and `ForClaude/PROMPT_NEXT_AI.md`.
1. `git checkout main && git pull`, then `git checkout -b claude/t-main-build-fix`, then copy those files into the repo at the same paths (do not overwrite anything else).
2. Apply the tracker update: `git apply --unidiff-zero ForClaude/patches/claudefrontend-2026-11-29.patch`. It sets "Last updated by", adds tasks T-MAIN-BUILD-FIX, T-CATALOG-DEDUPE, T-TRACKER-DEDUPE to the Open table and adds the 2026-11-29 log line.
3. Run `python3 ForClaude/patches/fix_main_build.py` from the repo root. It removes stray edit-tool text (`","oldString">` and `/workspace/...` path fragments) from `AgentRuntime.kt`, `Daos.kt`, `Repository.kt` and `ForClaude/CLAUDE_BACKEND_PLAN.md`, restores the missing `executeApproval` function header, and adds an `else` branch to its `when`. Then `grep -rn oldString app ForClaude` must print nothing.
4. Build: `./gradlew assembleDebug` if you have a JDK 17 and the Android SDK; otherwise push and let the CI job "Build Debug & Release APK" do it. If the compiler reports further errors, fix only what it reports (likely small: unused or shadowed variables are warnings, not errors) and note each one in the log.
5. Commit ("fix: remove stray edit-tool text, restore executeApproval (T-MAIN-BUILD-FIX)"), push the branch, open a PR to main, wait for green CI, merge. Per Rule 6, do not merge on red.
6. When main is green: update branch `kilo/catalog-dedupe-terminal` from main (or rebase it), confirm `grep -c 'id = "terminal"' app/src/main/java/com/agoria/app/core/ConnectorCatalog.kt` prints 1, wait for green CI on PR #47, merge it. Do not touch `OfficeMapData.kt` or other generated files.
7. Update `claudefrontend.md`: set T-MAIN-BUILD-FIX and T-CATALOG-DEDUPE to VERIFIED (CI) with PR numbers and commit hashes, move them to "Done recently", and add one new log line at the top of section 6 (newest first) saying what you ran and the CI run ids. Add one NEW open task for whatever you found next (for example the audit leftovers under T-SCREENS or the T-TEST unit tests).
8. Commit the tracker change, push, and merge to main the same way. Never put tokens, keystores or user data in the repo or in this file. If something is ambiguous, ask the owner instead of guessing.
