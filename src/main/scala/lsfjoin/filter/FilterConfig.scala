package lsfjoin.filter

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

case class FilterConfig(
    r: Int, // log2(k): number of columns in A'_u
    m: Int, // log2(1/alpha): number of rows in A'_u
    seed: Long
) extends Serializable {
  require(r > 0 && r <= 62)
  require(m > 0)

  val k = 1L << r

  private val mask = k - 1L

  val alpha = math.pow(2.0, -m)

  /** Generate the random binary matrix A'_u (m x r) and vector b'_u (m x 1) for
    * node u. It survives if A'_u i + b'_u = 0 over GF(2).
    */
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

  def generateConstraints(node: String): Seq[(Long, Int)] = {
    (0 until m).map { index =>
      val hash = generateHash(node, index)

      // A'_u
      val coefficients = hash.getLong() & mask

      // b'_u
      val rhs = hash.get() & 1

      (coefficients, rhs)
    }
  }
}
