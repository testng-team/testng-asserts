package test.asserttests;

import static org.testng.asserts.Assert.assertEquals;
import static org.testng.asserts.Assert.assertNotEquals;
import static org.testng.asserts.Assert.expectThrows;

import java.nio.file.Path;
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
