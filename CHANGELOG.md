# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- OSGi metadata: the jar is the bundle `org.testng.asserts`, as in 1.0.1. Unlike 1.0.1, the bundle
  also imports `org.opentest4j`, which `SoftAssert` now needs, and no export carries the attribute
  `split=asserts`: the bundle shares no package with the TestNG bundle.
- `Automatic-Module-Name: org.testng.asserts`. A `module-info.java` that named the module
  `testng.asserts`, from the file name, has to change it.
- `Assert.assertNotEquals(float[], float[], delta)` and
  `Assert.assertNotEquals(double[], double[], delta)` overloads (with and without a message),
  the missing counterparts of the existing `assertEquals(...delta)` array assertions
  ([#11](https://github.com/testng-team/testng-asserts/issues/11)).

### Changed

- **Breaking:** the classes that shared a package with `testng.jar` move, so that both jars work on
  the module path ([testng#3456](https://github.com/testng-team/testng/issues/3456)):
  - `org.testng.Assert` is now `org.testng.asserts.Assert`.
  - `org.testng.AssertJUnit` is now `org.testng.asserts.AssertJUnit`.
  - `org.testng.FileAssert` is now `org.testng.asserts.FileAssert`.
  - `org.testng.internal.EclipseInterface` is now `org.testng.asserts.internal.EclipseInterface`.

  Neither this jar nor `testng.jar` 8.0 keeps a class under the old names. Code that needs them,
  such as a library compiled against 1.x, can stay on 1.0.1 and run on the class path.
- The build, CI and release workflow changes of 1.0.1 (packaged-jar checks in `verify`, TestNG
  pinned to 7.12.0 in test scope, release checks and atomic push). The JDK 11 requirement and the
  byte comparison with 1.0.0 stay on 1.0.x.
- Release workflow: the `redeployTag` input of 1.0.1 becomes `resumeTag`, which finishes a release
  that stopped after its push. It deploys only if Maven Central does not serve the version, creates
  the GitHub Release only if none is published, and moves the branch to the next version only if it
  has not moved ([#53](https://github.com/testng-team/testng-asserts/issues/53)). Before the push,
  the workflow now also checks the signing key, builds with the deploy profile (javadoc, sources,
  signatures), and refuses a release below the version the branch develops. The GitHub Release is
  created before the branch moves on, is marked as latest only for the highest version, publishes
  a draft saved for the tag, and starts its notes at the previous version. On `main`, the next
  version defaults to the next minor version. The workflow pushes through the deploy key in `RELEASE_DEPLOY_KEY`, which the
  ruleset of `main` lets bypass its pull request rule.
- `Assert.assertEquals(String, String, String)` now delegates to AssertJ, producing a readable
  character-level diff on mismatch. The failure message format changes accordingly
  ([#18](https://github.com/testng-team/testng-asserts/issues/18)).
- `SoftAssert` is now backed by AssertJ's `SoftAssertions`: collected failures are aggregated with
  AssertJ's native "Multiple Failures" report instead of the previous
  `"The following asserts failed:"` format. A custom `assertAll(String)` message is kept as a
  prefix, and each individual failure (with its root cause) is attached as a suppressed exception.
  This adds `org.opentest4j:opentest4j` as a runtime dependency (AssertJ only declares it as
  `provided`).

### Fixed

- `Assert.assertNotEquals(0L, 0)` now fails. The compiler turned the values into a `Long` and an
  `Integer`, which are never equal, so the assertion always passed. `assertNotEquals` now has the same
  overloads as `assertEquals` for primitives and their wrappers. A mix that `assertEquals` refuses,
  such as an `Integer` variable and a `long`, no longer compiles: convert one of the values
  ([#13](https://github.com/testng-team/testng-asserts/issues/13)).
- **Behavior change:** `Assert.assertEquals(Iterable, Iterable)` now calls `equals` when both classes
  define it and neither value is a `Collection`. It used to compare only the elements, in order: the
  paths `/a/b` and `a/b` were equal, and two JSON objects with their fields in another order were not.
  Collections, and iterables without an `equals` of their own, are still compared by element
  ([#9](https://github.com/testng-team/testng-asserts/issues/9),
  [#17](https://github.com/testng-team/testng-asserts/issues/17)).
- `Assert.assertNotEquals(Iterable, Iterable)` is new, and is the inverse of `assertEquals`.
  `assertNotEquals(Iterator, Iterator)` no longer fails when one iterator has more elements.
  For iterables, iterators and collections, two elements are equal only if each one equals the
  other, as in `assertEquals`: a `Date` and the `Timestamp` of the same instant are not.
- `Assert.assertNotEquals(Collection, Collection)` is now the exact inverse of
  `assertEquals(Collection, Collection)`: it compares by size and element order instead of relying
  on the collections' `equals()`, so a `List` and a `Set` with the same ordered content are no
  longer reported as both equal and not-equal
  ([#14](https://github.com/testng-team/testng-asserts/issues/14)).

## [1.0.1]

Same classes as 1.0.0, byte for byte; only the jar manifest changes.

### Added

- OSGi metadata, so that an OSGi consumer of TestNG 7.12.0 can move to 7.13.0 without touching its
  imports or its manifest ([testng#3643](https://github.com/testng-team/testng/issues/3643)).
  The bundle is `org.testng.asserts`. It exports `org.testng.asserts` and
  `org.testng.internal.junit`, and the assertion halves of `org.testng` and `org.testng.internal`
  with the mandatory attribute `split=asserts`. Those two packages are completed by the TestNG
  bundle, which re-exports this one through `Require-Bundle`; a plain `Import-Package: org.testng`
  therefore keeps wiring to TestNG and sees both halves. Used without TestNG, import
  `org.testng;split=asserts` or use `Require-Bundle: org.testng.asserts`.

### Changed

- The release workflow releases the branch it is dispatched from, so a maintenance release can be
  cut from an `N.M.x` branch. Before publishing, it checks that the tag does not exist yet, that the
  version belongs to the branch's line and that the publishing secrets are there. It pushes the
  release commit and its tag atomically before deploying, so Maven Central never holds an untagged
  version. The next version must come after the release and, on `N.M.x`, stay on that line. A
  failed deploy is resumed with the new `redeployTag` input, which deploys an existing tag and
  changes nothing in Git.
- On 1.0.x the build requires JDK 11 and stops upfront on any other.
- CI also runs on pushes to the `*.x` maintenance branches.
- The build checks the packaged jar in `verify`: its OSGi headers and its Bundle-Version, and, on 1.0.x, that its classes
  are those of 1.0.0. CI runs `verify` instead of `test`.
- The test dependency on TestNG is pinned to 7.12.0 instead of the open range `[7.10.2,)`.

## [1.0.0]

First standalone release of `org.testng:testng-asserts`.

### Added

- Standalone publication of the TestNG assertion classes (`org.testng.Assert`,
  `org.testng.asserts.SoftAssert` and related classes), extracted from the main
  `org.testng:testng` artifact so they can evolve and be released independently.
- Maven build with Central Portal publishing (`central-publishing-maven-plugin`),
  GPG signing, and source/javadoc jars.

### Changed

- Replaced the `testng-collections` helpers with JDK equivalents, removing that
  internal dependency.

[Unreleased]: https://github.com/testng-team/testng-asserts/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/testng-team/testng-asserts/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/testng-team/testng-asserts/releases/tag/v1.0.0
