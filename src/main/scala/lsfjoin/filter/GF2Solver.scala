package lsfjoin.filter

import lsfjoin.utils.GF2Utils._
import scala.collection.mutable.ArrayBuffer

object GF2Solver {

  private type Equation = (Long, Int)

  def solve(
      r: Int,
      constraints: Seq[(Long, Int)]
  ): Seq[Long] = {

    require(r > 0 && r <= 62)

    val (rows, pivotColumns) = gaussianReduce(r, constraints)

    if (!isConsistent(rows)) {
      Seq.empty
    } else {
      val freeColumns = getFreeColumns(r, pivotColumns)

      enumerateSolutions(rows, pivotColumns, freeColumns)
    }
  }

  private def gaussianReduce(
      r: Int,
      constraints: Seq[Equation]
  ): (Array[Equation], Seq[Int]) = {

    val rows = constraints.toArray
    val pivotColumns = ArrayBuffer.empty[Int]

    var pivotRow = 0

    for (j <- 0 until r if pivotRow < rows.length) {

      val pivotIndex = (pivotRow until rows.length).find { i =>
        getA(rows(i)._1, j) == 1L
      }

      pivotIndex match {
        case Some(i) =>
          swapRows(rows, pivotRow, i)
          eliminateColumn(rows, pivotRow, j)

          pivotColumns += j
          pivotRow += 1

        case None =>
      }
    }

    (rows, pivotColumns.toVector)
  }

  private def eliminateColumn(
      rows: Array[Equation],
      pivotRow: Int,
      j: Int
  ): Unit = {

    val pivot = rows(pivotRow)

    for (i <- rows.indices if i != pivotRow) {
      val (a, _) = rows(i)

      if (getA(a, j) == 1L) {
        rows(i) = addRows(rows(i), pivot)
      }
    }
  }

  private def isConsistent(rows: Array[Equation]): Boolean = {
    !rows.exists { case (a, b) =>
      a == 0L && b == 1
    }
  }

  private def getFreeColumns(
      r: Int,
      pivotColumns: Seq[Int]
  ): Seq[Int] = {
    (0 until r).filterNot(pivotColumns.contains)
  }

  private def enumerateSolutions(
      rows: Array[Equation],
      pivotColumns: Seq[Int],
      freeColumns: Seq[Int]
  ): Seq[Long] = {

    val numAssignments = 1L << freeColumns.size

    Iterator
      .iterate(0L)(_ + 1L)
      .takeWhile(_ < numAssignments)
      .map { combination =>
        val assignment = assignFreeVariables(combination, freeColumns)

        assignPivotVariables(assignment, rows, pivotColumns)
      }
      .toVector
  }

  private def assignFreeVariables(
      combination: Long,
      freeColumns: Seq[Int]
  ): Long = {

    var assignment = 0L

    for ((j, i) <- freeColumns.zipWithIndex) {
      val value = getA(combination, i)

      assignment = setA(assignment, j, value)
    }

    assignment
  }

  private def assignPivotVariables(
      assignment: Long,
      rows: Array[Equation],
      pivotColumns: Seq[Int]
  ): Long = {

    var solution = assignment

    for ((j, i) <- pivotColumns.zipWithIndex) {
      val (a, b) = rows(i)

      val value = b ^ dotProduct(a, solution)

      solution = setA(solution, j, value.toLong)
    }

    solution
  }

  private def addRows(
      first: Equation,
      second: Equation
  ): Equation = {

    val (a1, b1) = first
    val (a2, b2) = second

    (a1 ^ a2, b1 ^ b2)
  }

  private def swapRows(
      rows: Array[Equation],
      i: Int,
      j: Int
  ): Unit = {

    val temp = rows(i)
    rows(i) = rows(j)
    rows(j) = temp
  }
}
