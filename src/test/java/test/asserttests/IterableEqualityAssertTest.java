package test.asserttests;

import static org.testng.asserts.Assert.assertEquals;
import static org.testng.asserts.Assert.assertNotEquals;
import static org.testng.asserts.Assert.expectThrows;

import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import org.testng.annotations.Test;

public class IterableEqualityAssertTest {

  /** Both iterate over "a" and "b", but only one is absolute. */
  @Test(description = "GITHUB-9")
  public void pathsWithTheSameElementsCanDiffer() {
    Path relative = Path.of("a", "b");
    Path absolute = relative.getFileSystem().getPath("/", "a", "b");
    assertNotEquals(absolute, relative);
    expectThrows(AssertionError.class, () -> assertEquals(absolute, relative));
    assertEquals(relative, Path.of("a/b"));
    expectThrows(AssertionError.class, () -> assertNotEquals(relative, Path.of("a/b")));
  }

  @Test(description = "GITHUB-17")
  public void equalIterablesCanHaveAnotherOrder() {
    assertEquals(new UnorderedPair(1, 2), new UnorderedPair(2, 1));
    expectThrows(
        AssertionError.class,
        () -> assertNotEquals(new UnorderedPair(1, 2), new UnorderedPair(2, 1)));
    AssertionError error =
        expectThrows(
            AssertionError.class,
            () -> assertEquals(new UnorderedPair(1, 2), new UnorderedPair(1, 3), "my message"));
    assertEquals(error.getMessage().startsWith("my message"), true, error.getMessage());
  }

  @Test
  public void iterablesWithoutEqualsCompareTheirElements() {
    Iterable<Integer> first = () -> List.of(1, 2).iterator();
    Iterable<Integer> same = () -> List.of(1, 2).iterator();
    Iterable<Integer> longer = () -> List.of(1, 2, 3).iterator();
    assertEquals(first, same);
    expectThrows(AssertionError.class, () -> assertNotEquals(first, same));
    assertNotEquals(first, longer);
    expectThrows(AssertionError.class, () -> assertEquals(first, longer));
  }

  @Test
  public void anIterableAndACollectionCompareTheirElements() {
    Iterable<Integer> list = List.of(1, 2);
    assertEquals(new UnorderedPair(1, 2), list);
    expectThrows(AssertionError.class, () -> assertEquals(new UnorderedPair(2, 1), list));
  }

  /** The result must not depend on which of the two values is the actual one. */
  @Test
  public void equalsDefinedByOnlyOneIterableIsNotUsed() {
    Iterable<Integer> equalToAll = new EqualToAll(1, 2);
    Iterable<Integer> sameElements = () -> List.of(1, 2).iterator();
    Iterable<Integer> otherOrder = () -> List.of(2, 1).iterator();
    assertEquals(equalToAll, sameElements);
    assertEquals(sameElements, equalToAll);
    assertNotEquals(equalToAll, otherOrder);
    assertNotEquals(otherOrder, equalToAll);
    expectThrows(AssertionError.class, () -> assertEquals(equalToAll, otherOrder));
    expectThrows(AssertionError.class, () -> assertEquals(otherOrder, equalToAll));
  }

  /** A date equals the timestamp of the same instant, but that timestamp does not equal the date. */
  @Test
  public void elementsEqualInOneDirectionOnlyAreNotEqual() {
    List<Date> date = List.of(new Date(0));
    List<Date> timestamp = List.of(new Timestamp(0));
    assertInequality(date, timestamp);
    assertInequality(timestamp, date);
  }

  private static void assertInequality(List<Date> first, List<Date> second) {
    Iterable<Date> firstIterable = first::iterator;
    Iterable<Date> secondIterable = second::iterator;
    expectThrows(AssertionError.class, () -> assertEquals(firstIterable, secondIterable));
    assertNotEquals(firstIterable, secondIterable);
    expectThrows(AssertionError.class, () -> assertEquals(first.iterator(), second.iterator()));
    assertNotEquals(first.iterator(), second.iterator());
    expectThrows(AssertionError.class, () -> assertEquals(first, second));
    assertNotEquals(first, second);
  }

  @Test
  public void iteratorsWithTheSameElementsAreEqual() {
    expectThrows(
        AssertionError.class,
        () -> assertNotEquals(List.of(1, 2).iterator(), List.of(1, 2).iterator()));
  }

  @Test
  public void iteratorsOfDifferentLengthsAreNotEqual() {
    assertNotEquals(List.of(1).iterator(), List.of(1, 2).iterator());
    assertNotEquals(List.of(1, 2).iterator(), List.of(1).iterator());
  }

  @Test
  public void aNullIterableEqualsOnlyNull() {
    Iterable<Integer> none = null;
    assertNotEquals(none, new UnorderedPair(1, 2));
    expectThrows(AssertionError.class, () -> assertNotEquals(none, none));
  }

  private static final class EqualToAll implements Iterable<Integer> {
    private final List<Integer> elements;

    private EqualToAll(Integer... elements) {
      this.elements = List.of(elements);
    }

    @Override
    public Iterator<Integer> iterator() {
      return elements.iterator();
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Iterable;
    }

    @Override
    public int hashCode() {
      return 0;
    }
  }

  private static final class UnorderedPair implements Iterable<Integer> {
    private final int first;
    private final int second;

    private UnorderedPair(int first, int second) {
      this.first = first;
      this.second = second;
    }

    @Override
    public Iterator<Integer> iterator() {
      return List.of(first, second).iterator();
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof UnorderedPair)) {
        return false;
      }
      UnorderedPair pair = (UnorderedPair) other;
      return (first == pair.first && second == pair.second)
          || (first == pair.second && second == pair.first);
    }

    @Override
    public int hashCode() {
      return first + second;
    }
  }
}
