package lsfjoin.data

import org.scalatest.funsuite.AnyFunSuite

class ParserTest extends AnyFunSuite {

  test("Text parsing normalizes case and removes punctuation") {
    assert(
      Parser.parseText("Hello, WORLD!") ==
        Set("hello", "world")
    )
  }

  test("Duplicate nodes are removed") {
    assert(
      Parser.parseText("hello hello world") ==
        Set("hello", "world")
    )
  }

  test("Whitespace-separated nodes are extracted") {
    assert(
      Parser.parseWhitespace("12  35\t71 12") ==
        Set("12", "35", "71")
    )
  }

  test("Comma-separated nodes are extracted") {
    assert(
      Parser.parseCsv("A, B, C, A") ==
        Set("A", "B", "C")
    )
  }

  test("Adjacency parsing excludes the source node") {
    assert(
      Parser.parseAdjacency("10 20 30 40") ==
        Set("20", "30", "40")
    )
  }

  test("Adjacency parsing removes duplicate neighbors") {
    assert(
      Parser.parseAdjacency("10 20 30 20") ==
        Set("20", "30")
    )
  }

  test("Adjacency list without neighbors produces an empty set") {
    assert(Parser.parseAdjacency("10").isEmpty)
  }

  test("Empty input produces an empty set") {
    assert(Parser.parseText("").isEmpty)
    assert(Parser.parseCsv("").isEmpty)
    assert(Parser.parseWhitespace("").isEmpty)
    assert(Parser.parseAdjacency("").isEmpty)
  }

  test("Non-text node IDs preserve case") {
    assert(
      Parser.parseCsv("A,a") ==
        Set("A", "a")
    )
  }

  test("Empty nodes are removed") {
    assert(
      Parser.parseCsv("A,,B, ,C") ==
        Set("A", "B", "C")
    )
  }
}