package org.testng.asserts.internal;

import org.testng.asserts.AssertJUnit;

@SuppressWarnings("removal")
public class InexactComparisonCriteria extends ComparisonCriteria {
  public final double fDelta;

  public InexactComparisonCriteria(double delta) {
    fDelta = delta;
  }

  @Override
  protected void assertElementsEqual(Object expected, Object actual) {
    if (expected instanceof Double)
      AssertJUnit.assertEquals((Double) expected, (Double) actual, fDelta);
    else AssertJUnit.assertEquals((Float) expected, (Float) actual, fDelta);
  }
}
