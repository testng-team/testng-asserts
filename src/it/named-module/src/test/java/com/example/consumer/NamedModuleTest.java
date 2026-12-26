package com.example.consumer;

import java.util.Set;
import java.util.TreeSet;
import org.testng.TestNG;
import org.testng.annotations.Test;
import org.testng.asserts.Assert;
import org.testng.asserts.AssertJUnit;
import org.testng.asserts.SoftAssert;

public class NamedModuleTest {

  /** Without this, the other tests could pass on the class path and prove nothing. */
  @Test
  public void theThreeJarsAreNamedModules() {
    Assert.assertEquals(NamedModuleTest.class.getModule().getName(), "com.example.consumer");
    Assert.assertEquals(TestNG.class.getModule().getName(), "org.testng");
    Assert.assertFalse(TestNG.class.getModule().getDescriptor().isAutomatic());
    Assert.assertEquals(Assert.class.getModule().getName(), "org.testng.asserts");
    Assert.assertFalse(Assert.class.getModule().getDescriptor().isAutomatic());
  }

  @Test
  public void theTwoJarsShareNoPackage() {
    Set<String> shared = new TreeSet<>(TestNG.class.getModule().getPackages());
    Assert.assertTrue(shared.contains("org.testng"), "packages of testng.jar: " + shared);
    shared.retainAll(Assert.class.getModule().getPackages());
    Assert.assertEquals(shared, Set.of());
  }

  @Test
  public void assertPassesAndFails() {
    Checks.assertPositive(1);
    AssertionError error =
        Assert.expectThrows(AssertionError.class, () -> Assert.assertEquals("actual", "expected"));
    Assert.assertTrue(error.getMessage().contains("actual"), error.getMessage());
    Assert.assertTrue(error.getMessage().contains("expected"), error.getMessage());
  }

  /** The array assertions use the package that the module does not export. */
  @Test
  @SuppressWarnings("removal")
  public void assertJUnitComparesArrays() {
    AssertJUnit.assertArrayEquals(new int[] {1, 2}, new int[] {1, 2});
    AssertionError error =
        Assert.expectThrows(
            AssertionError.class,
            () -> AssertJUnit.assertArrayEquals(new int[] {1, 2}, new int[] {1, 3}));
    Assert.assertTrue(error.getMessage().contains("element [1]"), error.getMessage());
  }

  /** SoftAssert needs AssertJ and opentest4j at run time. */
  @Test
  public void softAssertReportsEachFailure() {
    SoftAssert softly = new SoftAssert();
    softly.assertEquals(1, 1);
    softly.assertTrue(false, "first");
    softly.assertEquals("a", "b", "second");
    AssertionError error = Assert.expectThrows(AssertionError.class, softly::assertAll);
    Assert.assertEquals(error.getSuppressed().length, 2);
    Assert.assertTrue(error.getMessage().contains("first"), error.getMessage());
    Assert.assertTrue(error.getMessage().contains("second"), error.getMessage());
  }
}
