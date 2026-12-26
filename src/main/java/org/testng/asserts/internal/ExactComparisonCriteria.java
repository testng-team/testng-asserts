package org.testng.asserts.internal;

import org.testng.asserts.AssertJUnit;

@SuppressWarnings("removal")
public class ExactComparisonCriteria extends ComparisonCriteria {
  @Override
  protected void assertElementsEqual(Object expected, Object actual) {
    AssertJUnit.assertEquals(expected, actual);
  }
}
