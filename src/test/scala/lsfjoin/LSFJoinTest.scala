package lsfjoin

import org.apache.spark.{SparkConf, SparkContext}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AnyFunSuite

import lsfjoin.filter._
import lsfjoin.baseline.ExactJoin
import lsfjoin.utils.Similarity._

class LSFJoinTest extends AnyFunSuite with BeforeAndAfterAll {

  private var sc: SparkContext = _

  private val config = FilterConfig(r = 8, m = 1, seed = 42L)

  private val records = Seq(
    (0L, Set("a", "b", "c")),
    (1L, Set("a", "b", "c")),
    (2L, Set("a", "b")),
    (3L, Set("a", "d")),
    (4L, Set("x", "y"))
  )

  override def beforeAll(): Unit = {
    super.beforeAll()

    val conf = new SparkConf()
      .setMaster("local[2]")
      .setAppName("LSFJoinTest")
      .set("spark.ui.enabled", "false")

    sc = new SparkContext(conf)
    sc.setLogLevel("ERROR")
  }

  override def afterAll(): Unit = {
    try {
      if (sc != null) {
        sc.stop()
      }
    } finally {
      super.afterAll()
    }
  }

  test("Empty input produces no pairs") {
    val input = sc.emptyRDD[(Long, Set[String])]

    assert(LSFJoin.join(input, 0.5, config).collect().isEmpty)
  }

  test("Single record produces no pairs") {
    val input = sc.parallelize(records.take(1))

    assert(LSFJoin.join(input, 0.5, config).collect().isEmpty)
  }

  test("Identical records are matched when they survive a filter") {
    val nodes = Set("a", "b")

    assert(FastFilter.filter(nodes, config).nonEmpty)

    val input = sc.parallelize(
      Seq(
        (0L, nodes),
        (1L, nodes)
      )
    )

    val result = LSFJoin.join(input, 1.0, config).collect()

    assert(result.length == 1)
    assert(result.head._1 == 0L)
    assert(result.head._2 == 1L)
    assert(math.abs(result.head._3 - 1.0) < 1e-10)
  }

  test("Disjoint records are not matched") {
    val input = sc.parallelize(
      Seq(
        (0L, Set("a", "b")),
        (1L, Set("c", "d"))
      )
    )

    assert(LSFJoin.join(input, 0.1, config).collect().isEmpty)
  }

  test("No self pairs or reversed pairs") {
    val input = sc.parallelize(records)
    val result = LSFJoin.join(input, 0.1, config).collect()

    assert(result.forall { case (id1, id2, _) =>
      id1 < id2
    })
  }

  test("No duplicate pairs") {
    val input = sc.parallelize(records)
    val result = LSFJoin.join(input, 0.1, config).collect()

    val pairs = result.map { case (id1, id2, _) =>
      (id1, id2)
    }

    assert(pairs.length == pairs.distinct.length)
  }

  test("All returned pairs satisfy the threshold") {
    val input = sc.parallelize(records)
    val threshold = 0.7

    val result = LSFJoin.join(input, threshold, config).collect()

    assert(result.forall(_._3 >= threshold))
  }

  test("Returned similarity scores are correct") {
    val input = sc.parallelize(records)
    val recordMap = records.toMap

    val result = LSFJoin.join(input, 0.1, config).collect()

    result.foreach { case (id1, id2, score) =>
      val expected = cosine(recordMap(id1), recordMap(id2))

      assert(math.abs(score - expected) < 1e-10)
    }
  }

  test("All returned pairs belong to the exact join result") {
    val input = sc.parallelize(records)

    for (threshold <- Seq(0.1, 0.3, 0.5, 0.7, 1.0)) {
      val exact = ExactJoin
        .join(input, threshold)
        .collect()
        .map { case (id1, id2, _) => (id1, id2) }
        .toSet

      val approximate = LSFJoin
        .join(input, threshold, config)
        .collect()
        .map { case (id1, id2, _) => (id1, id2) }
        .toSet

      assert(approximate.subsetOf(exact))
    }
  }

  test("LSFJoin is deterministic") {
    val input = sc.parallelize(records)

    val first = LSFJoin.join(input, 0.5, config).collect().toSet
    val second = LSFJoin.join(input, 0.5, config).collect().toSet

    assert(first == second)
  }

  test("LSFJoin matches brute-force filtering and verification") {
    val input = sc.parallelize(records)
    val threshold = 0.3

    val filters = records.map { case (id, nodes) =>
      (id, NaiveFilter.filter(nodes, config).toSet)
    }.toMap

    val expected = records
      .combinations(2)
      .flatMap { case Seq((id1, nodes1), (id2, nodes2)) =>
        val score = cosine(nodes1, nodes2)

        val sharedFilters =
          filters(id1).intersect(filters(id2))

        if (sharedFilters.nonEmpty && score >= threshold) {
          Some((id1, id2, score))
        } else {
          None
        }
      }
      .toSet

    val actual = LSFJoin
      .join(input, threshold, config)
      .collect()
      .toSet

    assert(actual == expected)
  }
}
