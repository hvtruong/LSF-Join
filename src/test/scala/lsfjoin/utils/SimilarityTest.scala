package lsfjoin.utils

import org.scalatest.funsuite.AnyFunSuite
import lsfjoin.utils.Similarity

class SimilarityTest extends AnyFunSuite {

  private val tolerance = 1e-10

  test("Identical sets have similarity 1") {
    val a = Set("a", "b", "c")

    assert(math.abs(Similarity.cosine(a, a) - 1.0) < tolerance)
  }

  test("Disjoint sets have similarity 0") {
    val a = Set("a", "b")
    val b = Set("c", "d")

    assert(Similarity.cosine(a, b) == 0.0)
  }

  test("Partially overlapping sets") {
    val a = Set("a", "b", "c")
    val b = Set("b", "c", "d")

    val expected = 2.0 / 3.0

    assert(math.abs(Similarity.cosine(a, b) - expected) < tolerance)
  }

  test("Sets of different sizes") {
    val a = Set("a", "b")
    val b = Set("a", "b", "c", "d")

    val expected = 2.0 / math.sqrt(8.0)

    assert(math.abs(Similarity.cosine(a, b) - expected) < tolerance)
  }

  test("Cosine similarity is symmetric") {
    val a = Set("a", "b")
    val b = Set("b", "c", "d")

    assert(
      math.abs(
        Similarity.cosine(a, b) - Similarity.cosine(b, a)
      ) < tolerance
    )
  }

  test("One empty set produces similarity 0") {
    val a = Set("a", "b")
    val b = Set.empty[String]

    assert(Similarity.cosine(a, b) == 0.0)
    assert(Similarity.cosine(b, a) == 0.0)
  }

  test("Two empty sets produce similarity 0") {
    val a = Set.empty[String]

    assert(Similarity.cosine(a, a) == 0.0)
  }

  test("Integer features are supported") {
    val a = Set(1, 2, 3)
    val b = Set(2, 3, 4)

    assert(
      math.abs(Similarity.cosine(a, b) - 2.0 / 3.0) < tolerance
    )
  }
}
