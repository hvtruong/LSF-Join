package lsfjoin.data

import org.scalatest.funsuite.AnyFunSuite

class ParserTest extends AnyFunSuite {

  test("parseText extraction normalizes case and removes punctuation") {
    assert(
      Parser.parseText("Hello, WORLD!") ==
        Set("hello", "world")
    )
  }

  test("Duplicate features are removed") {
    assert(
      Parser.parseText("hello hello world") ==
        Set("hello", "world")
    )
  }

  test("Whitespace-separated features are extracted") {
    assert(
      Parser.parseWhitespace("12  35\t71 12") ==
        Set("12", "35", "71")
    )
  }

  test("Comma-separated features are extracted") {
    assert(
      Parser.parseCsv("A, B, C, A") ==
        Set("A", "B", "C")
    )
  }

  test("Custom delimiters are supported") {
    assert(
      Parser.delimited("A;B;C", ";") ==
        Set("A", "B", "C")
    )
  }

  test("Empty input produces an empty set") {
    assert(Parser.parseText("").isEmpty)
    assert(Parser.parseCsv("").isEmpty)
    assert(Parser.parseWhitespace("").isEmpty)
  }

  test("Non-parseText feature IDs preserve case") {
    assert(
      Parser.parseCsv("A,a") == Set("A", "a")
    )
  }

  test("Empty features are removed") {
    assert(
      Parser.parseCsv("A,,B, ,C") ==
        Set("A", "B", "C")
    )
  }
}
