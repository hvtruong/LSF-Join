package lsfjoin

import org.apache.spark.rdd.RDD
import lsfjoin.filter._
import lsfjoin.utils.Similarity._

object LSFJoin {

  def generateBuckets(
      input: RDD[(Long, Set[String])],
      config: FilterConfig
  ): RDD[(Long, Iterable[(Long, Set[String])])] = {

    input
      .flatMap { case (id, nodes) =>
        FastFilter.filter(nodes, config).map { i =>
          (i, (id, nodes))
        }
      }
      .groupByKey()
  }

  def generateCandidatesFromBuckets(
      buckets: RDD[(Long, Iterable[(Long, Set[String])])]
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
      config: FilterConfig
  ): RDD[(Long, Long, Set[String], Set[String])] = {

    generateCandidatesFromBuckets(generateBuckets(input, config))
  }

  def verifyCandidates(
      candidates: RDD[(Long, Long, Set[String], Set[String])],
      threshold: Double
  ): RDD[(Long, Long, Double)] = {

    require(threshold > 0)

    candidates
      .map { case (id1, id2, set1, set2) =>
        (id1, id2, cosine(set1, set2))
      }
      .filter(_._3 >= threshold)
  }

  def join(
      input: RDD[(Long, Set[String])],
      threshold: Double,
      config: FilterConfig
  ): RDD[(Long, Long, Double)] = {

    require(threshold > 0)

    val buckets = generateBuckets(input, config)
    val candidates = generateCandidatesFromBuckets(buckets)

    verifyCandidates(candidates, threshold)
      .distinct()
  }
}