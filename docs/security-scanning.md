# Security scanning

GitHub Actions runs Semgrep SAST/secrets checks and Trivy dependency, misconfiguration, and secret checks on pushes, pull requests, and manual dispatches. Scanner images and the checkout action are pinned to immutable digests/commits in `.github/workflows/security.yml`.

Trivy scans the Gradle dependency lockfile. When changing dependencies, refresh and commit the locks with:

```sh
./gradlew :app:dependencies --write-locks
```

CI repeats this command and fails if it changes either lockfile, so dependency changes cannot silently bypass the Trivy inventory. `app/build.gradle.kts` keeps the Android lint tool's transitive dependencies on patched versions; those are build-time dependencies, not app runtime libraries.

The same Semgrep and Trivy Docker commands used by CI can be run from the repository root:

```sh
docker run --rm -v "$PWD:/src:ro" -w /src \
  semgrep/semgrep:1.188.0@sha256:fd7955367751400a1c38cda93a251b855bdf76fd11f6e14c3463b3b76f5ba2cc \
  semgrep scan --error --config p/security-audit --config p/secrets .

docker run --rm -v "$PWD:/src:ro" \
  aquasec/trivy:0.77.0@sha256:2549d88efbca87517ad102cbd43e741624b5ecd04cb86fa17798774f5a80844c \
  fs --exit-code 1 --scanners vuln,misconfig,secret \
  --severity HIGH,CRITICAL \
  --skip-dirs .git,.gradle,.kotlin,build,app/build /src
```
