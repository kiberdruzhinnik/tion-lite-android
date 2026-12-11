# Design

## Context

See proposal.md - Why. The app currently declares `versionName = "0.1.0"` and has no Git version tags. A main-branch workflow builds a signed release APK; the debug APK workflow is currently manual. The PR security workflow performs dependency lock verification followed by Semgrep and Trivy, and Gradle has both JVM and Android instrumentation tests. Only the JVM tests belong in PR validation.

## Goals / Non-Goals

**Goals:**
- Make one pull request workflow expose the requested validation sequence.
- Stop later checks when an earlier check fails.
- Produce an uploaded debug APK only after all checks pass.
- Give main and PR builds reproducible version names without creating version-bump commits.

**Non-Goals:**
- Running Android instrumentation tests or starting an emulator.
- Changing release signing credentials or configuration.
- Configuring repository branch protection rules.
- Changing the app's package identity or release signing configuration.

## Decisions

- Use one pull-request-triggered workflow with a single job and ordered steps. GitHub Actions stops subsequent steps after a failed step by default, which enforces the requested sequence without duplicate checkout, Java, and Gradle setup across jobs. Separate jobs linked with `needs` were considered; they provide distinct job statuses but repeat setup and add orchestration without changing the required order.
- Add ktlint and detekt Gradle plugin configuration and run their checks first. Pin plugin versions in the project's existing version catalog to keep tool versions reproducible alongside other Gradle plugins.
- Run the JVM unit test Gradle task after both static analysis tasks complete successfully. Do not invoke connected or instrumentation test tasks.
- Preserve the existing dependency lock verification, Semgrep, and Trivy checks as the security stage, after unit tests. Configure Java before Gradle commands so the dependency lock check does not rely on runner-preinstalled Java.
- Run the debug assemble task after security checks and upload the resulting APK with the existing artifact retention convention. Remove or adjust the manual-only debug workflow so PRs have one canonical debug build path and do not build the same artifact twice.
- Keep scanner container versions and digest pinning consistent with the current security workflow.
- Calculate versions in Gradle at build time so the same Git revision produces the same version without modifying tracked version files.
- For main builds, use the latest reachable version tag as the anchor. A `MAJOR.MINOR` tag has an implicit patch of zero; each first-parent main commit after the tag increments the patch once. A build on the tag itself uses the tag version.
- When no version tag exists, use the current Gradle `versionName` (`0.1.0`) as the baseline and the first-parent commit that introduces the versioning calculator as the history anchor. The first main build using the calculator receives the next patch version, and each following main commit increments it once.
- For a PR build, calculate the version at the target main SHA and append the abbreviated hash of the PR source commit. This keeps PR builds tied to the main version they target while making each build identifiable.
- Fetch tags and sufficient Git history in CI so version calculation is not based on a shallow checkout. Avoid writing version changes back to the repository; this avoids recursive main pushes and preserves deterministic builds.
- Use the calculated main version for main-branch release builds and the suffixed version for PR debug builds.

## Risks / Trade-offs

- [A scanner or Gradle task can fail before later checks run] -> This is the intended fail-fast behavior; the failed step identifies the blocking stage.
- [A single job presents one aggregate status instead of separate required-check names] -> Keep step names explicit so the Actions log identifies each stage. Branch protection setup is outside this change.
- [ktlint or detekt defaults may surface existing findings] -> Add the tools and establish the project's configuration before enforcing their check tasks; resolve baseline findings as part of implementation if necessary.
- [Shallow or incomplete Git history can yield incorrect versions] -> Fetch tags and the required first-parent history explicitly in CI, and verify the same revision yields the same version locally and in Actions.
- [Malformed version tags can make calculation ambiguous] -> Recognize only numeric `MAJOR.MINOR` or `MAJOR.MINOR.PATCH` tags as version anchors and report a clear error when a candidate version tag cannot be parsed.

## Migration Plan

Update the Gradle version calculator and CI workflows together. Then consolidate PR checks and debug APK upload, removing or repurposing the standalone security and manual debug workflows to avoid duplicate paths. Verify main and PR version outputs and the workflow order. Rollback by restoring the previous security and debug workflows, reverting the lint plugin and version calculator configuration, and leaving existing Git tags untouched.
