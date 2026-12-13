package lsfjoin.filter

import scala.collection.mutable.ArrayBuffer

object GF2Solver {

  def solve(
      r: Int,
      constraints: Seq[(Long, Int)]
  ): Seq[Long] = {

    require(r > 0 && r <= 62)

    val (rows, pivotColumns) = gaussianReduce(r, constraints)

    if (!checkConsistency(rows)) {
      return Seq.empty
    }

    val freeColumns = getFreeColumns(r, pivotColumns)

    enumerateSolutions(rows, pivotColumns, freeColumns)
  }

  private def gaussianReduce(
      r: Int,
      constraints: Seq[(Long, Int)]
  ): (Array[(Long, Int)], Seq[Int]) = {

    val rows = constraints.toArray
    val pivotColumns = ArrayBuffer.empty[Int]

    var pivotRow = 0

    for (col <- 0 until r if pivotRow < rows.length) {

      val mask = 1L << col

      val pivot = (pivotRow until rows.length).find { i =>
        (rows(i)._1 & mask) != 0L
      }

      pivot.foreach { i =>
        val temp = rows(pivotRow)
        rows(pivotRow) = rows(i)
        rows(i) = temp

        val (pivotCoefficients, pivotRhs) = rows(pivotRow)

        for (j <- rows.indices if j != pivotRow) {

          val (coefficients, rhs) = rows(j)

          if ((coefficients & mask) != 0L) {
            rows(j) = (
              coefficients ^ pivotCoefficients,
              rhs ^ pivotRhs
            )
          }
        }

        pivotColumns += col
        pivotRow += 1
      }
    }

    (rows, pivotColumns.toVector)
  }

  private def checkConsistency(
      rows: Array[(Long, Int)]
  ): Boolean = {

    !rows.exists { case (coefficients, rhs) =>
      coefficients == 0L && rhs == 1
    }
  }

  private def getFreeColumns(
      r: Int,
      pivotColumns: Seq[Int]
  ): Seq[Int] = {

    val pivots = pivotColumns.toSet

    (0 until r).filterNot(pivots.contains)
  }

  private def enumerateSolutions(
      rows: Array[(Long, Int)],
      pivotColumns: Seq[Int],
      freeColumns: Seq[Int]
  ): Seq[Long] = {

    val numAssignments = 1L << freeColumns.size

    Iterator
      .iterate(0L)(_ + 1L)
      .takeWhile(_ < numAssignments)
      .map { combination =>
        var assignment = 0L

        for ((col, i) <- freeColumns.zipWithIndex) {
          if ((combination & (1L << i)) != 0L) {
            assignment |= 1L << col
          }
        }

        resolveAssignment(assignment, rows, pivotColumns)
      }
      .toVector
  }

  private def resolveAssignment(
      assignment: Long,
      rows: Array[(Long, Int)],
      pivotColumns: Seq[Int]
  ): Long = {

    var solution = assignment

    for ((col, i) <- pivotColumns.zipWithIndex) {

      val (coefficients, rhs) = rows(i)

      val parity =
        java.lang.Long.bitCount(coefficients & solution) % 2

      val value = rhs ^ parity

      if (value == 1) {
        solution |= 1L << col
      }
    }

    solution
  }
}
