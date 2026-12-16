package lsfjoin.utils

import java.lang.Long.bitCount

object GF2Utils {

  def getA(a: Long, j: Int): Long = {
    (a >>> j) & 1L
  }

  def setA(a: Long, j: Int, value: Long): Long = {
    val mask = 1L << j

    (a & ~mask) | (value << j)
  }

  def dotProduct(a: Long, x: Long): Int = {
    bitCount(a & x) % 2
  }
}
