package lsfjoin.baseline

import org.apache.spark.{SparkConf, SparkContext}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AnyFunSuite
import lsfjoin.utils.Similarity._

class InvertedIndexJoinTest extends AnyFunSuite with BeforeAndAfterAll {

  private var sc: SparkContext = _
  private val tolerance = 1e-10

  override def beforeAll(): Unit = {
    super.beforeAll()

    val conf = new SparkConf()
      .setMaster("local[2]")
      .setAppName("InvertedIndexJoinTest")
      .set("spark.ui.enabled", "false")

    sc = new SparkContext(conf)
    sc.setLogLevel("ERROR")
  }

  override def afterAll(): Unit = {
    try {
      if (sc != null) sc.stop()
    } finally {
      super.afterAll()
    }
  }

  test("returns correct similar pairs") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b", "c")),
        (1L, Set("a", "b", "d")),
        (2L, Set("x", "y")),
        (3L, Set("a", "b", "c"))
      )
    )

    val result = InvertedIndexJoin.join(input, 0.6).collect()

    val expected = Map(
      (0L, 1L) -> (2.0 / 3.0),
      (0L, 3L) -> 1.0,
      (1L, 3L) -> (2.0 / 3.0)
    )

    assert(result.length == expected.size)

    result.foreach { case (id1, id2, score) =>
      assert(expected.contains((id1, id2)))
      assert(math.abs(score - expected((id1, id2))) < tolerance)
    }

    assert(result.map { case (id1, id2, _) =>
      (id1, id2)
    }.toSet == expected.keySet)
  }

  test("removes duplicate pairs sharing multiple features") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b", "c")),
        (1L, Set("a", "b", "c"))
      )
    )

    val result = InvertedIndexJoin.join(input, 0.5).collect()

    assert(result.length == 1)
    assert(result.head == (0L, 1L, 1.0))
  }

  test("excludes self-pairs and reversed pairs") {
    val input = sc.parallelize(
      Seq(
        (5L, Set("a")),
        (2L, Set("a")),
        (9L, Set("a"))
      )
    )

    val result = InvertedIndexJoin.join(input, 1.0).collect()

    assert(result.length == 3)
    assert(
      result.toSet == Set(
        (2L, 5L, 1.0),
        (2L, 9L, 1.0),
        (5L, 9L, 1.0)
      )
    )
  }

  test("excludes disjoint sets") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b")),
        (1L, Set("c", "d"))
      )
    )

    assert(InvertedIndexJoin.join(input, 0.1).count() == 0)
  }

  test("includes pairs exactly at the threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b")),
        (1L, Set("a", "c"))
      )
    )

    val result = InvertedIndexJoin.join(input, 0.5).collect()

    assert(result.length == 1)
    assert(result.head == (0L, 1L, 0.5))
  }

  test("excludes candidates below the threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b")),
        (1L, Set("a", "c"))
      )
    )

    assert(InvertedIndexJoin.join(input, 0.6).count() == 0)
  }

  test("returns no pairs for a single record") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b"))
      )
    )

    assert(InvertedIndexJoin.join(input, 0.5).count() == 0)
  }

  test("returns no pairs for an empty dataset") {
    val input = sc.emptyRDD[(Long, Set[String])]

    assert(InvertedIndexJoin.join(input, 0.5).count() == 0)
  }

  test("rejects non-positive thresholds") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a")),
        (1L, Set("b"))
      )
    )

    intercept[IllegalArgumentException] {
      InvertedIndexJoin.join(input, 0.0)
    }

    intercept[IllegalArgumentException] {
      InvertedIndexJoin.join(input, -0.1)
    }
  }

  test("matches ExactJoin using cosine similarity") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b", "c")),
        (1L, Set("a", "b", "d")),
        (2L, Set("x", "y")),
        (3L, Set("a", "c")),
        (4L, Set("a", "b", "c", "d"))
      )
    )

    for (threshold <- Seq(0.1, 0.3, 0.5, 0.7, 1.0)) {
      val expected = ExactJoin.join(input, threshold).collect()
      val actual = InvertedIndexJoin.join(input, threshold).collect()

      assert(actual.length == expected.length)
      assert(actual.toSet == expected.toSet)
    }
  }

  test("matches ExactJoin using Jaccard similarity") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b", "c")),
        (1L, Set("a", "b", "d")),
        (2L, Set("x", "y")),
        (3L, Set("a", "c")),
        (4L, Set("a", "b", "c", "d"))
      )
    )

    for (threshold <- Seq(0.1, 0.3, 0.5, 0.7, 1.0)) {
      val expected =
        ExactJoin.join(input, threshold, jaccard).collect()

      val actual =
        InvertedIndexJoin.join(input, threshold, jaccard).collect()

      assert(actual.length == expected.length)
      assert(actual.toSet == expected.toSet)
    }
  }
}
