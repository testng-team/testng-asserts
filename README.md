# TestNG Asserts

This repository houses the standalone TestNG assertion library: `org.testng.Assert`,
`org.testng.asserts.SoftAssert` and the related assertion classes.

These classes were historically bundled inside the main `org.testng:testng` artifact. They now
live here and are published as the standalone `org.testng:testng-asserts` artifact so they can
evolve and be released independently.

## Pre-requisites

* JDK 11 (or higher)

`org.testng.Assert` delegates the behaviour-identical assertions (`assertNull`/`assertNotNull`/
`assertSame`/`assertNotSame`, `assertThrows`) to [AssertJ](https://assertj.github.io/doc/), so
`assertj-core` is the only runtime dependency (brought transitively). TestNG is required at **test
scope** only (to run the assertion tests via the TestNG runner).

## Usage

```xml
<dependency>
    <groupId>org.testng</groupId>
    <artifactId>testng-asserts</artifactId>
    <version>1.0.0</version>
    <scope>test</scope>
</dependency>
```

## OSGi

The jar is the OSGi bundle `org.testng.asserts`. The TestNG bundle requires it with
`visibility:=reexport`, so a bundle that imports `org.testng` or requires `org.testng` sees the
assertions and the rest of TestNG together, as it did with TestNG 7.12.0. `org.testng` and
`org.testng.internal` are split between the two bundles. This bundle exports its halves under the
mandatory attribute `split=asserts`, which only a bundle that uses the assertions without TestNG
asks for.

If you build your bundle with bnd (bnd-maven-plugin, bnd Gradle plugins), put `org.testng:testng`
before `org.testng:testng-asserts` on the build path, or leave testng-asserts to come
transitively. bnd copies the attributes of the first jar that exports a package into the import.
With testng-asserts first, it writes `Import-Package: org.testng;split=asserts`, which wires only to
this bundle, and `org.testng.ITestResult` is then missing at runtime.

## Migration

If you previously relied on `org.testng.Assert` / `org.testng.asserts.*` coming transitively from
`org.testng:testng`, add `org.testng:testng-asserts` explicitly.

For new code or larger refactoring efforts, [AssertJ](https://assertj.github.io/doc/) is recommended.
See [docs/MIGRATING_ASSERTIONS.md](docs/MIGRATING_ASSERTIONS.md) for the migration guide, including
the automated OpenRewrite recipe.

## Building

```bash
./mvnw clean verify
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
