package lsfjoin

import org.apache.spark.{SparkConf, SparkContext}
import org.apache.spark.rdd.RDD
import org.apache.spark.storage.StorageLevel

import lsfjoin.data._
import lsfjoin.filter._
import lsfjoin.baseline._

object Main {

  private type Record = (Long, Set[String])
  private type Candidate = (Long, Long, Set[String], Set[String])
  private type Result = (Long, Long, Double)

  def main(args: Array[String]): Unit = {

    val params = parseArgs(args)

    val inputPath = params("--input")
    val method = params("--method")

    val threshold = params.getOrElse("--threshold", "0.5").toDouble
    val r = params.getOrElse("--r", "12").toInt
    val m = params.getOrElse("--m", "1").toInt
    val seed = params.getOrElse("--seed", "42").toLong
    val beta = params.getOrElse("--beta", "1").toInt
    require(beta > 0)
    val format = params.getOrElse("--format", "whitespace")
    val uniqueMetrics = params.getOrElse("--unique-metrics", "false").toBoolean

    val config = FilterConfig(r, m, seed)

    val conf = new SparkConf()
      .setAppName(s"LSFJoin-$method")

    val sc = new SparkContext(conf)

    try {

      val parse: String => Set[String] = format match {
        case "text"       => Parser.parseText _
        case "whitespace" => Parser.parseWhitespace _
        case "csv"        => Parser.parseCsv _
        case "adjacency"  => Parser.parseAdjacency _
        case _            =>
          throw new IllegalArgumentException(s"Unknown format: $format")
      }

      val input = DataLoader
        .load(sc, inputPath, parse)
        .persist(StorageLevel.MEMORY_AND_DISK)

      val numRecords = input.count()

      println(s"RESULT method=$method")
      println(s"RESULT records=$numRecords")
      println(s"RESULT threshold=$threshold")
      println(s"RESULT r=$r")
      println(s"RESULT m=$m")
      println(s"RESULT seed=$seed")
      println(s"RESULT beta=$beta")
      println(s"RESULT k=${config.k}")
      println(s"RESULT alpha=${config.alpha}")

      val start = System.nanoTime()

      method match {

        case "naive-filter" =>
          val count = input
            .map { case (_, nodes) =>
              NaiveFilter.filter(nodes, config).size.toLong
            }
            .fold(0L)(_ + _)

          printResult(count, start)

        case "fast-filter" =>
          val count = input
            .map { case (_, nodes) =>
              FastFilter.filter(nodes, config).size.toLong
            }
            .fold(0L)(_ + _)

          printResult(count, start)

        case "exact" =>
          val count = ExactJoin.join(input, threshold).count()

          printResult(count, start)

        case "inverted-index" =>
          runJoin[String](
            InvertedIndexJoin.generateBuckets(input),
            InvertedIndexJoin.generateCandidatesFromBuckets _,
            candidates =>
              InvertedIndexJoin.verifyCandidates(candidates, threshold),
            uniqueMetrics,
            start
          )

        case "lsf-join" =>
          runJoin[(Int, Long)](
            LSFJoin.generateBuckets(input, config, beta),
            LSFJoin.generateCandidatesFromBuckets _,
            candidates => LSFJoin.verifyCandidates(candidates, threshold),
            uniqueMetrics,
            start
          )

        case "lsf-join-sparse" =>
          val count = LSFJoin
            .sparseJoin(input, threshold, config, beta)
            .count()

          printResult(count, start)

        case _ =>
          throw new IllegalArgumentException(s"Unknown method: $method")
      }

      input.unpersist()

    } finally {
      sc.stop()
    }
  }

  private def runJoin[K](
      buckets: RDD[(K, Iterable[Record])],
      generate: RDD[(K, Iterable[Record])] => RDD[Candidate],
      verify: RDD[Candidate] => RDD[Result],
      uniqueMetrics: Boolean,
      start: Long
  ): Unit = {

    buckets.persist(StorageLevel.MEMORY_AND_DISK)

    try {

      val candidates = generate(buckets)

      val count = verify(candidates)
        .distinct()
        .count()

      printResult(count, start)

      collectMetrics(buckets)

      if (uniqueMetrics) {

        val uniqueCount = candidates
          .map { case (id1, id2, _, _) =>
            (id1, id2)
          }
          .distinct()
          .count()

        println(s"RESULT unique_candidates=$uniqueCount")
      }

    } finally {
      buckets.unpersist()
    }
  }

  private def collectMetrics[K](
      buckets: RDD[(K, Iterable[Record])]
  ): Unit = {

    val partitionWorkloads = buckets
      .mapPartitions { iter =>
        val workload = iter.map { case (_, records) =>
          val n = records.size.toLong
          n * (n - 1) / 2
        }.sum

        Iterator(workload)

      }
      .collect()

    val rawCount = partitionWorkloads.sum

    val maxWorkload =
      if (partitionWorkloads.isEmpty) 0L
      else partitionWorkloads.max

    val avgWorkload =
      if (partitionWorkloads.isEmpty) 0.0
      else rawCount.toDouble / partitionWorkloads.length

    val imbalanceRatio =
      if (avgWorkload == 0.0) 0.0
      else maxWorkload / avgWorkload

    println(s"RESULT raw_candidates=$rawCount")
    println(s"RESULT max_workload=$maxWorkload")
    println(s"RESULT avg_workload=$avgWorkload")
    println(s"RESULT imbalance_ratio=$imbalanceRatio")
    println(s"RESULT partitions=${partitionWorkloads.length}")
  }

  private def printResult(count: Long, start: Long): Unit = {

    val runtime = (System.nanoTime() - start) / 1e9

    println(s"RESULT count=$count")
    println(s"RESULT runtime=$runtime")
  }

  private def parseArgs(args: Array[String]): Map[String, String] = {

    require(args.length % 2 == 0)

    args
      .grouped(2)
      .map { case Array(key, value) =>
        (key, value)
      }
      .toMap
  }
}
