package lsfjoin.filter

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

case class FilterConfig(
    r: Int,
    m: Int,
    seed: Long
) extends Serializable {

  require(r > 0 && r <= 62)
  require(m > 0)

  val k: Long = 1L << r

  val alpha: Double = math.pow(2.0, -m)

  private val mask: Long = k - 1L

  def constraints(feature: String): Seq[(Long, Int)] = {
    val digest = MessageDigest.getInstance("SHA-256")
    val featureBytes = feature.getBytes(StandardCharsets.UTF_8)

    (0 until m).map { j =>
      val prefix = ByteBuffer
        .allocate(12)
        .putLong(seed)
        .putInt(j)
        .array()

      digest.update(prefix)
      val hash = ByteBuffer.wrap(digest.digest(featureBytes))

      val row = hash.getLong() & mask
      val rhs = hash.get() & 1

      (row, rhs)
    }
  }
}
