package com.example.consumer;

import org.testng.asserts.Assert;

/** Uses the assertions in the main code, so javac compiles them against the module descriptor. */
public final class Checks {

  private Checks() {}

  public static void assertPositive(int value) {
    Assert.assertTrue(value > 0, "not positive: " + value);
  }
}
