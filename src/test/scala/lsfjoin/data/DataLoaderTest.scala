package lsfjoin.data

import org.apache.spark.{SparkConf, SparkContext}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AnyFunSuite

import java.nio.file.Files
import java.nio.charset.StandardCharsets

class DataLoaderTest extends AnyFunSuite with BeforeAndAfterAll {

  private var sc: SparkContext = _

  override def beforeAll(): Unit = {
    super.beforeAll()

    val conf = new SparkConf()
      .setAppName("DataLoaderTest")
      .setMaster("local[2]")
      .set("spark.ui.enabled", "false")

    sc = new SparkContext(conf)
    sc.setLogLevel("ERROR")
  }

  override def afterAll(): Unit = {
    try {
      if (sc != null) sc.stop()
    } finally {
      super.afterAll()
    }
  }

  private def withInput(content: String)(f: String => Unit): Unit = {

    val path = Files.createTempFile("lsf-test-", ".txt")

    try {
      Files.write(
        path,
        content.getBytes(StandardCharsets.UTF_8)
      )

      f(path.toString)
    } finally {
      Files.deleteIfExists(path)
    }
  }

  test("Text records are loaded correctly") {
    withInput("Hello world\nMachine learning\n") { path =>
      val records = DataLoader
        .load(
          sc,
          path,
          Parser.parseText
        )
        .collect()

      assert(records.length == 2)

      assert(
        records.map(_._2).toSet ==
          Set(
            Set("hello", "world"),
            Set("machine", "learning")
          )
      )
    }
  }

  test("Every record receives a unique ID") {
    withInput("hello\nhello\nworld\n") { path =>
      val records = DataLoader
        .load(
          sc,
          path,
          Parser.parseText
        )
        .collect()

      assert(records.length == 3)
      assert(records.map(_._1).distinct.length == 3)
    }
  }

  test("Empty feature sets are discarded") {
    withInput("hello\n\n!!!\nworld\n") { path =>
      val records = DataLoader
        .load(
          sc,
          path,
          Parser.parseText
        )
        .collect()

      assert(records.length == 2)
      assert(records.forall(_._2.nonEmpty))
    }
  }

  test("Alternative parsers are supported") {
    withInput("A,B,C\nD,E,F\n") { path =>
      val records = DataLoader
        .load(
          sc,
          path,
          Parser.parseCsv
        )
        .collect()

      assert(
        records.map(_._2).toSet ==
          Set(
            Set("A", "B", "C"),
            Set("D", "E", "F")
          )
      )
    }
  }

  test("Empty datasets produce no records") {
    withInput("") { path =>
      val records = DataLoader.load(
        sc,
        path,
        Parser.parseText
      )

      assert(records.count() == 0)
    }
  }
}
