package lsfjoin.baseline

import org.apache.spark.{SparkConf, SparkContext}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AnyFunSuite

class ExactJoinTest extends AnyFunSuite with BeforeAndAfterAll {

  private var sc: SparkContext = _
  private val tolerance = 1e-10

  override def beforeAll(): Unit = {
    super.beforeAll()

    val conf = new SparkConf()
      .setMaster("local[2]")
      .setAppName("ExactJoinTest")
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

  test("returns all pairs meeting the similarity threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b", "c")),
        (1L, Set("a", "b", "d")),
        (2L, Set("x", "y")),
        (3L, Set("a", "b", "c"))
      )
    )

    val result = ExactJoin.join(input, 0.6).collect()

    val expected = Map(
      (0L, 1L) -> (2.0 / 3.0),
      (0L, 3L) -> 1.0,
      (1L, 3L) -> (2.0 / 3.0)
    )

    assert(result.length == expected.size)

    result.foreach { case (id1, id2, similarity) =>
      assert(expected.contains((id1, id2)))
      assert(
        math.abs(similarity - expected((id1, id2))) < tolerance
      )
    }

    assert(result.map { case (id1, id2, _) =>
      (id1, id2)
    }.toSet == expected.keySet)
  }

  test("excludes self-pairs and reversed duplicate pairs") {
    val input = sc.parallelize(
      Seq(
        (5L, Set("a")),
        (2L, Set("a")),
        (9L, Set("a"))
      )
    )

    val result = ExactJoin.join(input, 1.0).collect()

    assert(result.length == 3)
    assert(result.forall { case (id1, id2, _) =>
      id1 < id2
    })

    assert(
      result.toSet == Set(
        (2L, 5L, 1.0),
        (2L, 9L, 1.0),
        (5L, 9L, 1.0)
      )
    )
  }

  test("includes pairs exactly at the threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b")),
        (1L, Set("a", "c"))
      )
    )

    val result = ExactJoin.join(input, 0.5).collect()

    assert(result.length == 1)
    assert(result.head == (0L, 1L, 0.5))
  }

  test("excludes pairs below the threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b")),
        (1L, Set("a", "c"))
      )
    )

    assert(ExactJoin.join(input, 0.6).count() == 0)
  }

  test("returns no pairs for disjoint sets at positive threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a")),
        (1L, Set("b"))
      )
    )

    assert(ExactJoin.join(input, 0.1).count() == 0)
  }

  test("returns all unique pairs at zero threshold") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a")),
        (1L, Set("b")),
        (2L, Set("c"))
      )
    )

    val result = ExactJoin.join(input, 0.0).collect()

    assert(result.length == 3)
    assert(result.forall(_._3 == 0.0))
  }

  test("returns no pairs for a single record") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b"))
      )
    )

    assert(ExactJoin.join(input, 0.0).count() == 0)
  }

  test("returns no pairs for an empty dataset") {
    val input = sc.emptyRDD[(Long, Set[String])]

    assert(ExactJoin.join(input, 0.0).count() == 0)
  }
}
