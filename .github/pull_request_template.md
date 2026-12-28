> Before submitting, please read [CONTRIBUTING.md](https://github.com/bikram-agarwal/FilePipe/blob/main/docs/CONTRIBUTING.md).

## Target branch

This repository keeps `main` plus at most one active feature branch at a time.

- If a feature branch other than `main` exists, target it.
- Target `main` only when it is the only branch.

## What this changes

<!-- Describe what changed and why it is needed. Link any related issue(s). -->

## Testing

<!-- How did you verify it? (device/emulator, unit tests, themes/layouts/flavors tested, screenshots/recordings for UI changes) -->

## Checklist

- [ ] I have read and agree to [CONTRIBUTING.md](https://github.com/bikram-agarwal/FilePipe/blob/main/docs/CONTRIBUTING.md) (including the project governance section).
- [ ] All user-facing strings are in `app/src/main/res/values/strings.xml` (no hardcoded UI strings).
- [ ] UI changes follow Material 3 Expressive guidelines (and icon subset fonts were rebuilt via `python font_subset/build_icon_font.py` if new Material Symbols were added).
- [ ] `:app:ktlintCheck`, `:app:detekt`, and unit tests (`:app:testGithubDebugUnitTest`, `:app:testPlaystoreDebugUnitTest`) pass locally.
- [ ] All distribution flavors (`github`, `playstore`, `fdroid`, `offline`) compile cleanly.
