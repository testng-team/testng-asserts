package org.testng.osgi;

import aQute.bnd.header.Attrs;
import aQute.bnd.header.OSGiHeader;
import aQute.bnd.header.Parameters;
import aQute.bnd.version.Version;
import java.io.File;
import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.Assert;

/**
 * Pins the manifest headers of the packaged jar (testng#3643, testng#3456).
 *
 * <p>The TestNG bundle has the packages {@code org.testng} and {@code org.testng.internal}. This jar
 * must not have them: Java does not let two modules share a package. The TestNG bundle finds this
 * one by its symbolic name, so the name is part of the contract too.
 *
 * <p>Runs in {@code verify}, against the jar that {@code package} wrote, since that manifest is
 * the one that ships.
 */
public class BundleManifestIT {

  private Attributes attributes;

  @BeforeClass
  public void readManifest() throws IOException {
    String path = System.getProperty("bundle.jar");
    Assert.assertNotNull(path, "bundle.jar is not set; run through failsafe");
    File jar = new File(path);
    Assert.assertTrue(jar.isFile(), "missing " + jar);
    try (JarFile file = new JarFile(jar)) {
      attributes = file.getManifest().getMainAttributes();
    }
  }

  @Test
  public void symbolicNameIsWhatTheTestngBundleRequires() {
    Assert.assertEquals(attributes.getValue("Bundle-ManifestVersion"), "2");
    Parameters name = OSGiHeader.parseHeader(attributes.getValue("Bundle-SymbolicName"));
    Assert.assertEquals(name.keyList(), List.of("org.testng.asserts"));
  }

  /**
   * The version has to be the project's, and at least 1.0.1, the first with these headers. No upper
   * bound: which versions it accepts is for the TestNG bundle's {@code Require-Bundle} to say.
   */
  @Test
  public void bundleVersionIsTheProjectVersion() {
    String projectVersion = System.getProperty("project.version");
    Assert.assertNotNull(projectVersion, "project.version is not set; run through failsafe");
    Version bundleVersion = Version.parseVersion(attributes.getValue("Bundle-Version"));
    Version expected = Version.parseVersion(projectVersion.replace("-SNAPSHOT", ""));
    Assert.assertEquals(bundleVersion.getWithoutQualifier(), expected);
    Assert.assertTrue(
        bundleVersion.compareTo(new Version(1, 0, 1)) >= 0,
        "older than 1.0.1, the first version with these headers: " + bundleVersion);
    if (!projectVersion.endsWith("-SNAPSHOT")) {
      Assert.assertEquals(bundleVersion.toString(), projectVersion, "a release has no qualifier");
    }
  }

  @Test
  public void exportsExactlyTheAssertionPackage() {
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    Assert.assertEqualsNoOrder(
        exports.keyList().toArray(), new Object[] {"org.testng.asserts"});
  }

  /** The jar opens the same packages to a bundle and to a named module. */
  @Test
  public void theModuleExportsTheSamePackagesAsTheBundle() {
    Set<String> exported = new TreeSet<>();
    for (ModuleDescriptor.Exports export : descriptor().exports()) {
      Assert.assertFalse(export.isQualified(), "exported to some modules only: " + export);
      exported.add(export.source());
    }
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    Assert.assertEquals(exported, new TreeSet<>(exports.keyList()));
  }

  /** Reflection must not reach the internal package either. */
  @Test
  public void theModuleOpensNothing() {
    Assert.assertFalse(descriptor().isOpen());
    Assert.assertEquals(descriptor().opens(), Set.of());
  }

  @Test
  public void theModuleRequiresOnlyAssertjAndOpentest4j() {
    Set<String> required = new TreeSet<>();
    for (ModuleDescriptor.Requires requires : descriptor().requires()) {
      required.add(requires.name());
      Assert.assertFalse(
          requires.modifiers().contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE),
          "no public signature needs it: " + requires);
    }
    Assert.assertEquals(required, Set.of("java.base", "org.assertj.core", "org.opentest4j"));
  }

  /** Each export carries the bundle's version, so an importer can ask for a range of them. */
  @Test
  public void exportsCarryTheBundleVersion() {
    Version bundleVersion = Version.parseVersion(attributes.getValue("Bundle-Version"));
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    for (String pkg : exports.keyList()) {
      String version = exports.get(pkg).get("version");
      Assert.assertNotNull(version, pkg + " is exported without a version");
      Assert.assertEquals(
          Version.parseVersion(version), bundleVersion.getWithoutQualifier(), pkg + " version");
    }
  }

  /** A class left in a package of the TestNG jar breaks every named module that uses both. */
  @Test
  public void noClassIsInAPackageOfTheTestngJar() throws IOException {
    Set<String> packages = new TreeSet<>();
    try (JarFile file = new JarFile(System.getProperty("bundle.jar"))) {
      file.stream()
          .map(JarEntry::getName)
          .filter(name -> name.endsWith(".class") && name.contains("/"))
          .forEach(name -> packages.add(name.substring(0, name.lastIndexOf('/')).replace('/', '.')));
    }
    Assert.assertEquals(packages, Set.of("org.testng.asserts", "org.testng.asserts.internal"));
  }

  @Test
  public void theModuleIsExplicitAndItsNameIsStable() {
    Assert.assertFalse(descriptor().isAutomatic());
    Assert.assertEquals(descriptor().name(), "org.testng.asserts");
  }

  private static ModuleDescriptor descriptor() {
    Path jar = Path.of(System.getProperty("bundle.jar"));
    return ModuleFinder.of(jar).findAll().iterator().next().descriptor();
  }

  @Test
  public void packagesAreExportedWithoutMandatoryAttribute() {
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    for (String pkg : exports.keyList()) {
      Attrs attrs = exports.get(pkg);
      Assert.assertNull(attrs.get("mandatory:"), pkg + ": " + attrs);
    }
  }

  /** AssertJ, and opentest4j, which SoftAssert's AssertJ-backed failures are made of. */
  @Test
  public void importsOnlyAssertjAndOpentest4j() {
    Parameters imports = OSGiHeader.parseHeader(attributes.getValue("Import-Package"));
    Assert.assertEqualsNoOrder(
        imports.keyList().toArray(),
        new Object[] {"org.assertj.core.api", "org.assertj.core.error", "org.opentest4j"});
  }
}
