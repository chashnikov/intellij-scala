package org.jetbrains.plugins.scala.compiler

import com.intellij.openapi.project.Project
import org.jetbrains.plugins.scala.util.runners.TestJdkVersion
import org.junit.Assert.assertEquals

abstract class DisplayModuleNameTestBase(jdkVersion: TestJdkVersion, separateProdAndTestSources: Boolean = false)
  extends SbtProjectCompilationTestBase(separateProdAndTestSources) {

  override protected def jdkVersionForTest: TestJdkVersion = jdkVersion

  protected def runTest(expectedValue: Boolean): Unit = {
    importProject(false)
    checkUseModuleDisplayName(getMyProject, expectedValue)
  }

  protected def createSingleBuildProject(): Unit = {
    createProjectSubDirs("project", "module1", "module2")
    createProjectSubFile("project/build.properties", "sbt.version=1.9.7")
    createProjectConfig(
      """ThisBuild / scalaVersion := "2.13.12"
        |lazy val root = project.in(file("."))
        |lazy val module1 = project.in(file("module1"))
        |lazy val module2 = project.in(file("module2"))
        |""".stripMargin)
  }

  protected def createMultipleBuildsProjectWithUniqueNames(): Unit = {
    createProjectSubDirs("project", "module1", "module2", "root1/module3", "root1/project")
    createProjectSubFile("project/build.properties", "sbt.version=1.9.7")
    createProjectSubFile("root1/project/build.properties", "sbt.version=1.9.7")
    createProjectSubFile("root1/build.sbt",
      """ThisBuild / scalaVersion := "2.13.12"
        |lazy val root1 = project.in(file("."))
        |lazy val module3 = project.in(file("module3"))
        |""".stripMargin)
    createProjectConfig(
      """ThisBuild / scalaVersion := "2.13.12"
        |val root1 = ProjectRef(file("root1"), "root1")
        |lazy val root = project.in(file("."))
        |   .dependsOn(root1)
        |lazy val module1 = project.in(file("module1"))
        |lazy val module2 = project.in(file("module2"))
        |""".stripMargin)
  }

  protected def createMultipleBuildsProjectWithDuplicatedNames(): Unit = {
    createProjectSubDirs("project", "module1", "module2", "root1/module2", "root1/project")
    createProjectSubFile("project/build.properties", "sbt.version=1.9.7")
    createProjectSubFile("root1/project/build.properties", "sbt.version=1.9.7")
    createProjectSubFile("root1/build.sbt",
      """ThisBuild / scalaVersion := "2.13.12"
        |lazy val root = project.in(file("."))
        |lazy val module2 = project.in(file("module2"))
        |""".stripMargin)
    createProjectConfig(
      """ThisBuild / scalaVersion := "2.13.12"
        |val root1 = ProjectRef(file("root1"), "root")
        |lazy val root = project.in(file("."))
        |   .dependsOn(root1)
        |lazy val module1 = project.in(file("module1"))
        |lazy val module2 = project.in(file("module2"))
        |""".stripMargin)
  }

  protected def checkUseModuleDisplayName(project: Project, expectedValue: Boolean): Unit = {
    val actual = ModuleDisplayNameUtil.useModuleDisplayNames(project)
    assertEquals(s"useModuleDisplayNames = $actual but $expectedValue was expected", expectedValue, actual)
  }
}
