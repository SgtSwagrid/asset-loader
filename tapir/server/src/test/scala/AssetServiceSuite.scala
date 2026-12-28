package com.alecdorrington.assetloader.tapir

import com.alecdorrington.assetloader.{AssetLoader, AssetSuite}
import java.nio.file.Path
import sttp.model.StatusCode

class AssetServiceSuite extends AssetSuite:

  private def refusal
    (
      assetPath: Path,
      path: String,
      ifNoneMatch: Option[String] = None,
    )
    : Option[StatusCode] = AssetService
    .serverLogic(AssetLoader(assetPath, 0))(List(path), ifNoneMatch)
    .left
    .toOption

  assetPath.test("an asset is served at its path"): path =>
    assertEquals(refusal(path, "asset"), None)

  assetPath.test("no asset is found at another path"): path =>
    assertEquals(
      refusal(path, "other"),
      Some(StatusCode.NotFound),
    )

  assetPath.test("an asset is not served to a client which has it"): path =>
    val eTag = AssetLoader(path, 0).getAsset("asset").map(_.eTag)
    assertEquals(
      refusal(path, "asset", eTag),
      Some(StatusCode.NotModified),
    )
