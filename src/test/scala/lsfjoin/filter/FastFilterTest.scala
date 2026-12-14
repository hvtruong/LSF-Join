package lsfjoin.filter

import org.scalatest.funsuite.AnyFunSuite
import scala.util.Random

class FastFilterTest extends AnyFunSuite {

  private val config = FilterConfig(r = 5, m = 2, seed = 42L)

  test("Empty node set survives all filters") {
    val result = FastFilter.filter(Set.empty[String], config)

    assert(result.toSet == (0L until config.k).toSet)
  }

  test("Single node matches NaiveFilter") {
    val nodes = Set("apple")

    assert(
      FastFilter.filter(nodes, config).toSet ==
        NaiveFilter.filter(nodes, config).toSet
    )
  }

  test("Multiple nodes match NaiveFilter") {
    val nodes = Set("apple", "banana", "orange")

    assert(
      FastFilter.filter(nodes, config).toSet ==
        NaiveFilter.filter(nodes, config).toSet
    )
  }

  test("All surviving filter IDs are valid") {
    val nodes = Set("apple", "banana")
    val result = FastFilter.filter(nodes, config)

    assert(result.forall(i => i >= 0L && i < config.k))
  }

  test("No duplicate filter IDs") {
    val nodes = Set("apple", "banana")
    val result = FastFilter.filter(nodes, config)

    assert(result.size == result.distinct.size)
  }

  test("Filtering is deterministic") {
    val nodes = Set("apple", "banana", "orange")

    assert(
      FastFilter.filter(nodes, config).toSet ==
        FastFilter.filter(nodes, config).toSet
    )
  }

  test("Adding nodes cannot increase surviving filters") {
    val nodes = Set("apple", "banana")

    val before = FastFilter.filter(nodes, config).toSet
    val after = FastFilter.filter(nodes + "orange", config).toSet

    assert(after.subsetOf(before))
  }

  test("Combined filters equal intersection of individual filters") {
    val first = FastFilter.filter(Set("apple"), config).toSet
    val second = FastFilter.filter(Set("banana"), config).toSet

    val combined =
      FastFilter.filter(Set("apple", "banana"), config).toSet

    assert(combined == first.intersect(second))
  }

  test("FastFilter matches NaiveFilter across configurations") {
    val nodes = Set("apple", "banana", "orange")

    for {
      r <- 1 to 8
      m <- 1 to 4
      seed <- 0L until 10L
    } {
      val config = FilterConfig(r, m, seed)

      assert(
        FastFilter.filter(nodes, config).toSet ==
          NaiveFilter.filter(nodes, config).toSet,
        s"Mismatch for r=$r, m=$m, seed=$seed"
      )
    }
  }

  test("FastFilter matches NaiveFilter on random node sets") {
    val random = new Random(42L)
    val universe = (0 until 20).map(i => s"node$i")

    for (trial <- 0 until 100) {
      val nodes = random
        .shuffle(universe)
        .take(random.nextInt(universe.size + 1))
        .toSet

      val config = FilterConfig(
        r = random.nextInt(8) + 1,
        m = random.nextInt(4) + 1,
        seed = random.nextLong()
      )

      val fast = FastFilter.filter(nodes, config)
      val naive = NaiveFilter.filter(nodes, config)

      assert(fast.toSet == naive.toSet, s"Mismatch at trial $trial")
      assert(fast.size == naive.size)
    }
  }
}
