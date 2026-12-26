package org.testng.asserts;

import java.util.List;
import org.assertj.core.api.DefaultAssertionErrorCollector;
import org.assertj.core.error.AssertionErrorCreator;
import org.opentest4j.MultipleFailuresError;

/**
 * When an assertion fails, don't throw an exception but record the failure. Calling {@code
 * assertAll()} will cause an exception to be thrown if at least one assertion failed.
 *
 * <p>Failures are collected and aggregated by AssertJ, so {@code assertAll()} reports them using
 * AssertJ's native multiple-failures format.
 */
public class SoftAssert extends Assertion {
  // What SoftAssertions of AssertJ uses to collect the failures. That class also needs Byte Buddy,
  // which AssertJ declares as an optional module, so a linked image does not have it.
  private final DefaultAssertionErrorCollector failures = new DefaultAssertionErrorCollector();

  @Override
  protected void doAssert(IAssert<?> a) {
    onBeforeAssert(a);
    try {
      a.doAssert();
      onAssertSuccess(a);
    } catch (AssertionError ex) {
      onAssertFailure(a, ex);
      failures.collectAssertionError(ex);
    } finally {
      onAfterAssert(a);
    }
  }

  public void assertAll() {
    assertAll(null);
  }

  public void assertAll(String message) {
    List<AssertionError> collected = failures.assertionErrorsCollected();
    if (collected.isEmpty()) {
      return;
    }
    AssertionError e = new AssertionErrorCreator().multipleSoftAssertionsError(collected);
    // AssertJ keeps each failure in MultipleFailuresError#getFailures() but does not wire them
    // into the stack trace. Expose them (and their root causes) as suppressed exceptions so the
    // underlying failure details are still surfaced by standard tooling (see GITHUB-1778).
    if (e instanceof MultipleFailuresError) {
      for (Throwable failure : ((MultipleFailuresError) e).getFailures()) {
        e.addSuppressed(failure);
      }
    }
    if (message == null) {
      throw e;
    }
    throw new AssertionError(message + System.lineSeparator() + e.getMessage(), e);
  }
}
