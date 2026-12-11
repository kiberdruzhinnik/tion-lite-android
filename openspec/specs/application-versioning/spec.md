# Application Versioning

## Purpose

Defines reproducible app version names for main commits and PR debug builds, using the existing Gradle version as a compatibility baseline when no version tags exist.

## Requirements

### Requirement: Main commits receive incremented patch versions
Each commit on main SHALL receive a version name with a patch number incremented from the latest version tag, or from the current Gradle `versionName` when no version tag exists.

#### Scenario: No version tags exist
- **WHEN** a main commit is versioned and the repository has no version tags
- **THEN** the current Gradle `versionName` is used as the baseline and the commit receives the next patch version

#### Scenario: Latest version tag omits patch
- **WHEN** the latest version tag is `0.1`
- **THEN** the first subsequent main commit receives version `0.1.1` and each later main commit increments the patch number

### Requirement: PR debug builds identify their source commit
Each PR debug build SHALL use the current version of its target main branch with a short hash of the PR commit appended to the version name.

#### Scenario: PR debug version is generated
- **WHEN** a PR debug build is produced for a commit targeting main version `0.1.1`
- **THEN** its version name is `0.1.1-<short-commit-hash>`, such as `0.1.1-abcd`
