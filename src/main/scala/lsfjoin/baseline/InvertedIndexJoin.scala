package lsfjoin.baseline

import org.apache.spark.rdd.RDD
import lsfjoin.utils.Similarity._

object InvertedIndexJoin {

  def join(
      input: RDD[(Long, Set[String])],
      threshold: Double,
      similarity: (Set[String], Set[String]) => Double = cosine
  ): RDD[(Long, Long, Double)] = {
    require(threshold > 0)

    val invertedIndex = input
      .flatMap { case (id, records) =>
        records.map(record => (record, (id, records)))
      }
      .groupByKey()

    val candidates = invertedIndex.flatMap { case (_, records) =>
      val sortedRecs = records.toVector.sortBy(_._1)
      val pairs = sortedRecs.combinations(2)

      pairs.map { case Seq((id1, set1), (id2, set2)) =>
        (id1, id2, set1, set2)
      }
    }

    candidates
      .distinct()
      .map { case (id1, id2, set1, set2) =>
        (id1, id2, similarity(set1, set2))
      }
      .filter(_._3 >= threshold)
  }
}
