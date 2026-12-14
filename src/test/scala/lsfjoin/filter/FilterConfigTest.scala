package lsfjoin.filter

import org.scalatest.funsuite.AnyFunSuite

class FilterConfigTest extends AnyFunSuite {

  test("calculates the correct number of filters") {
    val config = FilterConfig(3, 2, 42L)

    assert(config.k == 8L)
  }

  test("calculates the correct survival probability") {
    val config = FilterConfig(3, 2, 42L)

    assert(config.alpha == 0.25)
  }

  test("generates exactly m generateConstraints") {
    val config = FilterConfig(8, 4, 42L)

    assert(config.generateConstraints("apple").size == 4)
  }

  test("coefficient rows contain at most r bits") {
    val config = FilterConfig(5, 10, 42L)

    config.generateConstraints("apple").foreach { case (row, _) =>
      assert(row >= 0L && row < config.k)
    }
  }

  test("right-hand sides are binary") {
    val config = FilterConfig(8, 100, 42L)

    config.generateConstraints("apple").foreach { case (_, rhs) =>
      assert(rhs == 0 || rhs == 1)
    }
  }

  test("same feature produces identical generateConstraints") {
    val config = FilterConfig(8, 4, 42L)

    assert(
      config.generateConstraints("apple") ==
        config.generateConstraints("apple")
    )
  }

  test("different instances with the same seed are reproducible") {
    val config1 = FilterConfig(8, 4, 42L)
    val config2 = FilterConfig(8, 4, 42L)

    assert(
      config1.generateConstraints("apple") ==
        config2.generateConstraints("apple")
    )
  }

  test("different features produce different generateConstraints") {
    val config = FilterConfig(16, 8, 42L)

    assert(
      config.generateConstraints("apple") !=
        config.generateConstraints("banana")
    )
  }

  test("different seeds produce different generateConstraints") {
    val config1 = FilterConfig(16, 8, 42L)
    val config2 = FilterConfig(16, 8, 43L)

    assert(
      config1.generateConstraints("apple") !=
        config2.generateConstraints("apple")
    )
  }

  test("supports maximum filter bit width") {
    val config = FilterConfig(62, 4, 42L)

    assert(config.k == (1L << 62))

    config.generateConstraints("apple").foreach { case (row, _) =>
      assert(row >= 0L && row < config.k)
    }
  }

  test("rejects invalid filter bit widths") {
    intercept[IllegalArgumentException] {
      FilterConfig(0, 2, 42L)
    }

    intercept[IllegalArgumentException] {
      FilterConfig(63, 2, 42L)
    }
  }

  test("rejects non-positive constraint counts") {
    intercept[IllegalArgumentException] {
      FilterConfig(8, 0, 42L)
    }

    intercept[IllegalArgumentException] {
      FilterConfig(8, -1, 42L)
    }
  }
}
