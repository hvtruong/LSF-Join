package lsfjoin.filter

import lsfjoin.utils.GF2Utils._

object NaiveFilter {

  def filter(
      nodes: Set[String],
      config: FilterConfig
  ): Seq[Long] = {

    val constraints = nodes.toSeq.flatMap { node =>
      config.generateConstraints(node)
    }

    (0L until config.k).iterator.filter { i =>
      constraints.forall { case (a_j, b_j) =>
        (dotProduct(a_j, i) + b_j) % 2 == 0
      }
    }.toVector
  }
}
