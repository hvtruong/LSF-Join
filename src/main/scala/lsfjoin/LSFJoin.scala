package lsfjoin

import org.apache.spark.rdd.RDD
import lsfjoin.filter._
import lsfjoin.utils.Similarity._

object LSFJoin {

  def join(
      input: RDD[(Long, Set[String])],
      threshold: Double,
      config: FilterConfig
  ): RDD[(Long, Long, Double)] = {

    ???
  }
}
