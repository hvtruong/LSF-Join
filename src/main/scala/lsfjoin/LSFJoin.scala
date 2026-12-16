package lsfjoin

import org.apache.spark.rdd.RDD
import lsfjoin.filter._
import lsfjoin.utils.Similarity._
import scala.collection.mutable

object LSFJoin {

  def join(
      input: RDD[(Long, Set[String])],
      threshold: Double,
      config: FilterConfig,
      beta: Int = 1
  ): RDD[(Long, Long, Double)] = {

    require(threshold > 0.0 && threshold <= 1.0)
    require(beta > 0)

    val buckets = generateBuckets(input, config, beta)
    val candidates = generateCandidatesFromBuckets(buckets)

    verifyCandidates(candidates, threshold)
      .distinct()
  }

  def sparseJoin(
      input: RDD[(Long, Set[String])],
      threshold: Double,
      config: FilterConfig,
      beta: Int = 1
  ): RDD[(Long, Long, Double)] = {
    require(threshold > 0.0 && threshold <= 1.0)
    require(beta > 0)

    val buckets = generateBuckets(input, config, beta)

    sparseJoinFromBuckets(buckets, threshold).distinct()
  }

  def generateBuckets(
      input: RDD[(Long, Set[String])],
      config: FilterConfig,
      beta: Int = 1
  ): RDD[((Int, Long), Iterable[(Long, Set[String])])] = {

    require(beta > 0)

    // Repeat the filtering process with different seeds for O(logN) times to improve recall as mentioned in the paper
    val configs = (0 until beta).map { b =>
      config.copy(seed = config.seed + b)
    }

    input
      .flatMap { case (id, nodes) =>
        configs.iterator.zipWithIndex.flatMap { case (filterConfig, b) =>
          FastFilter.filter(nodes, filterConfig).iterator.map { i =>
            ((b, i), (id, nodes))
          }
        }
      }
      .groupByKey()
  }

  def generateCandidatesFromBuckets(
      buckets: RDD[((Int, Long), Iterable[(Long, Set[String])])]
  ): RDD[(Long, Long, Set[String], Set[String])] = {

    buckets.flatMap { case (_, records) =>
      val sortedRecs = records.toArray.sortBy(_._1)

      for {
        i <- sortedRecs.indices.iterator
        j <- (i + 1 until sortedRecs.length).iterator
      } yield {
        val (id1, set1) = sortedRecs(i)
        val (id2, set2) = sortedRecs(j)

        (id1, id2, set1, set2)
      }
    }
  }

  def generateCandidates(
      input: RDD[(Long, Set[String])],
      config: FilterConfig,
      beta: Int = 1
  ): RDD[(Long, Long, Set[String], Set[String])] = {

    generateCandidatesFromBuckets(
      generateBuckets(input, config, beta)
    )
  }

  def verifyCandidates(
      candidates: RDD[(Long, Long, Set[String], Set[String])],
      threshold: Double
  ): RDD[(Long, Long, Double)] = {

    require(threshold > 0.0 && threshold <= 1.0)

    candidates
      .map { case (id1, id2, set1, set2) =>
        (id1, id2, cosine(set1, set2))
      }
      .filter(_._3 >= threshold)
  }

  def sparseJoinFromBuckets(
      buckets: RDD[((Int, Long), Iterable[(Long, Set[String])])],
      threshold: Double
  ): RDD[(Long, Long, Double)] = {
    require(threshold > 0.0 && threshold <= 1.0)

    buckets.flatMap { case (_, records) =>
      val index = mutable.Map.empty[String, mutable.ArrayBuffer[Long]]
      val sizes = mutable.Map.empty[Long, Int]
      val intersections = mutable.Map.empty[(Long, Long), Int]

      for ((id, nodes) <- records) {
        sizes(id) = nodes.size

        for (node <- nodes) {
          index.getOrElseUpdate(
            node,
            mutable.ArrayBuffer.empty[Long]
          ) += id
        }
      }

      for (ids <- index.values) {
        for {
          i <- ids.indices
          j <- i + 1 until ids.length
        } {
          val id1 = math.min(ids(i), ids(j))
          val id2 = math.max(ids(i), ids(j))
          val pair = (id1, id2)

          intersections(pair) = intersections.getOrElse(pair, 0) + 1
        }
      }

      intersections.iterator
        .map { case ((id1, id2), count) =>
          val score = count.toDouble /
            math.sqrt(sizes(id1).toDouble * sizes(id2))

          (id1, id2, score)
        }
        .filter(_._3 >= threshold)
    }
  }
}
