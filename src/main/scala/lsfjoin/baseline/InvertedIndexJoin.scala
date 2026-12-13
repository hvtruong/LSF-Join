package lsfjoin.baseline

import org.apache.spark.rdd.RDD
import lsfjoin.Similarity._

object InvertedIndexJoin {

  def join(
    input: RDD[(Long, Set[String])],
    threshold: Double,
    similarity: (Set[String], Set[String]) => Double = cosine
  ): RDD[(Long, Long, Double)] = {

    require(threshold > 0)

    input.flatMap {
      case (id, values) =>
        for (value <- values) yield (value, (id, values))
    }
    .groupByKey()
    .flatMap {
      case (_, records) =>
        records.toSeq.combinations(2)
    }
    .map {
      case Seq((id1, set1), (id2, set2)) =>
        if (id1 < id2)
          (id1, id2, set1, set2)
        else
          (id2, id1, set2, set1)
    }
    .distinct()
    .map {
      case (id1, id2, set1, set2) =>
        (id1, id2, similarity(set1, set2))
    }
    .filter(_._3 >= threshold)
  }
}