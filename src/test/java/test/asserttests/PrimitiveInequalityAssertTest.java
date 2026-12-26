package test.asserttests;

import static org.testng.asserts.Assert.assertEquals;
import static org.testng.asserts.Assert.assertNotEquals;
import static org.testng.asserts.Assert.expectThrows;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.Assert.ThrowingRunnable;

/**
 * GITHUB-13. This class is outside the package of {@code Assert} on purpose: it sees only the
 * public overloads, as a user does.
 */
public class PrimitiveInequalityAssertTest {

  private static final Integer INT = 1;
  private static final Long LONG = 1L;
  private static final Double DOUBLE = 1.0;
  private static final Character CHAR = 'a';
  private static final Boolean TRUE = true;

  @DataProvider
  public static Object[][] equalValues() {
    return new Object[][] {
      {"long, int", (ThrowingRunnable) () -> assertNotEquals(1L, 1)},
      {"int, long, message", (ThrowingRunnable) () -> assertNotEquals(1, 1L, "message")},
      {"short, int", (ThrowingRunnable) () -> assertNotEquals((short) 1, 1)},
      {"byte, long", (ThrowingRunnable) () -> assertNotEquals((byte) 1, 1L)},
      {"char, int", (ThrowingRunnable) () -> assertNotEquals('a', 97)},
      {"double, int", (ThrowingRunnable) () -> assertNotEquals(1.0, 1)},
      {"float, double", (ThrowingRunnable) () -> assertNotEquals(1.0f, 1.0)},
      {"NaN", (ThrowingRunnable) () -> assertNotEquals(Double.NaN, Double.NaN)},
      {"Long, int", (ThrowingRunnable) () -> assertNotEquals(LONG, 1)},
      {"int, Long", (ThrowingRunnable) () -> assertNotEquals(1, LONG)},
      {"Integer, int", (ThrowingRunnable) () -> assertNotEquals(INT, 1)},
      {"Integer, Integer", (ThrowingRunnable) () -> assertNotEquals(INT, INT)},
      {"Double, double", (ThrowingRunnable) () -> assertNotEquals(DOUBLE, 1.0)},
      {"Character, char", (ThrowingRunnable) () -> assertNotEquals(CHAR, 'a')},
      {"boolean, Boolean", (ThrowingRunnable) () -> assertNotEquals(true, TRUE)},
      {"String, String", (ThrowingRunnable) () -> assertNotEquals("a", "a")},
    };
  }

  @Test(dataProvider = "equalValues")
  public void equalValuesFail(String types, ThrowingRunnable assertion) {
    expectThrows(AssertionError.class, assertion);
  }

  /** {@code ==} decides for two primitives, except for NaN, and {@code equals} for the others. */
  @Test
  public void zerosAreEqualOnlyAsPrimitives() {
    Double zero = 0.0;
    Double negativeZero = -0.0;
    assertEquals(0.0, -0.0);
    expectThrows(AssertionError.class, () -> assertNotEquals(0.0, -0.0));
    assertNotEquals(zero, negativeZero);
    expectThrows(AssertionError.class, () -> assertEquals(zero, negativeZero));
    assertNotEquals(zero, -0.0);
    expectThrows(AssertionError.class, () -> assertEquals(zero, -0.0));
    assertNotEquals(0.0, negativeZero);
    expectThrows(AssertionError.class, () -> assertEquals(0.0, negativeZero));

    Float floatZero = 0.0f;
    Float negativeFloatZero = -0.0f;
    assertEquals(0.0f, -0.0f);
    expectThrows(AssertionError.class, () -> assertNotEquals(0.0f, -0.0f));
    assertNotEquals(floatZero, negativeFloatZero);
    expectThrows(AssertionError.class, () -> assertEquals(floatZero, negativeFloatZero));
  }

  @DataProvider
  public static Object[][] specialValues() {
    return new Object[][] {
      {Double.NaN}, {Double.POSITIVE_INFINITY}, {Double.NEGATIVE_INFINITY},
    };
  }

  @Test(dataProvider = "specialValues")
  public void aSpecialValueEqualsItself(double value) {
    Double boxed = value;
    float floatValue = (float) value;
    Float boxedFloat = floatValue;
    assertEquals(value, value);
    expectThrows(AssertionError.class, () -> assertNotEquals(value, value));
    assertEquals(boxed, value);
    expectThrows(AssertionError.class, () -> assertNotEquals(boxed, value));
    assertEquals(boxed, boxed);
    expectThrows(AssertionError.class, () -> assertNotEquals(boxed, boxed));
    assertEquals(floatValue, floatValue);
    expectThrows(AssertionError.class, () -> assertNotEquals(floatValue, floatValue));
    assertEquals(boxedFloat, boxedFloat);
    expectThrows(AssertionError.class, () -> assertNotEquals(boxedFloat, boxedFloat));
    assertNotEquals(value, 1.0);
    assertNotEquals(boxed, 1.0);
  }

  @Test
  public void oppositeInfinitiesDiffer() {
    assertNotEquals(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
    assertNotEquals(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY);
  }

  @Test
  public void differentValuesPass() {
    Object text = "a";
    Integer none = null;
    assertNotEquals(1L, 2);
    assertNotEquals(1, 1.5);
    assertNotEquals('a', 'b');
    assertNotEquals(true, false);
    assertNotEquals(Double.NaN, 1.0);
    assertNotEquals(LONG, 2);
    assertNotEquals(none, 1);
    assertNotEquals(text, 1);
    assertNotEquals("a", null);
  }
}
