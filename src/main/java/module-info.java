/**
 * The assertion classes of TestNG.
 *
 * <p>{@code org.testng.asserts.internal} is not exported, because the public classes only use it in
 * their code. The public signatures have no AssertJ or opentest4j type, so no {@code requires} is
 * transitive.
 */
module org.testng.asserts {
  requires org.assertj.core;
  requires org.opentest4j;

  exports org.testng.asserts;
}
