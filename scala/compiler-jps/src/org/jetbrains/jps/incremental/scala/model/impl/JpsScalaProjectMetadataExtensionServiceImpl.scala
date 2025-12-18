package org.jetbrains.jps.incremental.scala.model
package impl

import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.util.{JDOMUtil, Key}
import org.jetbrains.jps.incremental.CompileContext
import org.jetbrains.jps.incremental.scala.{BuildParameters, ScalaJpsProjectMetadataConstants, SettingsManager}

import java.nio.file.Path
import scala.jdk.CollectionConverters._
import scala.util.control.NonFatal

private final class JpsScalaProjectMetadataExtensionServiceImpl extends JpsScalaProjectMetadataExtensionService {

  import JpsScalaProjectMetadataExtensionServiceImpl.{JpsScalaProjectMetadataConfigKey, Log}

  override def projectMetadataConfig(context: CompileContext): JpsScalaProjectMetadataConfig = loadConfig(context)

  private def loadConfig(context: CompileContext): JpsScalaProjectMetadataConfig = {
    val alreadyComputedConfig = JpsScalaProjectMetadataConfigKey.get(context)
    if (alreadyComputedConfig != null) return alreadyComputedConfig

    val isCBH = JpsScalaProjectMetadataExtensionService.isCBH(context)

    val config =
      if (isCBH) {
        val modulesWithScalaSdk = manualSearchFallback(context)
        val useModuleDisplayNames =
          Option(context.getBuilderParameter(BuildParameters.UseModuleDisplayNamesForCBH))
            .flatMap(_.toBooleanOption)
            .getOrElse(false)
        JpsScalaProjectMetadataConfig(modulesWithScalaSdk, useModuleDisplayNames)
      } else {
        val paths = context.getProjectDescriptor.dataManager.getDataPaths
        val dataStorageDir = paths.getDataStorageDir
        val configFilePath = dataStorageDir.resolve(ScalaJpsProjectMetadataConstants.ScalaJpsProjectMetadataFileName)
        computeConfig(configFilePath, context)
      }

    JpsScalaProjectMetadataConfigKey.set(context, config)
    config
  }

  private def computeConfig(configFilePath: Path, context: CompileContext): JpsScalaProjectMetadataConfig =
    try readConfigFromDisk(configFilePath)
    catch {
      case NonFatal(t) =>
        // This covers the case where JPS is used as a CLI tool.
        Log.info(s"Failed to read the modules with a configured Scala SDK from $configFilePath, falling back to manual search", t)
        val modulesWithScalaSdk = manualSearchFallback(context)
        JpsScalaProjectMetadataConfig(modulesWithScalaSdk, useModuleDisplayNames = false)
    }

  private def readConfigFromDisk(configFilePath: Path): JpsScalaProjectMetadataConfig = {
    val element = JDOMUtil.load(configFilePath)

    val modulesWithScalaSdk = element.getChild(ScalaJpsProjectMetadataConstants.ModulesWithScalaSdkElement)
      .getChildren(ScalaJpsProjectMetadataConstants.ModuleElement)
      .asScala
      .map(_.getAttributeValue(ScalaJpsProjectMetadataConstants.NameAttribute))
      .toSet

    val useModuleDisplayNames = element.getChild(ScalaJpsProjectMetadataConstants.UseModuleDisplayNamesElement)
      .getAttributeValue(ScalaJpsProjectMetadataConstants.ValueAttribute)
      .toBooleanOption
      .getOrElse(false)

    JpsScalaProjectMetadataConfig(modulesWithScalaSdk, useModuleDisplayNames)
  }

  private def manualSearchFallback(context: CompileContext): Set[String] = {
    val modules = context.getProjectDescriptor.getProject.getModules.asScala
    modules.filter(SettingsManager.getScalaSdk(_).isDefined).map(_.getName).toSet
  }
}

private object JpsScalaProjectMetadataExtensionServiceImpl {
  private val Log: Logger = Logger.getInstance(classOf[JpsScalaProjectMetadataExtensionServiceImpl])

  private val JpsScalaProjectMetadataConfigKey: Key[JpsScalaProjectMetadataConfig] =
    Key.create("jps.scala.project.metadata.config")
}
