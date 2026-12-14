package lsfjoin.utils

object Similarity {

  def cosine[A](a: Set[A], b: Set[A]): Double = {
    if (a.isEmpty || b.isEmpty) {
      0.0
    } else {
      val intersectionSize = a.intersect(b).size

      intersectionSize.toDouble /
        math.sqrt(a.size.toDouble * b.size.toDouble)
    }
  }

  def jaccard[A](a: Set[A], b: Set[A]): Double = {
    if (a.isEmpty || b.isEmpty) {
      0.0
    } else {
      val intersectionSize = a.intersect(b).size
      val unionSize = a.size.toLong + b.size - intersectionSize

      intersectionSize.toDouble / unionSize
    }
  }
}
