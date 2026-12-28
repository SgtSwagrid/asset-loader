package com.alecdorrington.assetloader

import java.nio.file.{Files, Path}
import java.util.Comparator
import munit.FunSuite

trait AssetSuite extends FunSuite:

  /** A directory holding one asset, cleaned up afterwards. */
  protected val assetPath = FunFixture[Path](
    setup = _ =>
      Files
        .createFile(Files.createTempDirectory("assets").resolve("asset"))
        .getParent,
    teardown = directory =>
      Files
        .walk(directory)
        .sorted(Comparator.reverseOrder)
        .forEach(Files.deleteIfExists(_)),
  )

class AssetLoaderSuite extends AssetSuite:

  private def cacheControl(assetLoader: AssetLoader): Option[String] =
    assetLoader.getAsset("asset").map(_.cacheControl)

  assetPath.test("an asset is fresh for the maximum age of its loader"): path =>
    val assetLoaders = List(
      AssetLoader(path, 3600),
      AssetLoader(path.toString, 3600),
      AssetLoader(List(path.toString), 3600),
    )
    assertEquals(
      assetLoaders.map(cacheControl),
      assetLoaders.map(_ => Some("public, max-age=3600")),
    )

  assetPath.test("an asset is not cached without a maximum age"): path =>
    assertEquals(
      cacheControl(AssetLoader(path, 0)),
      Some("no-cache"),
    )
