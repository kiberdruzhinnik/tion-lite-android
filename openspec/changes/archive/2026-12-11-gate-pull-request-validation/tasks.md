# Tasks

## 1. Calculate application versions

- [x] 1.1 Implement deterministic Gradle version calculation from the latest numeric version tag and first-parent commit distance; when no version tags exist, use the current Gradle `versionName` and the calculator's introduction commit as the baseline, verifying tag, no-tag, multiple-commit, and repeat-build cases with focused tests.
- [x] 1.2 Apply the calculated main version to main builds and append the PR source commit's short hash to the target main version for PR debug builds, verifying expected version names for both build types.

## 2. Configure Kotlin static analysis

- [x] 2.1 Add pinned ktlint and detekt plugins to the version catalog and Gradle configuration, and verify their check tasks are available with `./gradlew tasks`.
- [x] 2.2 Configure ktlint and detekt for the app's Kotlin sources and resolve any findings, verifying `./gradlew ktlintCheck detekt` succeeds.

## 3. Build the ordered pull request workflow

- [x] 3.1 Consolidate pull request validation into one workflow with named sequential steps for ktlint and detekt, JVM unit tests, dependency lock verification, Semgrep, and Trivy; verify a failure at any step prevents subsequent steps from running.
- [x] 3.2 Configure checkout to fetch version tags and sufficient Git history, Java, Gradle caching, permissions, and existing scanner image pins, verifying version calculation and every Gradle and container command have the required environment.
- [x] 3.3 Run the JVM unit test task after static analysis and before security checks, verifying no Android instrumentation or connected test task is invoked.

## 4. Produce the validated APK artifacts

- [x] 4.1 Add PR debug APK assembly and artifact upload after all security checks, verifying the artifact has the target main version plus PR commit hash and uses the expected APK path and retention period.
- [x] 4.2 Apply the calculated main version to signed release APK builds without changing signing configuration, verifying the release artifact carries the expected version.
- [x] 4.3 Retire or repurpose the standalone security and manual debug workflows to avoid duplicate PR checks or builds, verifying the consolidated workflow is the canonical PR validation path.

## 5. Verify end-to-end workflow behavior

- [x] 5.1 Review the final workflow trigger and step order against the pull request validation spec, verifying every PR runs the four stages sequentially and later stages are skipped after a failure.
- [x] 5.2 Verify a successful PR run uploads the versioned debug APK and main builds produce incremented version names without generating version-bump commits.
