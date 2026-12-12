package org.testng.osgi;

import aQute.bnd.header.Attrs;
import aQute.bnd.header.OSGiHeader;
import aQute.bnd.header.Parameters;
import aQute.bnd.version.Version;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * Pins the OSGi headers of the packaged jar that let a TestNG 7.12.0 consumer keep its manifest
 * (testng#3643).
 *
 * <p>{@code org.testng} and {@code org.testng.internal} are split with the TestNG bundle. Their
 * exports here must carry the mandatory {@code split} attribute, or a plain {@code Import-Package:
 * org.testng} could wire to this half alone and lose every non-assertion class. The TestNG bundle
 * aggregates both halves through {@code Require-Bundle: org.testng.asserts}, so the symbolic name
 * is part of the contract too.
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
   * The TestNG bundle requires {@code bundle-version="[1.0.1,2)"}: the version has to be the
   * project's, and on the 1.0 line at least 1.0.1, the first with these headers.
   */
  @Test
  public void bundleVersionIsTheProjectVersion() {
    String projectVersion = System.getProperty("project.version");
    Assert.assertNotNull(projectVersion, "project.version is not set; run through failsafe");
    Version bundleVersion = Version.parseVersion(attributes.getValue("Bundle-Version"));
    Version expected = Version.parseVersion(projectVersion.replace("-SNAPSHOT", ""));
    Assert.assertEquals(bundleVersion.getWithoutQualifier(), expected);
    Assert.assertTrue(
        bundleVersion.compareTo(new Version(1, 0, 1)) >= 0
            && bundleVersion.compareTo(new Version(2, 0, 0)) < 0,
        "outside the range the TestNG bundle requires: " + bundleVersion);
    if (!projectVersion.endsWith("-SNAPSHOT")) {
      Assert.assertEquals(bundleVersion.toString(), projectVersion, "a release has no qualifier");
    }
  }

  @Test
  public void exportsExactlyTheAssertionPackages() {
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    Assert.assertEqualsNoOrder(
        exports.keyList().toArray(),
        new Object[] {
          "org.testng", "org.testng.internal", "org.testng.asserts", "org.testng.internal.junit"
        });
  }

  @Test
  public void splitPackagesAreExportedWithAMandatoryAttribute() {
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    for (String pkg : new String[] {"org.testng", "org.testng.internal"}) {
      Attrs attrs = exports.get(pkg);
      Assert.assertEquals(attrs.get("split"), "asserts", pkg + ": " + attrs);
      Assert.assertEquals(attrs.get("mandatory:"), "split", pkg + ": " + attrs);
    }
  }

  @Test
  public void ownedPackagesAreExportedWithoutMandatoryAttribute() {
    Parameters exports = OSGiHeader.parseHeader(attributes.getValue("Export-Package"));
    for (String pkg : new String[] {"org.testng.asserts", "org.testng.internal.junit"}) {
      Attrs attrs = exports.get(pkg);
      Assert.assertNull(attrs.get("mandatory:"), pkg + ": " + attrs);
    }
  }

  /** AssertJ, and opentest4j, which SoftAssert's AssertJ-backed failures are made of. */
  @Test
  public void importsOnlyAssertjAndOpentest4j() {
    Parameters imports = OSGiHeader.parseHeader(attributes.getValue("Import-Package"));
    Assert.assertEqualsNoOrder(
        imports.keyList().toArray(), new Object[] {"org.assertj.core.api", "org.opentest4j"});
  }
}
