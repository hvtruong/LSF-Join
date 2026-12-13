package lsfjoin.data

import org.apache.spark.SparkContext
import org.apache.spark.rdd.RDD

object DataLoader {

  def load(
      sc: SparkContext,
      input: String,
      extractFeatures: String => Set[String]
  ): RDD[(Long, Set[String])] = {

    sc.textFile(input)
      .zipWithUniqueId()
      .map { case (record, id) =>
        (id, extractFeatures(record))
      }
      .filter { case (_, features) =>
        features.nonEmpty
      }
  }
}
