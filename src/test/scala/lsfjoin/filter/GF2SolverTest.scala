package lsfjoin.filter

import org.scalatest.funsuite.AnyFunSuite

class GF2SolverTest extends AnyFunSuite {

  test("Solve a system with a unique solution") {
    val constraints = Seq(
      (1L, 1),
      (2L, 0),
      (4L, 1)
    )

    assert(GF2Solver.solve(3, constraints).toSet == Set(5L))
  }

  test("Solve a system with multiple solutions") {
    val constraints = Seq(
      (5L, 1),
      (3L, 0)
    )

    assert(GF2Solver.solve(3, constraints).toSet == Set(3L, 4L))
  }

  test("Return no solutions for an inconsistent system") {
    val constraints = Seq(
      (3L, 0),
      (3L, 1)
    )

    assert(GF2Solver.solve(3, constraints).isEmpty)
  }

  test("Return all possible assignments when there are no constraints") {
    assert(
      GF2Solver.solve(3, Seq.empty).toSet ==
        (0L until 8L).toSet
    )
  }

  test("Handle redundant equations") {
    val constraints = Seq(
      (1L, 1),
      (1L, 1),
      (2L, 0)
    )

    assert(GF2Solver.solve(3, constraints).toSet == Set(1L, 5L))
  }

  test("Handle linearly dependent equations") {
    val constraints = Seq(
      (1L, 1),
      (2L, 0),
      (3L, 1)
    )

    assert(GF2Solver.solve(3, constraints).toSet == Set(1L, 5L))
  }

  test("Detect contradictions after elimination") {
    val constraints = Seq(
      (1L, 1),
      (2L, 0),
      (3L, 0)
    )

    assert(GF2Solver.solve(3, constraints).isEmpty)
  }

  test("Handle a zero row with zero RHS") {
    assert(
      GF2Solver.solve(3, Seq((0L, 0))).toSet ==
        (0L until 8L).toSet
    )
  }

  test("Handle a zero row with nonzero RHS") {
    assert(GF2Solver.solve(3, Seq((0L, 1))).isEmpty)
  }

  test("Return solutions without duplicates") {
    val solutions = GF2Solver.solve(4, Seq((3L, 1)))

    assert(solutions.size == 8)
    assert(solutions.size == solutions.distinct.size)
  }

  test("Match brute-force enumeration on random systems") {
    val random = new scala.util.Random(42L)

    for (r <- 1 to 8; trial <- 1 to 100) {
      val k = 1L << r
      val numConstraints = random.nextInt(2 * r + 1)

      val constraints = (0 until numConstraints).map { _ =>
        (random.nextInt(k.toInt).toLong, random.nextInt(2))
      }

      val expected = (0L until k).filter { x =>
        constraints.forall { case (row, rhs) =>
          java.lang.Long.bitCount(row & x) % 2 == rhs
        }
      }.toSet

      val actual = GF2Solver.solve(r, constraints)

      assert(actual.toSet == expected)
      assert(actual.size == expected.size)
    }
  }
}
