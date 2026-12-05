@file:Suppress("RedundantVisibilityModifier")

package com.github.guilhe.kmp.composeuiviewcontroller.ksp

import com.github.guilhe.kmp.composeuiviewcontroller.common.FILE_NAME_ARGS
import com.github.guilhe.kmp.composeuiviewcontroller.common.ModuleMetadata
import com.github.guilhe.kmp.composeuiviewcontroller.common.TEMP_FILES_FOLDER
import com.google.devtools.ksp.containingFile
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSValueParameter
import java.io.File
import kotlinx.serialization.json.Json

public class ProcessorProvider : SymbolProcessorProvider {
	override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
		Processor(environment.codeGenerator, environment.logger, environment.options)
}

private const val EXPORTED_PACKAGES = "ExportedKotlinPackages"

private data class TypeAliasInfo(
	val name: String,
	val packageName: String,
)

internal class Processor(
	private val codeGenerator: CodeGenerator,
	private val logger: KSPLogger,
	private val options: Map<String, String> = emptyMap(),
) : SymbolProcessor {

	private var qualifier: SwiftTypeQualifier? = null

	override fun process(resolver: Resolver): List<KSAnnotated> {
		val candidates = resolver.getSymbolsWithAnnotation(COMPOSABLE_ANNOTATION_NAME)
		if (candidates.none()) {
			logger.info("No more @${COMPOSABLE_ANNOTATION_NAME.name()} found!")
			return emptyList()
		}

		val trimmedCandidates = candidates.distinctBy { it.containingFile?.fileName }
		val modulesMetadata = getFrameworkMetadataFromDisk()
		val swiftExportEnabled: Boolean = modulesMetadata.firstOrNull()?.swiftExportEnabled ?: false

		qualifier = if (swiftExportEnabled) swiftTypeQualifier(modulesMetadata) else null

		val accumulatedTypeAliases = mutableSetOf<TypeAliasInfo>()
		for (node in trimmedCandidates) {
			node.containingFile?.let { file ->
				val packageName = file.packageName.asString()
				for (composable in file.declarations.filterIsInstance<KSFunctionDeclaration>().filter {
					it.annotations.any { annotation -> annotation.shortName.asString() == COMPOSABLE_ANNOTATION_NAME.name() }
				}) {
					val parameters: List<KSValueParameter> = composable.parameters
					val stateParameter = getStateParameter(parameters, composable).firstOrNull()
					val makeParameters = if (stateParameter == null) {
						parameters
							.filterNotComposableFunctions()
							.also { if (parameters.size != it.size) throw InvalidParametersException() }
					} else {
						parameters
							.filterNot { it.type == stateParameter.type }
							.filterNotComposableFunctions()
							.also { if (parameters.size != it.size + 1) throw InvalidParametersException() }
					}
					val externalImports = extractImportsFromExternalPackages(packageName, makeParameters, parameters)
					val externalModuleTypes = if (swiftExportEnabled) {
						buildExternalModuleParameters(modulesMetadata, externalImports)
					} else {
						emptyMap()
					}

					val frameworkBaseNames = if (swiftExportEnabled) {
						getFrameworkBaseNames(composable, makeParameters, parameters, modulesMetadata, stateParameter)
					} else {
						listOf(trimFrameworkBaseNames(modulesMetadata, packageName))
					}
					val opaqueConfiguration = getOpaqueConfigurationFromAnnotation(composable.annotations)

					if (stateParameter == null) {
						createKotlinFileWithoutState(packageName, externalImports, composable, makeParameters, parameters, opaqueConfiguration).also {
							logger.info("${composable.name()}UIViewController created!")
						}
						createSwiftFileWithoutState(
							frameworkBaseNames = frameworkBaseNames,
							composable = composable,
							makeParameters = makeParameters,
							externalParameters = externalModuleTypes,
							swiftExportEnabled = swiftExportEnabled
						).also {
							logger.info("${composable.name()}Representable created!")
						}
					} else {
						val stateParameterName = stateParameter.name()
						createKotlinFileWithState(
							packageName,
							externalImports,
							composable,
							stateParameterName,
							stateParameter,
							makeParameters,
							parameters,
							opaqueConfiguration
						).also {
							logger.info("${composable.name()}UIViewController created!")
						}
						createSwiftFileWithState(
							frameworkBaseNames = frameworkBaseNames,
							composable = composable,
							stateParameterName = stateParameterName,
							stateParameter = stateParameter,
							makeParameters = makeParameters,
							externalParameters = externalModuleTypes,
							swiftExportEnabled = swiftExportEnabled
						).also {
							logger.info("${composable.name()}Representable created!")
						}
					}

					if (swiftExportEnabled) {
						collectTypeAliases(
							externalImports = externalImports,
							packageName = packageName,
							composableName = composable.name(),
							modulesMetadata = modulesMetadata,
							accumulatedTypeAliases = accumulatedTypeAliases
						)
					}
				}
			}
		}

		if (accumulatedTypeAliases.isNotEmpty()) {
			createConsolidatedSwiftFileWithTypeAlias(accumulatedTypeAliases.toList()).also {
				logger.info("TypeAliasForExternalDependencies.swift created with $accumulatedTypeAliases typealias")
			}
		}
		return emptyList()
	}

	private fun getStateParameter(parameters: List<KSValueParameter>, composable: KSFunctionDeclaration): List<KSValueParameter> {
		val stateParameters = parameters.filter {
			it.annotations.any { annotation ->
				annotation.shortName.getShortName() == COMPOSABLE_STATE_ANNOTATION_NAME.name()
			}
		}
		when {
			stateParameters.size > 1 -> throw MultipleComposeUIViewControllerStateException(composable)
		}
		return stateParameters
	}

	private fun collectTypeAliases(
		externalImports: List<String>,
		packageName: String,
		composableName: String,
		modulesMetadata: List<ModuleMetadata>,
		accumulatedTypeAliases: MutableSet<TypeAliasInfo>
	) {
		val unflattenedModules = modulesMetadata.filter { !it.flattenPackageConfigured }
		if (unflattenedModules.isEmpty()) return

		val packageToModule = unflattenedModules
			.flatMap { module -> module.packageNames.map { it to module } }
			.toMap()

		val module = packageToModule[packageName] ?: packageToModule.entries.firstOrNull { (key, _) ->
			key.startsWith(packageName) || packageName.startsWith(key)
		}?.value

		if (module != null) {
			accumulatedTypeAliases.add(
				TypeAliasInfo(name = "${composableName}UIViewController", packageName = packageName)
			)
		}

		for (import in externalImports) {
			val lastDotIndex = import.lastIndexOf('.')
			if (lastDotIndex == -1) continue

			val typeName = import.substring(lastDotIndex + 1)
			val pkg = import.take(lastDotIndex)

			val importModule = packageToModule[pkg] ?: packageToModule.entries.firstOrNull { (key, _) ->
				key.startsWith(pkg) || pkg.startsWith(key)
			}?.value

			if (importModule != null) {
				accumulatedTypeAliases.add(TypeAliasInfo(name = typeName, packageName = pkg))
			}
		}
	}

	private fun getFrameworkMetadataFromDisk(): List<ModuleMetadata> {
		// Prefer the absolute path passed by the Gradle plugin (composeuiviewcontroller.metadataPath).
		// This is always correct regardless of the working directory at KSP execution time.
		// Older plugin versions or Cocoapods setups (invoked from iosApp/ instead of the project root)
		// do not set this arg, so we fall back to the legacy relative path heuristic.
		val absolutePath = options["composeuiviewcontroller.metadataPath"]
		val file = when {
			!absolutePath.isNullOrBlank() -> File(absolutePath)
			System.getProperty("user.dir").endsWith("Pods") -> File("../../build/$TEMP_FILES_FOLDER/$FILE_NAME_ARGS")
			else -> File("./build/$TEMP_FILES_FOLDER/$FILE_NAME_ARGS")
		}
		val moduleMetadata = try {
			Json.decodeFromString<List<ModuleMetadata>>(file.readText())
		} catch (e: Exception) {
			throw ModuleDecodeException(e)
		}
		return moduleMetadata
	}

	private fun buildExternalModuleParameters(moduleMetadata: List<ModuleMetadata>, imports: List<String>): Map<String, String> {
		val knownPackages = moduleMetadata
			.flatMap { it.packageNames }
			.toSet()

		return imports
			.mapNotNull { import ->
				val lastDotIndex = import.lastIndexOf('.')
				if (lastDotIndex == -1) return@mapNotNull null

				val typeName = import.substring(lastDotIndex + 1)
				val packageName = import.take(lastDotIndex)

				if (packageName in knownPackages) typeName to typeName else null
			}
			.toMap()
	}

	private fun trimFrameworkBaseNames(moduleMetadata: List<ModuleMetadata>, packageName: String): String {
		val framework = moduleMetadata.firstOrNull { it.packageNames.any { p -> p.startsWith(packageName) } }?.frameworkBaseName ?: ""
		if (framework.isEmpty()) throw EmptyFrameworkBaseNameException()
		return framework
	}

	private fun getFrameworkBaseNames(
		composable: KSFunctionDeclaration,
		makeParameters: List<KSValueParameter>,
		parameters: List<KSValueParameter>,
		modulesMetadata: List<ModuleMetadata>,
		stateParameter: KSValueParameter? = null
	): List<String> = extractFrameworkBaseNames(composable, modulesMetadata, makeParameters, parameters, stateParameter)
		.filter { it.isNotBlank() }
		.ifEmpty { throw EmptyFrameworkBaseNameException() }

	private fun getOpaqueConfigurationFromAnnotation(annotations: Sequence<KSAnnotation>): Boolean {
		val annotation = annotations.firstOrNull { it.shortName.asString() == COMPOSABLE_ANNOTATION_NAME.name() }
		if (annotation != null) {
			val argument = annotation.arguments.firstOrNull { it.name?.asString() == COMPOSABLE_ANNOTATION_OPAQUE_PARAMETER }
			if (argument != null) {
				val value = argument.value
				if (value is Boolean) {
					return value
				}
			}
		}
		return true
	}

	private fun createKotlinFileWithoutState(
		packageName: String,
		imports: List<String>,
		composable: KSFunctionDeclaration,
		makeParameters: List<KSValueParameter>,
		parameters: List<KSValueParameter>,
		opaqueConfiguration: Boolean
	): String {
		val allImports = (imports + listOf(
			"androidx.compose.ui.window.ComposeUIViewController",
			"platform.UIKit.UIViewController"
		)).distinct().sorted()
		val importsParsed = allImports.joinToString("\n") { "import $it" }
		val code = """
            // This file is auto-generated by KSP. Do not edit manually.
            @file:Suppress("unused")
            @file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
            package $packageName

            $importsParsed

            object ${composable.name()}UIViewController {
                fun make(${makeParameters.joinToStringDeclaration()}): UIViewController {
                    return ComposeUIViewController(configure = { opaque = $opaqueConfiguration }) {
                        ${composable.name()}(${parameters.toComposableParameters()})
                    }
                }
            }
        """.trimIndent()
		val updatedCode = indentParameters(code, importsParsed)
		codeGenerator.createNewFile(
			dependencies = Dependencies(true),
			packageName = "",
			fileName = "${composable.name()}UIViewController",
		).write(updatedCode.toByteArray())
		return updatedCode
	}

	private fun createKotlinFileWithState(
		packageName: String,
		imports: List<String>,
		composable: KSFunctionDeclaration,
		stateParameterName: String,
		stateParameter: KSValueParameter,
		makeParameters: List<KSValueParameter>,
		parameters: List<KSValueParameter>,
		opaqueConfiguration: Boolean
	): String {
		val allImports = (imports + listOf(
			"androidx.compose.runtime.mutableStateOf",
			"androidx.compose.ui.window.ComposeUIViewController",
			"platform.UIKit.UIViewController"
		)).distinct().sorted()
		val importsParsed = allImports.joinToString("\n") { "import $it" }
		val code = """
            // This file is auto-generated by KSP. Do not edit manually.
            @file:Suppress("unused")
            @file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
            package $packageName

            $importsParsed

            object ${composable.name()}UIViewController {
                private val $stateParameterName = mutableStateOf<${stateParameter.type}?>(null)

                fun make(${makeParameters.joinToStringDeclaration()}): UIViewController {
                    return ComposeUIViewController(configure = { opaque = $opaqueConfiguration }) {
                        $stateParameterName.value?.let { ${composable.name()}(${parameters.toComposableParameters(stateParameterName)}) }
                    }
                }

                fun update($stateParameterName: ${stateParameter.type}) {
                    this.$stateParameterName.value = $stateParameterName
                }
            }
        """.trimIndent()
		val updatedCode = indentParameters(code, importsParsed)
		codeGenerator
			.createNewFile(
				dependencies = Dependencies(true),
				packageName = "",
				fileName = "${composable.name()}UIViewController",
			)
			.write(updatedCode.toByteArray())
		return updatedCode
	}

	private fun createSwiftFileWithoutState(
		frameworkBaseNames: List<String>,
		composable: KSFunctionDeclaration,
		makeParameters: List<KSValueParameter>,
		externalParameters: Map<String, String>,
		swiftExportEnabled: Boolean
	): String {
		val frameworks = swiftImports(frameworkBaseNames, makeParameters, null, swiftExportEnabled)
		val makeParametersParsed = makeParameters.joinToString(", ") { "${it.name()}: ${it.name()}" }
		val letParameters = makeParameters.joinToString("\n") {
			val type = it.resolveType(toSwift = true, withSwiftExport = swiftExportEnabled, qualifier = qualifier)
			val finalType = externalParameters[type] ?: type
			"public let ${it.name()}: $finalType"
		}
		val publicInit = if (makeParameters.isNotEmpty()) {
			val initParams = makeParameters.joinToString(", ") {
				val type = it.resolveType(toSwift = true, withSwiftExport = swiftExportEnabled, qualifier = qualifier)
				val finalType = externalParameters[type] ?: type
				"${it.name()}: ${finalType.withEscapingIfNeeded()}"
			}
			val initBody = makeParameters.joinToString("\n") { "self.${it.name()} = ${it.name()}" }
			"public init($initParams) {\n$initBody\n}"
		} else {
			"public init() {}"
		}
		val code = """
            // This file is auto-generated by KSP. Do not edit manually.
            $frameworks

            public struct ${composable.name()}Representable: UIViewControllerRepresentable {
                ${if (letParameters.isNotEmpty()) "$letParameters\n\n" else ""}$publicInit

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${composable.name()}UIViewController${if (swiftExportEnabled) ".shared" else "()"}.make($makeParametersParsed)
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    // unused
                }
            }
        """.trimIndent()
		val indentedCode = indentParameters(indentParameters(indentParameters(code, frameworks), letParameters), publicInit)
		val updatedCode = indentedCode.plus("\n")
		codeGenerator
			.createNewFile(
				dependencies = Dependencies(true),
				packageName = "",
				fileName = "${composable.name()}UIViewControllerRepresentable",
				extensionName = "swift"
			)
			.write(updatedCode.toByteArray())
		return updatedCode
	}

	private fun createSwiftFileWithState(
		frameworkBaseNames: List<String>,
		composable: KSFunctionDeclaration,
		stateParameterName: String,
		stateParameter: KSValueParameter,
		makeParameters: List<KSValueParameter>,
		externalParameters: Map<String, String>,
		swiftExportEnabled: Boolean
	): String {
		val frameworks = swiftImports(frameworkBaseNames, makeParameters, stateParameter, swiftExportEnabled)
		val makeParametersParsed = makeParameters.joinToString(", ") { "${it.name()}: ${it.name()}" }
		val letParameters = makeParameters.joinToString("\n") {
			val type = it.resolveType(toSwift = true, withSwiftExport = swiftExportEnabled, qualifier = qualifier)
			val finalType = externalParameters[type] ?: type
			"public let ${it.name()}: $finalType"
		}
		val stateType = stateParameter.resolveType(toSwift = true, withSwiftExport = swiftExportEnabled, qualifier = qualifier)
		val finalStateType = externalParameters[stateType] ?: stateType
		val initParams = buildList {
			add("$stateParameterName: Binding<$finalStateType>")
			makeParameters.forEach {
				val type = it.resolveType(toSwift = true, withSwiftExport = swiftExportEnabled, qualifier = qualifier)
				val finalType = externalParameters[type] ?: type
				add("${it.name()}: ${finalType.withEscapingIfNeeded()}")
			}
		}.joinToString(", ")
		val initBody = buildList {
			add("self._$stateParameterName = $stateParameterName")
			makeParameters.forEach { add("self.${it.name()} = ${it.name()}") }
		}.joinToString("\n")
		val publicInit = "public init($initParams) {\n$initBody\n}"
		val code = """
            // This file is auto-generated by KSP. Do not edit manually.
            $frameworks

            public struct ${composable.name()}Representable: UIViewControllerRepresentable {
                @Binding public var $stateParameterName: $finalStateType
                ${if (letParameters.isNotEmpty()) "$letParameters\n\n" else ""}$publicInit

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${composable.name()}UIViewController${if (swiftExportEnabled) ".shared" else "()"}.make($makeParametersParsed)
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    ${composable.name()}UIViewController${if (swiftExportEnabled) ".shared" else "()"}.update($stateParameterName: $stateParameterName)
                }
            }
        """.trimIndent()
		val updatedCode = indentParameters(indentParameters(indentParameters(code, frameworks), letParameters), publicInit).plus("\n")
		codeGenerator
			.createNewFile(
				dependencies = Dependencies(true),
				packageName = "",
				fileName = "${composable.name()}UIViewControllerRepresentable",
				extensionName = "swift"
			)
			.write(updatedCode.toByteArray())
		return updatedCode
	}

	private fun swiftImports(
		frameworkBaseNames: List<String>,
		makeParameters: List<KSValueParameter>,
		stateParameter: KSValueParameter?,
		swiftExportEnabled: Boolean
	): String {
		val usesQualifiedTypes = (makeParameters + listOfNotNull(stateParameter)).any {
			it.resolveType(toSwift = true, withSwiftExport = swiftExportEnabled, qualifier = qualifier).contains(EXPORTED_PACKAGES)
		}
		val imports = frameworkBaseNames.map { "import ${it.name()}" } + "import SwiftUI" +
			if (usesQualifiedTypes) listOf("import $EXPORTED_PACKAGES") else emptyList()
		return imports.distinct().sorted().joinToString("\n")
	}

	// Closures stored as properties escape the init scope, so init parameters of function type
	// require @escaping. Optional closures (ending with ?) are implicitly escaping — no annotation needed.
	private fun String.withEscapingIfNeeded(): String =
		if (contains("->") && !endsWith("?")) "@escaping $this" else this

	private fun createConsolidatedSwiftFileWithTypeAlias(info: List<TypeAliasInfo>): String {
		val warning = """
            // This file is auto-generated by KSP. Do not edit manually.
            // It contains typealias for external dependencies used in @${COMPOSABLE_ANNOTATION_NAME.name()} composables.
            // If you get errors about missing types, consider using the 'flattenPackage' property in KMP swiftExport settings.
        """.trimIndent()
		val importStatement = "import ExportedKotlinPackages"

		val types = info.joinToString("\n") {
			val hint = "//This typealias can be avoided if you use the `flattenPackage = " +
				"\"${it.packageName.split(".${it.name}").first()}\"` in KMP swiftExport settings"
			"${hint}\ntypealias ${it.name} = ExportedKotlinPackages.${it.packageName}.${it.name}"
		}

		val code = buildString {
			appendLine(warning)
			append(importStatement)
			append("\n\n")
			append(types)
		}

		codeGenerator
			.createNewFile(
				dependencies = Dependencies(true),
				packageName = "",
				fileName = "TypeAliasForExternalDependencies",
				extensionName = "swift"
			)
			.write(code.toByteArray())

		return code
	}
}