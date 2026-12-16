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

  val k = 1L << r
  val alpha = math.pow(2.0, -m)

  private val mask = k - 1L

  private def generateHash(node: String, index: Int): ByteBuffer = {

    val digest = MessageDigest.getInstance("SHA-256")
    val nodeBytes = node.getBytes(StandardCharsets.UTF_8)

    val prefix = ByteBuffer
      .allocate(12)
      .putLong(seed)
      .putInt(index)
      .array()

    digest.update(prefix)

    ByteBuffer.wrap(digest.digest(nodeBytes))
  }

  /** Generate the pseudorandom binary matrix A'_u (m x r) and vector b'_u (m x
    * 1) for node u.
    */
  def generateConstraints(node: String): Seq[(Long, Int)] = {

    (0 until m).map { index =>
      val hash = generateHash(node, index)

      val a = hash.getLong() & mask
      val b = hash.get() & 1

      (a, b)
    }
  }
}
