package test.assertion;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collection;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.Assert;
import org.testng.asserts.IAssert;
import org.testng.asserts.SoftAssert;

public class SoftAssertTest {

  @Test
  public void testOnSucceedAndFailureCalled() {
    final Collection<IAssert> succeed = new ArrayList<>();
    final Collection<IAssert> failures = new ArrayList<>();
    final SoftAssert sa =
        new SoftAssert() {
          @Override
          public void onAssertSuccess(IAssert assertCommand) {
            succeed.add(assertCommand);
          }

          @Override
          public void onAssertFailure(IAssert assertCommand, AssertionError ex) {
            failures.add(assertCommand);
          }
        };
    sa.assertTrue(true);
    sa.assertTrue(false);
    Assert.assertEquals(succeed.size(), 1, succeed.toString());
    Assert.assertEquals(failures.size(), 1, failures.toString());
  }

  @DataProvider(name = "messages")
  public Object[][] getMessages() {
    // A custom message is used as a prefix; a null message falls back to AssertJ's native
    // "Multiple Failures" aggregated report.
    return new Object[][] {{"msg", "msg"}, {null, "Multiple Failures"}};
  }

  @Test(dataProvider = "messages")
  public void testDefaultMessage(String actualMsg, String expectedToken) {
    try {
      final SoftAssert sa = new SoftAssert();
      sa.assertTrue(false);
      sa.assertAll(actualMsg);
      Assert.fail();
    } catch (AssertionError exc) {
      Assert.assertNotNull(exc.getMessage());
      Assert.assertTrue(exc.getMessage().contains(expectedToken), exc.getMessage());
      if (actualMsg != null) {
        // A custom message is reported as a prefix of the aggregated failure report.
        Assert.assertTrue(exc.getMessage().startsWith(actualMsg), exc.getMessage());
      }
    }
  }

  @Test
  public void testAssertAllCount() {
    String message = "My message";
    SoftAssert sa = new SoftAssert();
    sa.assertTrue(true);
    sa.assertTrue(false, message);
    try {
      sa.assertAll();
      Assert.fail("Exception expected");
    } catch (AssertionError e) {
      // Exactly one assertion failed, so the user message is reported exactly once. (Line counting
      // is avoided here because the delegated AssertJ failure messages span multiple lines.)
      String report = e.getMessage();
      Assert.assertTrue(report.contains(message), report);
      Assert.assertEquals(report.indexOf(message), report.lastIndexOf(message), report);
    }
  }

  private static final String hiddenMsg = "hidden msg";

  @Test(description = "GITHUB-1778", dataProvider = "dp")
  public void testRootCauseInSoftFail(Exception hiddenExc) {
    SoftAssert s = new SoftAssert();
    s.fail("soft assert with missing root cause", hiddenExc);
    AssertionError soft = Assert.expectThrows(AssertionError.class, s::assertAll);
    Assert.assertEquals(soft.getSuppressed().length, 1);
    Assert.assertSame(soft.getSuppressed()[0].getCause(), hiddenExc);
    assertThrowableContainsText(soft, hiddenMsg);
  }

  @DataProvider(name = "dp")
  public Object[][] getExceptions() {
    return new Object[][] {{new Exception(hiddenMsg)}, {new Exception(new Exception(hiddenMsg))}};
  }

  private static void assertThrowableContainsText(Throwable hard, String text) {
    StringWriter sw = new StringWriter();
    PrintWriter pw = new PrintWriter(sw);
    hard.printStackTrace(pw);
    String stackTrace = sw.toString();
    Assert.assertTrue(stackTrace.contains(text));
  }
}
