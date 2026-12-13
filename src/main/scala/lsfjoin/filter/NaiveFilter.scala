package lsfjoin.filter

import java.lang.Long.bitCount

object NaiveFilter {

  def survivingFilters(
      nodes: Set[String],
      config: FilterConfig
  ): Seq[Long] = {

    val constraints = nodes.toSeq.flatMap { feature =>
      config.generateConstraints(feature)
    }

    (0L until config.k).iterator.filter { filterId =>
      constraints.forall { case (row, rhs) =>
        bitCount(row & filterId) % 2 == rhs
      }
    }.toVector
  }
}
