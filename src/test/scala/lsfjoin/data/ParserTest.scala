package lsfjoin.data

import org.scalatest.funsuite.AnyFunSuite

class FeatureExtractorTest extends AnyFunSuite {

  test("Text extraction normalizes case and removes punctuation") {
    assert(
      FeatureExtractor.text("Hello, WORLD!") ==
        Set("hello", "world")
    )
  }

  test("Duplicate features are removed") {
    assert(
      FeatureExtractor.text("hello hello world") ==
        Set("hello", "world")
    )
  }

  test("Whitespace-separated features are extracted") {
    assert(
      FeatureExtractor.whitespace("12  35\t71 12") ==
        Set("12", "35", "71")
    )
  }

  test("Comma-separated features are extracted") {
    assert(
      FeatureExtractor.csv("A, B, C, A") ==
        Set("A", "B", "C")
    )
  }

  test("Custom delimiters are supported") {
    assert(
      FeatureExtractor.delimited("A;B;C", ";") ==
        Set("A", "B", "C")
    )
  }

  test("Empty input produces an empty set") {
    assert(FeatureExtractor.text("").isEmpty)
    assert(FeatureExtractor.csv("").isEmpty)
    assert(FeatureExtractor.whitespace("").isEmpty)
  }

  test("Non-text feature IDs preserve case") {
    assert(
      FeatureExtractor.csv("A,a") == Set("A", "a")
    )
  }

  test("Empty features are removed") {
    assert(
      FeatureExtractor.csv("A,,B, ,C") ==
        Set("A", "B", "C")
    )
  }
}
