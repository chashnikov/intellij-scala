package org.jetbrains.plugins.scala.compiler

import com.intellij.openapi.module.{Module, ModuleManager}
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import org.jetbrains.plugins.scala.caches.cachedInUserData
import org.jetbrains.sbt.project.settings.DisplayModuleName

object ModuleDisplayNameUtil {

  def useModuleDisplayNames(project: Project): Boolean = {
    if (project.isDisposed) return false
    cachedInUserData("useModuleDisplayNames", project, ProjectRootManager.getInstance(project)) {
      val modules = ModuleManager.getInstance(project).getModules
      areDisplayModuleNamesUnique(modules)
    }
  }

  /**
   * Checks whether display module names for all modules are unique.
   * If yes, then display module names will be used in compilation charts.
   * Otherwise, full module names will be used for all modules.
   *
   * The case in which display names may be duplicated is when there is a multi build sbt project,
   * or there are many separate sbt projects imported in IDEA.
   * Then it may happen that in two builds there will be sbt projects with the same names, and
   * these names are used as display names. Therefore, duplication occurs. <br>
   * This problem is not present when creating modules, as then we add the root project prefix, which is unique.
   */
  private def areDisplayModuleNamesUnique(modules: Array[Module]): Boolean = {
    val displayModuleNames = modules.map(DisplayModuleName.getInstance(_).name)
    val containsNull = displayModuleNames.contains(null)
    val isUnique = displayModuleNames.toSet.size == displayModuleNames.length
    !containsNull && isUnique
  }
}
