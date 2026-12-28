# Contributing to FilePipe

Thanks for your interest in FilePipe. Before opening an issue or pull request, please read the guidelines and governance expectations below so we're on the same page from the start.

For user documentation and troubleshooting details, see [Help & FAQ](/docs/HELP.md), [Folder Access Errors](/docs/FOLDER_ACCESS_ERRORS.md), and [Flavor Differences](/docs/FLAVOR_DIFFERENCES.md).

---

## Ways to contribute

### Reporting bugs
1. Search existing issues first to make sure the problem hasn't already been reported.
2. Confirm you are on the latest FilePipe release and check [Help & FAQ](/docs/HELP.md) and [Folder Access Errors](/docs/FOLDER_ACCESS_ERRORS.md) for expected behavior.
3. Open a new issue using the **Bug Report** template and fill in every required field (including device, OS, display/font size, and app version).
4. **Attach FilePipe logs:** Open FilePipe → **Settings** → scroll to the bottom → tap the 🐞 bug icon at the top-right of the **About** section → save the file, then attach it to the issue. Bug reports without logs will be closed without further notice.

### Requesting features
- Search existing issues first, then open a new issue using the **Feature Request** template.
- For large features or architectural changes, open an issue first to align on the design before investing significant implementation effort.

---

## Target branch & pull requests

FilePipe keeps `main` plus **at most one active feature branch** at a time:

- If a feature branch other than `main` exists, **branch off it and target it** in your PR.
- Target `main` **only** when it is the only branch in the repository.

General PR guidelines:
- Fork the repository and create a focused branch for each change (avoid bundling unrelated changes into one PR).
- Fill out the [PR template](/.github/pull_request_template.md) clearly explaining **what changed**, **why**, and **how you tested it** (including any affected flavors, layouts, or themes).
- Include screenshots or screen recordings for UI changes when helpful.

---

## Development setup

### Prerequisites
- **Java:** JDK 21 (configured via Gradle JVM toolchain)
- **Kotlin:** 2.5.0 (managed by [`gradle/libs.versions.toml`](/gradle/libs.versions.toml))
- **Android SDK:** `compileSdk` 37 (minor 2), `minSdk` 31, `targetSdk` 37
- **Android Studio** (or the bundled Gradle wrapper `./gradlew` / `.\gradlew.bat`)

### Product flavors & running locally

FilePipe ships four distribution flavors (`github`, `fdroid`, `offline`, and `playstore`) — see [Flavor Differences](/docs/FLAVOR_DIFFERENCES.md) for what each enables.

```bash
# Install debug build (GitHub flavor)
./gradlew :app:installGithubDebug

# Install R8-minified dev release build (recommended for testing real-world performance)
./gradlew :app:installGithubDevRelease

# Other flavors
./gradlew :app:installFdroidDebug
./gradlew :app:installOfflineDebug
./gradlew :app:installPlaystoreDebug
```

*(On Windows, use `.\gradlew.bat` instead of `./gradlew`.)*

---

## Code conventions

- **Follow Material 3 Expressive (M3E):** All UI elements and transitions must follow Material 3 Expressive guidelines, using FilePipe's shared components (`FilePipe*`) and M3E motion specs (`MaterialTheme.motionScheme` + `reducedMotionAwareSpec`) rather than custom hand-rolled animations.
- **No hardcoded UI strings:** Put all user-facing text in [`app/src/main/res/values/strings.xml`](/app/src/main/res/values/strings.xml) and reference it via `stringResource()` / `getString()`.
- **Format & lint cleanly:** Keep diffs focused — avoid reformatting unrelated files. Run `./gradlew :app:ktlintFormat` to match project formatting.
- **Bundled Material Symbols subset fonts:** FilePipe renders icons through `FilePipeMaterialRoundedSymbol` backed by subsetted TTF fonts in `app/src/main/res/font/`. If you introduce a new Material Symbol ligature name, rebuild the subsets with `python font_subset/build_icon_font.py` (see [`font_subset/AGENT_ADD_ICON.md`](/font_subset/AGENT_ADD_ICON.md)).
- **Keep FOSS & offline flavors clean:** Do not introduce proprietary dependencies into `main`, `fdroid`, or `offline` source sets, and ensure changes compile across all flavors.
- **Room database changes:** If you modify Room entities or database schemas, provide a migration and keep the exported schema JSON under `app/schemas/` up to date.
- **File operations safety:** FilePipe moves and copies user files on a schedule — keep SAF/Storage operations defensive, avoid data loss on partial failures, and cover edge cases with unit tests.

