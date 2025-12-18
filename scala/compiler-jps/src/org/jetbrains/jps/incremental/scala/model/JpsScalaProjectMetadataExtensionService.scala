package org.jetbrains.jps.incremental.scala.model

import org.jetbrains.jps.ModuleChunk
import org.jetbrains.jps.incremental.CompileContext
import org.jetbrains.jps.incremental.scala.BuildParameters
import org.jetbrains.jps.model.module.JpsModule
import org.jetbrains.jps.service.JpsServiceManager

import java.util.UUID
import scala.jdk.CollectionConverters.CollectionHasAsScala
import scala.util.Try

trait JpsScalaProjectMetadataExtensionService {

  /**
   * Check if any module in the project has a Scala SDK configured.
   *
   * @return `true` if any module in the project has a Scala SDK configured, `false` otherwise
   */
  def projectHasScala(context: CompileContext): Boolean =
    modulesWithScala(context).nonEmpty

  /**
   * Check if the provided module has a Scala SDK configured.
   *
   * @return `true` if the provided module has a Scala SDK configured, `false` otherwise
   */
  def moduleHasScala(context: CompileContext)(module: JpsModule): Boolean =
    modulesWithScala(context).contains(module.getName)

  /**
   * Returns the JPS Scala project metadata config data structure.
   */
  def projectMetadataConfig(context: CompileContext): JpsScalaProjectMetadataConfig

  /**
   * All modules where a Scala SDK is configured.
   * 
   * @return A set of module names which have a Scala SDK configured.
   */
  def modulesWithScala(context: CompileContext): Set[String] =
    projectMetadataConfig(context).modulesWithScalaSdk

  /**
   * Checks if module display names should be used when referring to module names in the UI.
   */
  def useModuleDisplayNames(context: CompileContext): Boolean =
    projectMetadataConfig(context).useModuleDisplayNames
}

object JpsScalaProjectMetadataExtensionService {
  def instance(): JpsScalaProjectMetadataExtensionService =
    JpsServiceManager.getInstance().getService(classOf[JpsScalaProjectMetadataExtensionService])
    
  def modulesWithScala(context: CompileContext): Set[String] =
    instance().modulesWithScala(context)

  def useModuleDisplayNames(context: CompileContext): Boolean =
    instance().useModuleDisplayNames(context)

  def moduleHasScala(context: CompileContext)(module: JpsModule): Boolean =
    instance().moduleHasScala(context)(module)

  def chunkHasScala(context: CompileContext)(chunk: ModuleChunk): Boolean =
    chunk.getModules.asScala.exists(moduleHasScala(context))

  def projectHasScala(context: CompileContext): Boolean =
    instance().projectHasScala(context)

  def isCBH(context: CompileContext): Boolean =
    Option(context.getBuilderParameter(BuildParameters.BuildTriggeredByCBH)).flatMap(_.toBooleanOption).getOrElse(false)
    
  def customBuildId(context: CompileContext): Option[UUID] =
    Option(context.getBuilderParameter(BuildParameters.CustomBuildIdForCBH))
      .flatMap(str => Try(UUID.fromString(str)).toOption)
}
