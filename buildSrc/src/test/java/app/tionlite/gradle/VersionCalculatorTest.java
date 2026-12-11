package app.tionlite.gradle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class VersionCalculatorTest {
    @Rule public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void noTagsUseGradleSeedAndIncrementFromCalculatorIntroduction() throws Exception {
        File repository = createRepository();
        commit(repository, VersionCalculatorSource.PATH, "version calculator");

        assertEquals("0.1.1", VersionCalculator.mainVersion(repository, "HEAD", "0.1.0"));
        commit(repository, "source.txt", "second main commit");
        assertEquals("0.1.2", VersionCalculator.mainVersion(repository, "HEAD", "0.1.0"));
    }

    @Test
    public void targetBeforeCalculatorIntroductionKeepsGradleSeed() throws Exception {
        File repository = createRepository();
        String baseline = commit(repository, "source.txt", "pre-versioning main commit");
        commit(repository, VersionCalculatorSource.PATH, "version calculator");

        assertEquals("0.1.0", VersionCalculator.mainVersion(repository, baseline, "0.1.0"));
    }

    @Test
    public void numericVersionTagAnchorsPatchIncrement() throws Exception {
        File repository = createRepository();
        commit(repository, "source.txt", "tagged main commit");
        git(repository, "tag", "0.1");
        commit(repository, "source.txt", "first commit after tag");

        assertEquals("0.1.1", VersionCalculator.mainVersion(repository, "HEAD", "0.1.0"));
        commit(repository, "source.txt", "second commit after tag");
        assertEquals("0.1.2", VersionCalculator.mainVersion(repository, "HEAD", "0.1.0"));
    }

    @Test
    public void versionTagAtTargetRetainsItsVersion() throws Exception {
        File repository = createRepository();
        commit(repository, "source.txt", "tagged main commit");
        git(repository, "tag", "v2.4.7");

        assertEquals("2.4.7", VersionCalculator.mainVersion(repository, "HEAD", "0.1.0"));
    }

    @Test
    public void sameRevisionProducesSameVersionAndPrHashSuffix() throws Exception {
        File repository = createRepository();
        String sha = commit(repository, VersionCalculatorSource.PATH, "version calculator");
        String first = VersionCalculator.buildVersion(repository, sha, "0.1.0", null);
        String second = VersionCalculator.buildVersion(repository, sha, "0.1.0", null);

        assertEquals(first, second);
        assertEquals(
            "0.1.1-" + VersionCalculator.shortHash(repository, sha),
            VersionCalculator.buildVersion(repository, sha, "0.1.0", sha)
        );
    }

    @Test
    public void invalidVersionsAndHashesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> VersionCalculator.withCommitHash("0.1", "abc"));
        assertThrows(IllegalArgumentException.class, () -> VersionCalculator.withCommitHash("latest", "abcd"));
    }

    private File createRepository() throws Exception {
        File repository = temporaryFolder.newFolder();
        git(repository, "init", "--quiet", "-b", "main");
        git(repository, "config", "user.name", "Version Calculator Test");
        git(repository, "config", "user.email", "version-test@example.invalid");
        return repository;
    }

    private String commit(File repository, String relativePath, String contents) throws Exception {
        Path file = repository.toPath().resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, contents, StandardCharsets.UTF_8);
        git(repository, "add", relativePath);
        git(repository, "commit", "--quiet", "-m", contents);
        return git(repository, "rev-parse", "HEAD");
    }

    private String git(File repository, String... arguments) throws IOException, InterruptedException {
        String[] command = new String[arguments.length + 1];
        command[0] = "git";
        System.arraycopy(arguments, 0, command, 1, arguments.length);
        Process process = new ProcessBuilder(command).directory(repository).redirectErrorStream(true).start();
        byte[] output = process.getInputStream().readAllBytes();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new AssertionError("Git command failed: " + new String(output, StandardCharsets.UTF_8));
        }
        return new String(output, StandardCharsets.UTF_8).trim();
    }

    private static final class VersionCalculatorSource {
        private static final String PATH =
            "buildSrc/src/main/java/app/tionlite/build/VersionCalculator.java";
    }
}
