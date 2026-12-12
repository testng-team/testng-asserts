# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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
  cut from a branch other than `main`.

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

[Unreleased]: https://github.com/testng-team/testng-asserts/compare/v1.0.0...HEAD
[1.0.1]: https://github.com/testng-team/testng-asserts/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/testng-team/testng-asserts/releases/tag/v1.0.0
