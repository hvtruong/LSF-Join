package lsfjoin.filter

import org.scalatest.funsuite.AnyFunSuite
import scala.util.Random
import java.lang.Long.bitCount

class GF2SolverTest extends AnyFunSuite {

  test("System with a unique solution") {
    val constraints = Seq(
      (1L, 1),
      (2L, 0),
      (4L, 1)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result == Seq(5L))
  }

  test("System with multiple solutions") {
    val constraints = Seq(
      (5L, 1),
      (3L, 0)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result.toSet == Set(3L, 4L))
  }

  test("System requiring row swapping") {
    val constraints = Seq(
      (2L, 0),
      (4L, 1),
      (1L, 1)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result == Seq(5L))
  }

  test("System with a free column before a pivot column") {
    val constraints = Seq(
      (2L, 1)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result.toSet == Set(2L, 3L, 6L, 7L))
  }

  test("Inconsistent system has no solutions") {
    val constraints = Seq(
      (3L, 0),
      (3L, 1)
    )

    assert(GF2Solver.solve(3, constraints).isEmpty)
  }

  test("Empty constraints produce all possible solutions") {
    val result = GF2Solver.solve(3, Seq.empty)

    assert(result.toSet == (0L until 8L).toSet)
  }

  test("Redundant equations do not change solutions") {
    val constraints = Seq(
      (1L, 1),
      (1L, 1),
      (2L, 0)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result.toSet == Set(1L, 5L))
  }

  test("Linearly dependent equations are handled correctly") {
    val constraints = Seq(
      (1L, 1),
      (2L, 0),
      (3L, 1)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result.toSet == Set(1L, 5L))
  }

  test("Gaussian elimination detects hidden contradictions") {
    val constraints = Seq(
      (1L, 1),
      (2L, 0),
      (3L, 0)
    )

    assert(GF2Solver.solve(3, constraints).isEmpty)
  }

  test("Zero equation with b equal to zero imposes no constraint") {
    val constraints = Seq(
      (0L, 0)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result.toSet == (0L until 8L).toSet)
  }

  test("Zero equation with b equal to one is inconsistent") {
    val constraints = Seq(
      (0L, 1)
    )

    assert(GF2Solver.solve(3, constraints).isEmpty)
  }

  test("Solutions contain no duplicates") {
    val constraints = Seq(
      (3L, 1)
    )

    val result = GF2Solver.solve(4, constraints)

    assert(result.size == 8)
    assert(result.size == result.distinct.size)
  }

  test("Every solution satisfies all constraints") {
    val constraints = Seq(
      (5L, 1),
      (3L, 0)
    )

    val result = GF2Solver.solve(3, constraints)

    assert(result.nonEmpty)

    assert(result.forall { x =>
      constraints.forall { case (a, b) =>
        (bitCount(a & x) + b) % 2 == 0
      }
    })
  }

  test("Changing equation order does not change solutions") {
    val constraints = Seq(
      (5L, 1),
      (3L, 0),
      (6L, 1)
    )

    val expected = GF2Solver.solve(3, constraints).toSet

    for (permutation <- constraints.permutations) {
      val result = GF2Solver.solve(3, permutation)

      assert(result.toSet == expected)
    }
  }

  test("Solver rejects invalid dimensions") {
    intercept[IllegalArgumentException] {
      GF2Solver.solve(0, Seq.empty)
    }

    intercept[IllegalArgumentException] {
      GF2Solver.solve(-1, Seq.empty)
    }

    intercept[IllegalArgumentException] {
      GF2Solver.solve(63, Seq.empty)
    }
  }

  test("Solver supports 62 binary variables") {
    val constraints = (0 until 62).map { j =>
      (1L << j, 1)
    }

    val result = GF2Solver.solve(62, constraints)

    assert(result == Seq((1L << 62) - 1L))
  }

  test("Solver matches brute-force search on random systems") {
    val random = new Random(42L)

    for {
      r <- 1 to 8
      trial <- 0 until 100
    } {
      val k = 1L << r
      val numConstraints = random.nextInt(2 * r + 1)

      val constraints = Seq.fill(numConstraints) {
        val a = random.nextInt(k.toInt).toLong
        val b = random.nextInt(2)

        (a, b)
      }

      val expected = (0L until k).filter { x =>
        constraints.forall { case (a, b) =>
          (bitCount(a & x) + b) % 2 == 0
        }
      }

      val actual = GF2Solver.solve(r, constraints)

      assert(
        actual.toSet == expected.toSet,
        s"Mismatch for r=$r, trial=$trial, constraints=$constraints"
      )

      assert(actual.size == expected.size)
    }
  }
}
