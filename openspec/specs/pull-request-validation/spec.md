# Pull Request Validation

## Purpose

Defines the required validation stages for pull requests and the order in which they must run before a debug APK is produced.

## Requirements

### Requirement: Pull requests run ordered validation stages
Each pull request SHALL run ktlint and detekt, JVM unit tests, security checks, and a debug APK build in that order, with each stage gated on success of the preceding stage.

#### Scenario: All validation stages succeed
- **WHEN** a pull request is opened or updated and every validation stage succeeds
- **THEN** the workflow runs ktlint and detekt, JVM unit tests, security checks, and then builds and uploads a debug APK in that order

#### Scenario: A validation stage fails
- **WHEN** any validation stage fails
- **THEN** later validation stages do not run and the pull request validation reports failure

### Requirement: Unit test stage runs JVM tests only
The unit test stage SHALL run the project's JVM unit tests and SHALL NOT require Android instrumentation tests or an emulator.

#### Scenario: JVM unit tests execute
- **WHEN** static analysis succeeds
- **THEN** the workflow runs the JVM unit test task without running Android instrumentation tests

### Requirement: Security stage runs repository security checks
The security stage SHALL verify Gradle dependency locks and run Semgrep and Trivy checks after JVM unit tests succeed.

#### Scenario: Security checks execute
- **WHEN** JVM unit tests succeed
- **THEN** dependency lock verification, Semgrep checks, and Trivy checks run before the debug APK build

### Requirement: Debug APK is produced after validation
The debug APK SHALL be built and uploaded as a workflow artifact only after static analysis, JVM unit tests, and security checks succeed. Its version name SHALL follow the PR versioning rules defined by the application-versioning capability.

#### Scenario: Debug APK artifact is available
- **WHEN** all preceding validation stages succeed
- **THEN** the workflow builds a debug APK with the application-versioning PR version name and uploads it as a downloadable artifact
