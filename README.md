# TestNG Asserts

This repository houses the standalone TestNG assertion library: `org.testng.asserts.Assert`,
`org.testng.asserts.SoftAssert` and the related assertion classes.

These classes were historically bundled inside the main `org.testng:testng` artifact. They now
live here and are published as the standalone `org.testng:testng-asserts` artifact so they can
evolve and be released independently.

## Pre-requisites

* JDK 11 (or higher)

`org.testng.asserts.Assert` delegates the behaviour-identical assertions (`assertNull`/`assertNotNull`/
`assertSame`/`assertNotSame`, `assertThrows`) to [AssertJ](https://assertj.github.io/doc/), so
`assertj-core` is the only runtime dependency (brought transitively). TestNG is required at **test
scope** only (to run the assertion tests via the TestNG runner).

## Usage

```xml
<dependency>
    <groupId>org.testng</groupId>
    <artifactId>testng-asserts</artifactId>
    <version>2.0.0</version>
    <scope>test</scope>
</dependency>
```

## OSGi and the module path

The jar is the OSGi bundle `org.testng.asserts` and the automatic module `org.testng.asserts`. It
shares no package with `testng.jar` 8.0, so both jars work together on the module path. A module needs
`requires org.testng.asserts`.

Use only the package `org.testng.asserts`. The two other packages are internal, but stay accessible:

- `org.testng.internal.junit` has `ArrayAsserts`, the superclass of the public class `AssertJUnit`.
  Calls such as `AssertJUnit.assertArrayEquals` need it. `ArrayComparisonFailure`, which these
  assertions throw, is there too.
- `org.testng.asserts.internal` has `EclipseInterface`, the texts that the Eclipse plug-in reads in
  the failure messages.

## Migration

### From 1.x to 2.0

Version 2.0 is made for TestNG 8.0. These classes have a new package:

| 1.x                                    | 2.0                                            |
| -------------------------------------- | ---------------------------------------------- |
| `org.testng.Assert`                    | `org.testng.asserts.Assert`                    |
| `org.testng.AssertJUnit`               | `org.testng.asserts.AssertJUnit`               |
| `org.testng.FileAssert`                | `org.testng.asserts.FileAssert`                |
| `org.testng.internal.EclipseInterface` | `org.testng.asserts.internal.EclipseInterface` |

Change the imports. Neither this jar nor `testng.jar` 8.0 has a class under the old names.

To keep the old names with TestNG 8.0, stay on testng-asserts 1.0.1 and run the tests on the class
path. A library compiled against `org.testng.Assert` needs 1.0.1 too. A project with a
`module-info.java` that requires `org.testng` needs 2.0.

Do not mix code for 1.x and code for 2.0 in one build. Both versions have the same Maven
coordinates, so a build gets only one of them, and the other code fails with
`NoClassDefFoundError`:

| Version in the build | Code compiled against | Missing class               |
| -------------------- | --------------------- | --------------------------- |
| 2.0                  | 1.x                   | `org.testng.Assert`         |
| 1.x                  | 2.0                   | `org.testng.asserts.Assert` |

A dependency can bring the other version without a warning. Check it with
`mvn dependency:tree -Dincludes=org.testng:testng-asserts`, and set the version in your own build.
`SoftAssert` and `Assertion` have the same name in both versions.

If you plan to move to AssertJ, run the OpenRewrite recipe of the
[migration guide](docs/MIGRATING_ASSERTIONS.md) first, while your code still imports
`org.testng.Assert`: the recipe looks for that name.

### From the testng jar

If you previously relied on `org.testng.Assert` / `org.testng.asserts.*` coming transitively from
`org.testng:testng`, add `org.testng:testng-asserts` explicitly.

For new code or larger refactoring efforts, [AssertJ](https://assertj.github.io/doc/) is recommended.
See [docs/MIGRATING_ASSERTIONS.md](docs/MIGRATING_ASSERTIONS.md) for the migration guide, including
the automated OpenRewrite recipe.

## Building

```bash
./mvnw clean verify
```

With JDK 21 or higher, the profile `testng8` also builds `src/it/named-module`, a project with a
`module-info.java` that uses this jar and a snapshot of TestNG 8.0:

```bash
./mvnw -Ptestng8 clean verify
```

On the `1.0.x` maintenance branch, the build requires JDK 11: it checks that the classes are those
of 1.0.0, byte for byte.

## Releasing

Artifacts are published to Maven Central through the
[Central Portal](https://central.sonatype.com/), using two workflows.

### Snapshots (automatic)

The `deploy.yml` workflow runs on every push to `main` and publishes the current
`-SNAPSHOT` version to the Central Portal snapshot repository. It is guarded to only
deploy when the project version ends with `-SNAPSHOT`, so release commits pushed to
`main` are skipped (no double publish).

### Releases (manual)

The `release.yml` workflow performs a release on demand. From the GitHub
*Actions* tab, select **Release → Run workflow** and optionally provide:

* `releaseVersion` — the version to release (e.g. `1.0.0`). Defaults to the current
  version without `-SNAPSHOT`.
* `nextVersion` — the next development version (e.g. `1.2.0-SNAPSHOT`). Defaults to the next
  minor version on `main`, and to the next patch version on an `N.M.x` branch.

The workflow then sets the release version, builds, signs and verifies with the deploy profile,
commits and pushes the `vX.Y.Z` tag, deploys the release to Maven Central (staged and
auto-published), creates a matching GitHub Release with auto-generated notes, and bumps the branch
to the next `-SNAPSHOT`. The GitHub Release is marked as the latest only if its version is the
highest released one.

It runs from `main` or from a maintenance branch named `N.M.x`, which only releases and
develops versions of its own `N.M` line. The release cannot be below the version the branch
develops, and the next version has to come after the release.
The release commit and its `vX.Y.Z` tag are pushed together before the deploy, so Maven Central
never holds a version without a tag.

If the run stops after that push, do not delete the tag: run the workflow again, from the same
branch, with `resumeTag` set to that tag (e.g. `v1.0.1`). It does only what is missing:

* the deploy, if Maven Central does not serve the version yet. Central serves a published version
  on repo1 some time after publication: if the deploy step of the stopped run succeeded or timed
  out, wait until `https://repo1.maven.org/maven2/org/testng/testng-asserts/<version>/` exists
  before resuming, or the deploy is tried again and rejected;
* the next development version, if the branch still holds the release version (`nextVersion`
  applies as usual);
* the GitHub Release, if it is missing.

Delete the tag only to give up on that version.

The workflow pushes to the branch, and the tag, through the deploy key stored in the
`RELEASE_DEPLOY_KEY` secret. The ruleset of `main` requires pull requests and lets only deploy keys
bypass that rule; a push with the `GITHUB_TOKEN` would be refused. As a push by deploy key starts
workflows, the bump to the next `-SNAPSHOT` also publishes that snapshot.

Remember to move the relevant entries from the `[Unreleased]` section of
[`CHANGELOG.md`](CHANGELOG.md) into a new version section before releasing.

### Required secrets

The following repository (or organization) secrets must be configured:

* `NEXUS_USERNAME` / `NEXUS_PASSWORD` — a [Central Portal user token](https://central.sonatype.com/account)
  (Account → Generate User Token). These are **not** the legacy OSSRH credentials.
* `GPG_PRIVATE_KEY` — the ASCII-armored GPG private key used to sign artifacts.
* `GPG_PASSPHRASE` — the passphrase for that key.
* `RELEASE_DEPLOY_KEY` — the private half of a deploy key with write access, listed in the
  bypass list of the `main` ruleset. The release workflow pushes with it.
