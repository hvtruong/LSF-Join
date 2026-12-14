package lsfjoin.utils

import org.scalatest.funsuite.AnyFunSuite
import lsfjoin.utils.GF2Utils._

class GF2UtilsTest extends AnyFunSuite {

  test("getA retrieves the correct bit") {
    val a = 13L

    assert(getA(a, 0) == 1L)
    assert(getA(a, 1) == 0L)
    assert(getA(a, 2) == 1L)
    assert(getA(a, 3) == 1L)
  }

  test("getA returns zero for unset bits") {
    assert(getA(0L, 0) == 0L)
    assert(getA(5L, 4) == 0L)
  }

  test("getA supports high bit positions") {
    val a = 1L << 61

    assert(getA(a, 61) == 1L)
    assert(getA(a, 60) == 0L)
  }

  test("setA sets a bit to one") {
    assert(setA(0L, 0, 1L) == 1L)
    assert(setA(0L, 2, 1L) == 4L)
    assert(setA(5L, 1, 1L) == 7L)
  }

  test("setA clears a bit") {
    assert(setA(7L, 0, 0L) == 6L)
    assert(setA(7L, 1, 0L) == 5L)
    assert(setA(7L, 2, 0L) == 3L)
  }

  test("setA preserves other bits") {
    val a = 13L
    val result = setA(a, 1, 1L)

    for (j <- 0 until 62 if j != 1) {
      assert(getA(result, j) == getA(a, j))
    }
  }

  test("setA does not change an already assigned bit") {
    assert(setA(5L, 0, 1L) == 5L)
    assert(setA(5L, 1, 0L) == 5L)
  }

  test("getA retrieves values assigned by setA") {
    for {
      j <- 0 until 62
      value <- Seq(0L, 1L)
    } {
      val a = setA(13L, j, value)

      assert(getA(a, j) == value)
    }
  }

  test("dotProduct with zero vector returns zero") {
    assert(dotProduct(0L, 7L) == 0)
    assert(dotProduct(7L, 0L) == 0)
  }

  test("dotProduct of disjoint binary vectors returns zero") {
    assert(dotProduct(5L, 2L) == 0)
  }

  test("dotProduct with odd overlap returns one") {
    assert(dotProduct(5L, 4L) == 1)
    assert(dotProduct(7L, 7L) == 1)
  }

  test("dotProduct with even overlap returns zero") {
    assert(dotProduct(5L, 5L) == 0)
    assert(dotProduct(7L, 3L) == 0)
  }

  test("dotProduct is symmetric") {
    for {
      a <- 0L until 16L
      x <- 0L until 16L
    } {
      assert(dotProduct(a, x) == dotProduct(x, a))
    }
  }

  test("dotProduct matches explicit vector multiplication") {
    for {
      a <- 0L until 32L
      x <- 0L until 32L
    } {
      val expected = (0 until 5).map { j =>
        getA(a, j) * getA(x, j)
      }.sum % 2

      assert(dotProduct(a, x) == expected)
    }
  }
}