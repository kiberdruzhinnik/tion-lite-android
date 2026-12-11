# Proposal

## Why

Pull requests currently receive security checks, but linting, JVM unit tests, and the debug APK build are not part of one ordered PR validation path. Sequential validation provides early feedback, verifies security, and produces a debug APK only after the preceding stages pass. Build versions also need to identify each main commit and distinguish PR builds while preserving the app's current Gradle version as the initial baseline.

## What Changes

- Add ktlint and detekt checks to pull request validation.
- Run JVM unit tests only after both static analysis checks pass.
- Run the existing dependency lock, Semgrep, and Trivy security checks only after JVM unit tests pass.
- Build and upload the debug APK only after security checks pass.
- Keep Android instrumentation tests out of this pipeline.
- Calculate patch versions at build time for main commits from the latest version tag, using the current Gradle `versionName` as the seed when no version tag exists; do not create version-bump commits.
- Give each PR debug build the target main version with a short PR commit hash suffix.

## Capabilities

### New Capabilities

- `pull-request-validation`: Defines ordered quality, test, security, and debug APK checks for pull requests.
- `application-versioning`: Defines main commit versions and unique PR debug version names.

### Modified Capabilities

None.

## Impact

- GitHub Actions workflows under `.github/workflows/`.
- Gradle plugin and task configuration for ktlint and detekt.
- The JVM unit test and debug APK Gradle tasks.
- Main-branch release APK version naming, preserving existing signing behavior.
- Gradle build version calculation from Git tags, commit history, and the PR commit hash.
- Security scanning remains based on the existing dependency lock verification, Semgrep, and Trivy checks.