---

## Before submitting a PR

Run these checks locally and make sure everything passes:

```bash
# Formatting and static analysis
./gradlew :app:ktlintCheck :app:detekt

# Unit tests
./gradlew :app:testGithubDebugUnitTest :app:testPlaystoreDebugUnitTest

# Android lint
./gradlew :app:lintGithubDebug :app:lintVitalGithubDevRelease

# Verify all flavors compile
./gradlew :app:compileGithubDebugKotlin :app:compilePlaystoreDebugKotlin :app:compileFdroidDebugKotlin :app:compileOfflineDebugKotlin
```

*(On Windows, use `.\gradlew.bat` instead of `./gradlew`.)*

- Add or update unit tests in [`app/src/test/`](/app/src/test/) for bug fixes and new behavior where practical.

---

## Project governance & maintainer authority

FilePipe is a personally maintained open-source project. Contributions are welcome and appreciated, but the project's direction, development, and final decisions remain under the maintainer's authority.

By participating in this repository, including opening issues or submitting pull requests, you acknowledge and agree to the following:

- **Maintainer authority:** The maintainer retains sole and final decision-making authority over the project's direction, features, design, UX, architecture, implementation, and maintenance. Contributions do not grant ownership, co-maintainer status, or special decision-making privileges.
- **Contributor recognition:** Contributors whose pull requests are accepted and merged will be generally credited by their GitHub username in the relevant release notes or changelog. Recognition for feature suggestions, discussions, reviews, and unmerged PRs is at the maintainer's discretion, except where attribution is required by the applicable license.
- **Independent implementations:** Proposing a feature or submitting a PR does not grant exclusive rights over the underlying idea, functionality, or design direction. The maintainer may decline a proposed implementation and independently develop the same or similar functionality using a different approach. This does not constitute acceptance of the rejected PR or automatically entitle the proposer to implementation credit, compensation, or approval rights. Any use of contributor-authored code remains subject to applicable copyright and licensing obligations.
- **Voluntary contributions:** Contributions are voluntary and unpaid. Submitting an issue, pull request, translation, or other contribution does not create an entitlement to compensation or reimbursement.
- **Contribution acceptance:** Submitting a PR, addressing review feedback, or implementing requested changes does not guarantee acceptance. The maintainer may decline or close contributions based on project direction, scope, design, implementation, maintenance costs, or other priorities.
- **Ongoing maintenance of merged contributions:** Review approval and acceptance do not constitute permanent design or architectural commitments. The maintainer may subsequently modify, refactor, redesign, replace, or remove any merged contribution without requiring the original contributor's approval. Contributors cannot demand the removal or reversal of merged contributions due to later disagreements, subject to applicable licensing obligations.
- **Constructive collaboration:** Technical discussions, alternative proposals, and respectful disagreements are welcome. Contributors are expected to respect final maintainer decisions. Hostile behavior, personal accusations, and repeated demands to revisit settled decisions are not acceptable.
- **Discuss significant changes first:** Before investing significant effort in new features, redesigns, or architectural changes, contributors are encouraged to open an issue and discuss the proposal. Prior discussion does not guarantee acceptance or prevent future changes.
- **Forking:** FilePipe is licensed under GPL-3.0. Anyone who prefers a different direction, design, or implementation is welcome to fork the project and develop it independently, subject to the terms of the license.

---

## License

FilePipe is licensed under the [GNU General Public License v3.0](/LICENSE). By contributing, you agree that your contributions will be licensed under the same license.
