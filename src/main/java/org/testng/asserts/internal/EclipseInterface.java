package org.testng.asserts.internal;

/**
 * The texts around the values in the failure messages.
 *
 * <p>The Eclipse plug-in does not use this class, but it parses the messages with its own regular
 * expressions. Do not change these texts without a change in the plug-in too.
 *
 * @since Aug 25, 2012
 */
public class EclipseInterface {
  public static final Character OPENING_CHARACTER = '[';
  public static final Character CLOSING_CHARACTER = ']';

  public static final String ASSERT_EQUAL_LEFT = "expected " + OPENING_CHARACTER;
  public static final String ASSERT_UNEQUAL_LEFT = "did not expect " + OPENING_CHARACTER;
  public static final String ASSERT_LEFT2 = "expected not same " + OPENING_CHARACTER;
  public static final String ASSERT_MIDDLE = CLOSING_CHARACTER + " but found " + OPENING_CHARACTER;
  public static final String ASSERT_RIGHT = Character.toString(CLOSING_CHARACTER);
}
