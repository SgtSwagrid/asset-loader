import IdeSettings.packagePrefix
import org.scalajs.jsenv.nodejs.NodeJSEnv
import sbtunidoc.ScalaUnidocPlugin

ThisBuild / description := "A simple static asset loader for Scala web servers."
ThisBuild / homepage    := Some(uri("https://alecdorrington.com/asset-loader"))

ThisBuild / organization         := "com.alecdorrington"
ThisBuild / organizationName     := "Alec Dorrington"
ThisBuild / organizationHomepage := Some(uri("https://alecdorrington.com"))

ThisBuild / versionScheme := Some("strict")

ThisBuild / licenses :=
  List("MIT" -> uri("https://opensource.org/licenses/MIT"))

ThisBuild / developers := List(Developer(
  id = "SgtSwagrid",
  name = "Alec Dorrington",
  email = "alecdorrington@gmail.com",
  url = uri("https://github.com/SgtSwagrid"),
))

val scala3 = "3.10.1"

ThisBuild / scalaVersion := scala3

// Whatever is compiled to JavaScript runs in the Node.js that sbt downloads
// itself (see `ManagedNode`), never in one on the `PATH`.
ThisBuild / jsEnv := Def.uncached {
  val node = ManagedNode.nodeExecutable.value.getAbsolutePath
  NodeJSEnv(NodeJSEnv.Config().withExecutable(node))
}

lazy val root = project
  .in(file("."))
  .enablePlugins(ScalaUnidocPlugin)
  .aggregate(
    (`asset-loader-common`.projectRefs ++
      `asset-loader-tapir-common`.projectRefs ++
      Seq[ProjectReference](`asset-loader`, `asset-loader-tapir`)) *,
  )
  .settings(
    // The root only aggregates the others, so has nothing to publish:
    publish / skip := true,

    // Scaladoc is aggregated from the JVM side alone, as the JS side would
    // only document the shared sources a second time:
    ScalaUnidoc / unidoc / unidocProjectFilter := inProjects(
      `asset-loader`,
      `asset-loader-common`.jvm(scala3),
      `asset-loader-tapir`,
      `asset-loader-tapir-common`.jvm(scala3),
    ),
    // sbt already names the project to Scaladoc, after its artifact, so that
    // name is replaced: an option given twice is warned of.
    ScalaUnidoc / unidoc / scalacOptions ~= { options =>
      val (before, after) = options.span(_ != "-project")
      before ++ Seq("-project", "Asset Loader") ++ after.drop(2)
    },
  )

lazy val `asset-loader` = project
  .in(file("core/server"))
  .dependsOn(`asset-loader-common`.jvm(scala3))
  .settings(
    name          := "asset-loader",
    packagePrefix := "com.alecdorrington.assetloader",

    libraryDependencies += "org.scalameta" %% "munit" % "1.3.7" % Test,
  )

/**
  * Cross-compiled for JVM and JS. Its sources sit in their packages'
  * directories rather than under a package prefix, as IntelliJ never gives one
  * to the sources the two share.
  */
lazy val `asset-loader-common` = projectMatrix
  .in(file("core/common"))
  .settings(
    name := "asset-loader-common",

    // sbt resolves a matrix's sources against the working directory,
    // so they are pinned to this build's own base:
    sourceDirectory :=
      (ThisBuild / baseDirectory).value / "core" / "common" / "src",
  )
  .jvmPlatform(scalaVersions = Seq(scala3))
  .jsPlatform(scalaVersions = Seq(scala3))

lazy val `asset-loader-tapir` = project
  .in(file("tapir/server"))
  .dependsOn(
    `asset-loader` % "compile->compile;test->test",
    `asset-loader-tapir-common`.jvm(scala3),
  )
  .settings(
    name          := "asset-loader-tapir",
    packagePrefix := "com.alecdorrington.assetloader.tapir",
    libraryDependencies ++= Seq(
      "com.softwaremill.sttp.tapir" %% "tapir-prometheus-metrics" % "1.14.5",
      "com.softwaremill.sttp.tapir" %% "tapir-swagger-ui-bundle"  % "1.14.5",
    ),
  )

/** Cross-compiled for JVM and JS, its sources placed as the common core's. */
lazy val `asset-loader-tapir-common` = projectMatrix
  .in(file("tapir/common"))
  .dependsOn(`asset-loader-common`)
  .settings(
    name := "asset-loader-tapir-common",

    // sbt resolves a matrix's sources against the working directory,
    // so they are pinned to this build's own base:
    sourceDirectory :=
      (ThisBuild / baseDirectory).value / "tapir" / "common" / "src",
    libraryDependencies +=
      "com.softwaremill.sttp.tapir" %% "tapir-core" % "1.14.5",
  )
  .jvmPlatform(scalaVersions = Seq(scala3))
  .jsPlatform(scalaVersions = Seq(scala3))
