package lsfjoin.data

object FeatureExtractor {

  def text(record: String): Set[String] = {
    record.toLowerCase
      .split("\\W+")
      .filter(_.nonEmpty)
      .toSet
  }

  def delimited(record: String, delimiter: String): Set[String] = {
    record.split(delimiter)
      .map(_.trim)
      .filter(_.nonEmpty)
      .toSet
  }

  def whitespace(record: String): Set[String] = {
    delimited(record, "\\s+")
  }

  def csv(record: String): Set[String] = {
    delimited(record, ",")
  }
}