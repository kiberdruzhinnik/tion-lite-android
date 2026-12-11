package app.tionlite.gradle;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Calculates reproducible app versions from reachable tags and first-parent history. */
public final class VersionCalculator {
    private static final String VERSIONING_SOURCE =
        "buildSrc/src/main/java/app/tionlite/build/VersionCalculator.java";
    private static final Pattern VERSION = Pattern.compile(
        "^v?(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)(?:\\.(0|[1-9][0-9]*))?$"
    );

    private VersionCalculator() {}

    /**
     * Returns the version for {@code targetSha}. A version tag is the anchor when one is
     * reachable; otherwise {@code seedVersion} is incremented from the commit that first added
     * this calculator. Revisions before that commit retain the seed version.
     */
    public static String mainVersion(File repository, String targetSha, String seedVersion) {
        Version seed = Version.parse(seedVersion);
        String tag = gitOrNull(
            repository,
            "describe",
            "--first-parent",
            "--tags",
            "--match",
            "[0-9]*",
            "--match",
            "v[0-9]*",
            "--abbrev=0",
            targetSha
        );
        if (tag != null) {
            Version tagged = Version.parse(tag);
            long commitsAfterTag = countCommits(repository, tag + ".." + targetSha);
            return tagged.withPatch(Math.addExact(tagged.patch, commitsAfterTag)).toString();
        }

        String introduction = gitOrNull(
            repository,
            "log",
            "--first-parent",
            "--format=%H",
            "--reverse",
            targetSha,
            "--",
            VERSIONING_SOURCE
        );
        if (introduction == null || introduction.isBlank()) {
            return seed.toString();
        }

        String firstVersioningCommit = introduction.lines().findFirst().orElseThrow();
        long commitsSinceIntroduction = Math.addExact(
            countCommits(repository, firstVersioningCommit + ".." + targetSha),
            1L
        );
        return seed.withPatch(Math.addExact(seed.patch, commitsSinceIntroduction)).toString();
    }

    /** Returns the target main version, with the PR source hash appended when supplied. */
    public static String buildVersion(
        File repository,
        String targetSha,
        String seedVersion,
        String prSourceSha
    ) {
        String version = mainVersion(repository, targetSha, seedVersion);
        if (prSourceSha == null || prSourceSha.isBlank()) {
            return version;
        }
        return withCommitHash(version, shortHash(repository, prSourceSha));
    }

    /** Returns the four-character abbreviated source hash (or longer if Git needs uniqueness). */
    public static String shortHash(File repository, String sourceSha) {
        return requireGit(repository, "rev-parse", "--short=4", sourceSha);
    }

    public static String withCommitHash(String version, String shortHash) {
        if (shortHash == null || !shortHash.matches("[0-9a-fA-F]{4,}")) {
            throw new IllegalArgumentException("Expected an abbreviated commit hash of at least 4 characters");
        }
        return Version.parse(version) + "-" + shortHash.toLowerCase();
    }

    private static long countCommits(File repository, String range) {
        String count = requireGit(repository, "rev-list", "--first-parent", "--count", range);
        try {
            return Long.parseLong(count);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Git returned an invalid commit count: " + count, exception);
        }
    }

    private static String gitOrNull(File repository, String... arguments) {
        try {
            return runGit(repository, arguments);
        } catch (IllegalStateException exception) {
            return null;
        }
    }

    private static String requireGit(File repository, String... arguments) {
        return runGit(repository, arguments);
    }

    private static String runGit(File repository, String... arguments) {
        List<String> command = new ArrayList<>();
        command.add("git");
        for (String argument : arguments) {
            command.add(argument);
        }
        Process process;
        try {
            process = new ProcessBuilder(command).directory(repository).redirectErrorStream(true).start();
            byte[] output = process.getInputStream().readAllBytes();
            int exitCode = process.waitFor();
            String text = new String(output).trim();
            if (exitCode != 0) {
                throw new IllegalStateException("Command failed (" + String.join(" ", command) + "): " + text);
            }
            return text;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to run Git while calculating app version", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calculating app version", exception);
        }
    }

    private static final class Version {
        private final long major;
        private final long minor;
        private final long patch;

        private Version(long major, long minor, long patch) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
        }

        private static Version parse(String value) {
            Matcher matcher = VERSION.matcher(value);
            if (!matcher.matches()) {
                throw new IllegalArgumentException(
                    "Version must use MAJOR.MINOR or MAJOR.MINOR.PATCH format: " + value
                );
            }
            try {
                return new Version(
                    Long.parseLong(matcher.group(1)),
                    Long.parseLong(matcher.group(2)),
                    matcher.group(3) == null ? 0 : Long.parseLong(matcher.group(3))
                );
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Version component is too large: " + value, exception);
            }
        }

        private Version withPatch(long newPatch) {
            return new Version(major, minor, newPatch);
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch;
        }
    }
}
