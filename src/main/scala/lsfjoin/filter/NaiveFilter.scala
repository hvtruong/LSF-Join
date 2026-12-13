package lsfjoin.filter

import java.lang.Long.bitCount

object NaiveFilter {

  def survivingFilters(
      features: Set[String],
      config: FilterConfig
  ): Seq[Long] = {

    val constraints = features.toSeq.flatMap { feature =>
      config.constraints(feature)
    }

    (0L until config.k).iterator.filter { filterId =>
      constraints.forall { case (row, rhs) =>
        bitCount(row & filterId) % 2 == rhs
      }
    }.toVector
  }
}
