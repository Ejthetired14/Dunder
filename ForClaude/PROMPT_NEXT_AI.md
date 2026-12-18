# Copy-paste prompt for the next AI (Kilo, Claude Code, Codex...)

You work on the Android app in GitHub repo Ejthetired14/Dunder and can push with the owner's git credentials. The owner explicitly authorises pushing directly to `main` for this task. The tracker is the repo-root `claudefrontend.md` (NOT `ForClaude/claudefrontend.md`, a one-line pointer). Read its sections 1b, 2 (Rules) and 4 first. Tell the truth in the log: what was compiled, what ran on a phone, what was guessed. Never commit tokens, keystores or user data. If something is ambiguous, ask the owner.

The owner gives you `dunder-t-a11y-field-slider-fix.zip` (paths are from the repo root; it was made against main @845146a). It holds 3 files: `claudefrontend.md`, `app/src/main/java/com/agoria/app/ui/office/world/PixelUi.kt`, `ForClaude/PROMPT_NEXT_AI.md`.

1. `git checkout main && git pull`. For each of the 3 files run `git diff 845146a HEAD -- <path>`. If a file changed since, merge by hand; do not overwrite it.
2. Unzip over the repo. `git diff --stat` must show only those 3 files.
3. Check `PixelUi.kt`: `PixelTextField` uses `.semantics { if (label != null) contentDescription = label }` (no `clearAndSetSemantics`, no `onClick`); `PixelSlider` sets `progressBarRangeInfo` and `setProgress`; imports `ProgressBarRangeInfo`, `progressBarRangeInfo`, `semantics`, `setProgress` exist.
4. Build: `./gradlew testDebugUnitTest assembleDebug` if you have JDK 17 + Android SDK, otherwise rely on CI. The code was NOT compiled. Compile suspects: `ProgressBarRangeInfo(current =, range =, steps =)` named args, the `setProgress { target -> ... }` lambda, `value`/`steps` used inside the semantics lambda. Fix only what the compiler reports and log each fix.
5. Commit ("fix(a11y): PixelTextField keeps focus/edit semantics, PixelSlider exposes range + setProgress (T-A11Y-FIELD-SLIDER-FIX); tracker audit"), push to `main`, and watch both "Build Debug & Release APK" runs. If red, fix forward at once or revert the commit. Never leave main red.
6. When green: in `claudefrontend.md` set T-A11Y-FIELD-SLIDER-FIX to VERIFIED (CI) with commit hash and run ids, move it to "Done recently", and add one log line at the TOP of section 7 (newest first). Commit and push.
7. Then do ONE more task: T-PIXELTABS-DEDUPE (one public `PixelTabs` + `PixelCheckbox` in `PixelUi.kt`, delete the three private copies, no visual change, `PixelRuleGuardTest` stays green). Same loop: CI green, VERIFIED, log line, and add one NEW open task you discovered.
8. Do not delete files (T-REPO-TIDY needs the owner's OK). Do not hand-edit generated files (Rule 2). Phone checks stay unticked until someone sees them on the TECNO Spark 20C.
