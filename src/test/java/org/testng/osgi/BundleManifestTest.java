package org.testng.osgi;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * Pins the OSGi headers that let a TestNG 7.12.0 consumer keep its manifest (testng#3643).
 *
 * <p>{@code org.testng} and {@code org.testng.internal} are split with the TestNG bundle. Their
 * exports here must carry the mandatory {@code split} attribute, or a plain {@code Import-Package:
 * org.testng} could wire to this half alone and lose every non-assertion class. The TestNG bundle
 * aggregates both halves through {@code Require-Bundle: org.testng.asserts}, so the symbolic name
 * is part of the contract too.
 *
 * <p>Reads the manifest that bnd writes into the class output directory, not a jar on the
 * classpath: the test-scoped TestNG jar would answer for {@code org.testng} otherwise.
 */
public class BundleManifestTest {

  private Attributes attributes;

  @BeforeClass
  public void readManifest() throws IOException {
    Path manifest = Paths.get("target", "classes", "META-INF", "MANIFEST.MF");
    Assert.assertTrue(Files.isRegularFile(manifest), "bnd did not write " + manifest);
    try (InputStream in = Files.newInputStream(manifest)) {
      attributes = new Manifest(in).getMainAttributes();
    }
  }

  @Test
  public void symbolicNameIsWhatTheTestngBundleRequires() {
    Assert.assertEquals(attributes.getValue("Bundle-SymbolicName"), "org.testng.asserts");
    Assert.assertEquals(attributes.getValue("Bundle-ManifestVersion"), "2");
  }

  @Test
  public void splitPackagesAreExportedWithAMandatoryAttribute() {
    Map<String, String> exports = clauses(attributes.getValue("Export-Package"));
    for (String pkg : new String[] {"org.testng", "org.testng.internal"}) {
      String directives = exports.get(pkg);
      Assert.assertNotNull(directives, pkg + " is not exported");
      Assert.assertTrue(directives.contains("split=asserts"), pkg + ": " + directives);
      Assert.assertTrue(directives.contains("mandatory:=split"), pkg + ": " + directives);
    }
  }

  @Test
  public void ownedPackagesAreExportedWithoutMandatoryAttribute() {
    Map<String, String> exports = clauses(attributes.getValue("Export-Package"));
    for (String pkg : new String[] {"org.testng.asserts", "org.testng.internal.junit"}) {
      String directives = exports.get(pkg);
      Assert.assertNotNull(directives, pkg + " is not exported");
      Assert.assertFalse(directives.contains("mandatory:="), pkg + ": " + directives);
    }
    Assert.assertEquals(exports.size(), 4, "unexpected exports: " + exports.keySet());
  }

  @Test
  public void importsOnlyAssertj() {
    Map<String, String> imports = clauses(attributes.getValue("Import-Package"));
    Assert.assertEquals(new ArrayList<>(imports.keySet()), List.of("org.assertj.core.api"));
  }

  /** Splits an OSGi header into package name to the rest of its clause, honouring quotes. */
  private static Map<String, String> clauses(String header) {
    Assert.assertNotNull(header);
    Map<String, String> result = new LinkedHashMap<>();
    StringBuilder current = new StringBuilder();
    boolean quoted = false;
    for (char c : (header + ",").toCharArray()) {
      if (c == '"') {
        quoted = !quoted;
      }
      if (c == ',' && !quoted) {
        String clause = current.toString().trim();
        int semicolon = clause.indexOf(';');
        String name = semicolon < 0 ? clause : clause.substring(0, semicolon);
        result.put(name, semicolon < 0 ? "" : clause.substring(semicolon + 1));
        current.setLength(0);
      } else {
        current.append(c);
      }
    }
    return result;
  }
}
