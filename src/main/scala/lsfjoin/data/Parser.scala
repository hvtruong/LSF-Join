package lsfjoin.data

object Parser {

  def parseText(record: String): Set[String] = {
    record.toLowerCase
      .split("\\W+")
      .filter(_.nonEmpty)
      .toSet
  }

  private def delimited(record: String, delimiter: String): Set[String] = {
    record
      .split(delimiter)
      .map(_.trim)
      .filter(_.nonEmpty)
      .toSet
  }

  def parseWhitespace(record: String): Set[String] = {
    delimited(record, "\\s+")
  }

  def parseCsv(record: String): Set[String] = {
    delimited(record, ",")
  }

  def parseAdjacency(record: String): Set[String] = {
    record.trim.split("\\s+").drop(1).toSet
  }
}