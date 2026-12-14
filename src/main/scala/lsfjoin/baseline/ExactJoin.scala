package lsfjoin.baseline

import org.apache.spark.rdd.RDD
import lsfjoin.utils.Similarity._

object ExactJoin {

  def join(
      input: RDD[(Long, Set[String])],
      threshold: Double,
      similarity: (Set[String], Set[String]) => Double = cosine
  ): RDD[(Long, Long, Double)] = {
    require(threshold >= 0)

    input
      .cartesian(input)
      .filter { case ((id1, _), (id2, _)) =>
        id1 < id2
      }
      .map { case ((id1, set1), (id2, set2)) =>
        (id1, id2, similarity(set1, set2))
      }
      .filter(_._3 >= threshold)
  }
}
