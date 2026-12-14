package lsfjoin.filter

import java.lang.Long.bitCount
import scala.collection.mutable.ArrayBuffer

object GF2Solver {

  def solve(
      r: Int,
      constraints: Seq[(Long, Int)]
  ): Seq[Long] = {

    require(r > 0 && r <= 62)

    val (rows, pivotColumns) = gaussianReduce(r, constraints)

    if (!checkConsistency(rows)) {
      Seq.empty
    } else {
      val freeColumns = getFreeColumns(r, pivotColumns)

      enumerateSolutions(rows, pivotColumns, freeColumns)
    }
  }

  private def gaussianReduce(
      r: Int,
      constraints: Seq[(Long, Int)]
  ): (Array[(Long, Int)], Seq[Int]) = {

    val rows = constraints.toArray
    val pivotColumns = ArrayBuffer.empty[Int]

    var pivotRow = 0

    for (j <- 0 until r if pivotRow < rows.length) {
      // First row index with 1 at col_j
      val pivotIndex = (pivotRow until rows.length).find { i =>
        getA(rows(i)._1, j) == 1
      }

      // Eliminate all other 1 at col_j with bitwise XOR
      pivotIndex match {
        case Some(row) =>
          swapRows(rows, pivotRow, row)
          eliminateColumn(rows, pivotRow, j)

          pivotColumns += j
          pivotRow += 1

        case None =>
      }
    }

    (rows, pivotColumns.toVector)
  }

  private def getA(a: Long, col_i: Int): Long = {
    ((a >>> col_i) & 1L)
  }

  private def swapRows(
      rows: Array[(Long, Int)],
      firstRow: Int,
      secondRow: Int
  ): Unit = {
    val temp = rows(firstRow)
    rows(firstRow) = rows(secondRow)
    rows(secondRow) = temp
  }

  private def checkConsistency(
      rows: Array[(Long, Int)]
  ): Boolean = {
    !rows.exists { case (a, b) =>
      a == 0L && b == 1
    }
  }

  private def eliminateColumn(
      rows: Array[(Long, Int)],
      pivotRow: Int,
      col_i: Int
  ): Unit = {

    val (pivotA, pivotB) = rows(pivotRow)

    for (row <- rows.indices if row != pivotRow) {
      val (a, b) = rows(row)

      if (getA(a, col_i) == 1L) {
        rows(row) = (a ^ pivotA, b ^ pivotB)
      }
    }
  }

  private def getFreeColumns(
      r: Int,
      pivotColumns: Seq[Int]
  ): Seq[Int] = {

    val pivotSet = pivotColumns.toSet

    (0 until r).filterNot(pivotSet.contains)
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
        val assignment = assignFreeVariables(
          combination,
          freeColumns
        )

        resolveAssignment(assignment, rows, pivotColumns)
      }
      .toVector
  }

  private def assignFreeVariables(
      combination: Long,
      freeColumns: Seq[Int]
  ): Long = {

    var assignment = 0L

    for ((column, bitIndex) <- freeColumns.zipWithIndex) {
      val bit = (combination >> bitIndex) & 1L

      assignment |= bit << column
    }

    assignment
  }

  private def resolveAssignment(
      assignment: Long,
      rows: Array[(Long, Int)],
      pivotColumns: Seq[Int]
  ): Long = {

    var solution = assignment

    for ((column, rowIndex) <- pivotColumns.zipWithIndex) {
      val (a, b) = rows(rowIndex)

      val parity = bitCount(a & solution) % 2
      val pivotValue = b ^ parity

      solution |= pivotValue.toLong << column
    }

    solution
  }
}
