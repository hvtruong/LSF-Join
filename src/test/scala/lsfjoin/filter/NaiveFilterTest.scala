package lsfjoin.filter

import org.scalatest.funsuite.AnyFunSuite
import java.lang.Long.bitCount

class NaiveFilterTest extends AnyFunSuite {

  private val config = FilterConfig(r = 5, m = 2, seed = 42L)

  test("Empty set survives all filters") {
    val result = NaiveFilter.filter(Set.empty[String], config)

    assert(result == (0L until config.k).toVector)
  }

  test("Surviving filter IDs are within the valid range") {
    val result = NaiveFilter.filter(Set("apple"), config)

    assert(result.forall(i => i >= 0 && i < config.k))
  }

  test("Surviving filter IDs contain no duplicates") {
    val result = NaiveFilter.filter(Set("apple"), config)

    assert(result.size == result.distinct.size)
  }

  test("Filtering is deterministic") {
    val nodes = Set("apple", "banana")

    val result1 = NaiveFilter.filter(nodes, config)
    val result2 = NaiveFilter.filter(nodes, config)

    assert(result1 == result2)
  }

  test("Surviving filters satisfy all constraints") {
    val nodes = Set("apple", "banana")

    val constraints = nodes.toSeq.flatMap { node =>
      config.generateConstraints(node)
    }

    val result = NaiveFilter.filter(nodes, config)

    assert(result.forall { i =>
      constraints.forall { case (a_j, b_j) =>
        (bitCount(a_j & i) + b_j) % 2 == 0
      }
    })
  }

  test("Rejected filters violate at least one constraint") {
    val nodes = Set("apple", "banana")

    val constraints = nodes.toSeq.flatMap { node =>
      config.generateConstraints(node)
    }

    val surviving = NaiveFilter.filter(nodes, config).toSet

    val rejected = (0L until config.k).filterNot(surviving.contains)

    assert(rejected.forall { i =>
      constraints.exists { case (a_j, b_j) =>
        (bitCount(a_j & i) + b_j) % 2 != 0
      }
    })
  }

  test("Adding nodes cannot introduce new surviving filters") {
    val result1 = NaiveFilter
      .filter(
        Set("apple"),
        config
      )
      .toSet

    val result2 = NaiveFilter
      .filter(
        Set("apple", "banana"),
        config
      )
      .toSet

    assert(result2.subsetOf(result1))
  }

  test("Combined nodes survive the intersection of individual filters") {
    val apple = NaiveFilter
      .filter(
        Set("apple"),
        config
      )
      .toSet

    val banana = NaiveFilter
      .filter(
        Set("banana"),
        config
      )
      .toSet

    val combined = NaiveFilter
      .filter(
        Set("apple", "banana"),
        config
      )
      .toSet

    assert(combined == apple.intersect(banana))
  }
}
