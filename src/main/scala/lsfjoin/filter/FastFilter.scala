package lsfjoin.filter

object FastFilter {

  def filter(
      nodes: Set[String],
      config: FilterConfig
  ): Seq[Long] = {

    val constraints = nodes.toSeq.flatMap { node =>
      config.generateConstraints(node)
    }

    GF2Solver.solve(config.r, constraints)
  }
}
