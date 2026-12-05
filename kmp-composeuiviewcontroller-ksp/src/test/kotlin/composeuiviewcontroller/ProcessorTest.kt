@file:Suppress("TestFunctionName", "SpellCheckingInspection")

package composeuiviewcontroller

import com.github.guilhe.kmp.composeuiviewcontroller.common.FILE_NAME_ARGS
import com.github.guilhe.kmp.composeuiviewcontroller.common.TEMP_FILES_FOLDER
import com.github.guilhe.kmp.composeuiviewcontroller.ksp.EmptyFrameworkBaseNameException
import com.github.guilhe.kmp.composeuiviewcontroller.ksp.InvalidParametersException
import com.github.guilhe.kmp.composeuiviewcontroller.ksp.ProcessorProvider
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.SourceFile
import com.tschuchort.compiletesting.SourceFile.Companion.kotlin
import com.tschuchort.compiletesting.symbolProcessorProviders
import com.tschuchort.compiletesting.useKsp2
import composeuiviewcontroller.Templates.CodeTemplates
import composeuiviewcontroller.Templates.CodeTemplates.screenWithParameterType
import composeuiviewcontroller.Templates.DATA_PACKAGE
import composeuiviewcontroller.Templates.ExpectedOutputs
import composeuiviewcontroller.Templates.ModuleConfigs
import composeuiviewcontroller.Templates.TestFileUtils
import composeuiviewcontroller.Templates.TestFileUtils.findGeneratedSwiftFile
import composeuiviewcontroller.TestUtils.klibSourceFiles
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi

@OptIn(ExperimentalCompilerApi::class)
class ProcessorTest {

	private lateinit var tempFolder: File
	private lateinit var tempArgs: File
	private var usesKsp2: Boolean = false

	private fun prepareCompilation(vararg sourceFiles: SourceFile): KotlinCompilation = KotlinCompilation().apply {
		useKsp2()
		symbolProcessorProviders += ProcessorProvider()
		sources = sourceFiles.asList()
		workingDir = tempFolder
		inheritClassPath = true
		verbose = false
		// kctfork 0.12.1 bundles a compiler whose embedded stdlib metadata predates this project's
		// Kotlin 2.5.0 pre-release; inheritClassPath pulls in the newer stdlib regardless.
		kotlincArguments = listOf("-Xskip-metadata-version-check")
		usesKsp2 = precursorTools.contains("ksp2")
		if (!usesKsp2) {
			languageVersion = "1.9"
		}
	}

	@BeforeTest
	fun setup() {
		val buildFolder = File("build/$TEMP_FILES_FOLDER").apply { mkdirs() }
		tempFolder = File(buildFolder, "test/src").apply { mkdirs() }
		tempArgs = File(buildFolder, FILE_NAME_ARGS).apply {
			parentFile.mkdirs()
			writeText("[]")
		}
	}

	@AfterTest
	fun clean() {
		tempArgs.delete()
		tempFolder.deleteRecursively()
	}

	// region Generated files

	@Test
	fun `Not using @ComposeUIViewController will not generate any file`() {
		val code = CodeTemplates.screenWithoutAnnotations()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
		assertTrue(TestFileUtils.hasNoGeneratedFiles(compilation))
	}

	@Test
	fun `Not using @ComposeUIViewControllerState will generate files without state`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithoutState()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedKotlinFiles = TestFileUtils.findGeneratedKotlinFile(compilation, "ScreenUIViewController.kt")
		assertTrue(generatedKotlinFiles.isNotEmpty())

		val generatedKotlinFile = generatedKotlinFiles.first().readText()
		assertEquals(
			ExpectedOutputs.kotlinUIViewControllerWithoutState(params = "data: SomeClass, value: Int, callBack: () -> Unit"),
			generatedKotlinFile
		)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val generatedSwiftFile = generatedSwiftFiles.first().readText()
		assertEquals(
			ExpectedOutputs.swiftRepresentableWithoutState(
				params = listOf(
					"data" to "SomeClass",
					"value" to "Int32", // Direct parameter uses native type
					"callBack" to "() -> Void"
				)
			),
			generatedSwiftFile
		)
	}

	@Test
	fun `Basic screen without params respects SwiftFormat Template`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.basicScreenWithoutStateAndParams()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val generatedSwiftFile = generatedSwiftFiles.first().readText()
		assertEquals(ExpectedOutputs.swiftFormatTemplate1(), generatedSwiftFile)
	}

	@Test
	fun `Composable functions properly using lib annotations will generate respective UIViewController and UIViewControllerRepresentable files`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.multipleScreensWithDifferentStates()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
		assertEquals(
			4,
			TestFileUtils.countGeneratedFiles(
				compilation,
				"ScreenAUIViewController.kt", "ScreenAUIViewControllerRepresentable.swift",
				"ScreenBUIViewController.kt", "ScreenBUIViewControllerRepresentable.swift"
			),
		)

		val generatedKotlinFiles = TestFileUtils.findGeneratedKotlinFile(compilation, "ScreenAUIViewController.kt")
		val generatedKotlinFile = generatedKotlinFiles.first().readText()
		assertEquals(ExpectedOutputs.kotlinUIViewControllerWithState(), generatedKotlinFile)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenAUIViewControllerRepresentable.swift")
		val generatedSwiftFile = generatedSwiftFiles.first().readText()
		assertEquals(ExpectedOutputs.swiftRepresentableWithState(functionName = "ScreenA", stateType = "ViewAState"), generatedSwiftFile)
	}

	@Test
	fun `Composable functions from different files are parsed once only once`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val data = CodeTemplates.viewStateFile(packageName = DATA_PACKAGE)
		val codeA = CodeTemplates.screenWithCrossPackageImport(functionName = "ScreenA")
		val codeB = CodeTemplates.screenWithCrossPackageImport(functionName = "ScreenB")

		val compilation = prepareCompilation(
			kotlin("ScreenA.kt", codeA),
			kotlin("ScreenB.kt", codeB),
			kotlin("Data.kt", data),
			*klibSourceFiles().toTypedArray()
		)

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
		assertEquals(
			4,
			TestFileUtils.countGeneratedFiles(
				compilation,
				"ScreenAUIViewController.kt", "ScreenAUIViewControllerRepresentable.swift",
				"ScreenBUIViewController.kt", "ScreenBUIViewControllerRepresentable.swift"
			)
		)
	}

	@Test
	fun `Composable functions in the same file are parsed once only once`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.multipleScreensInSameFile()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)
		assertEquals(
			6,
			TestFileUtils.countGeneratedFiles(
				compilation,
				"ScreenAUIViewController.kt", "ScreenAUIViewControllerRepresentable.swift",
				"ScreenBUIViewController.kt", "ScreenBUIViewControllerRepresentable.swift",
				"ScreenCUIViewController.kt", "ScreenCUIViewControllerRepresentable.swift"
			)
		)
	}

	@Test
	fun `When opaque is set to false it generates UIViewController with opaque configuration disabled`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithOpaqueDisabled()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedKotlinFiles = TestFileUtils.findGeneratedKotlinFile(compilation, "ScreenUIViewController.kt")
		assertTrue(generatedKotlinFiles.isNotEmpty())

		val generatedKotlinFile = generatedKotlinFiles.first().readText()
		assertEquals(ExpectedOutputs.kotlinUIViewControllerWithOpaqueDisabled(), generatedKotlinFile)
		assertContains(generatedKotlinFile, "opaque = false")
	}

	// endregion

	// region Annotation validation

	@Test
	fun `Only 1 @ComposeUIViewControllerState is allowed`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithMultipleStateAnnotations()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(if (usesKsp2) KotlinCompilation.ExitCode.INTERNAL_ERROR else KotlinCompilation.ExitCode.COMPILATION_ERROR, result.exitCode)
	}

	@Test
	fun `@Composable functions are not allowed as parameter`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithComposableParameter()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(if (usesKsp2) KotlinCompilation.ExitCode.INTERNAL_ERROR else KotlinCompilation.ExitCode.COMPILATION_ERROR, result.exitCode)
		assertContains(result.messages, InvalidParametersException().message!!)
	}

	@Test
	fun `Collection or Map parameters without type specification will throw TypeResolutionError`() {
		val testCases = listOf("List", "MutableList", "Set", "Map", "MutableMap")

		testCases.forEach { collectionType ->
			tempArgs.writeText(ModuleConfigs.singleModule())
			val code = screenWithParameterType(collectionType)
			val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())
			val result = compilation.compile()
			assertEquals(if (usesKsp2) KotlinCompilation.ExitCode.INTERNAL_ERROR else KotlinCompilation.ExitCode.COMPILATION_ERROR, result.exitCode)
		}

		val codeWithReturnType = screenWithParameterType("List")
		tempArgs.writeText(ModuleConfigs.singleModule())
		val compilationReturn = prepareCompilation(kotlin("Screen.kt", codeWithReturnType), *klibSourceFiles().toTypedArray())
		val resultReturn = compilationReturn.compile()
		assertEquals(if (usesKsp2) KotlinCompilation.ExitCode.INTERNAL_ERROR else KotlinCompilation.ExitCode.COMPILATION_ERROR, resultReturn.exitCode)
	}

	// endregion

	// region frameworkBaseName (ModulesJson)

	@Test
	fun `When frameworkBaseName is provided via ModulesJson it is used in generated Swift file`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithFrameworkOverride()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertContains(generatedSwiftFiles.first().readText(), "import ComposablesFramework")
	}

	@Test
	fun `Empty frameworkBaseName in ModulesJson entry throws EmptyFrameworkBaseNameException`() {
		tempArgs.writeText(ModuleConfigs.singleModule(framework = ""))
		val code = CodeTemplates.basicScreenWithState()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(if (usesKsp2) KotlinCompilation.ExitCode.INTERNAL_ERROR else KotlinCompilation.ExitCode.COMPILATION_ERROR, result.exitCode)
		assertContains(result.messages, EmptyFrameworkBaseNameException().message!!)
	}

	@Test
	fun `Empty ModulesJson throws EmptyFrameworkBaseNameException`() {
		val code = CodeTemplates.screenWithEmptyFramework()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(if (usesKsp2) KotlinCompilation.ExitCode.INTERNAL_ERROR else KotlinCompilation.ExitCode.COMPILATION_ERROR, result.exitCode)
		assertContains(result.messages, EmptyFrameworkBaseNameException().message!!)
	}

	// endregion

	// region Generic parameter types

	@Test
	fun `Processor handles generic types in parameters`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithGenericData()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "GenericData<KotlinInt>")
	}

	@Test
	fun `Processor handles complex nested generics correctly`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithComplexGenerics()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "Dictionary<String, Array<Dictionary<String, KotlinInt>>>")
		assertContains(swiftContent, "Array<Dictionary<String, String>>")
	}

	// endregion

	// region External modules and type aliases

	@Test
	fun `Types imported from different KMP modules will not produce Swift files by default`() {
		tempArgs.writeText(ModuleConfigs.twoModules())

		val dataCode = CodeTemplates.dataFile()
		val screenCode = CodeTemplates.screenWithExternalData()

		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", dataCode),
			*klibSourceFiles().toTypedArray()
		)

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val expectedSwiftOutput = ExpectedOutputs.swiftRepresentableWithExternalDependency()
		assertEquals(expectedSwiftOutput, generatedSwiftFiles.first().readText())
	}

	@Test
	fun `Types imported from different KMP modules will produce Swift files with composed types when swiftExport flag is true`() {
		tempArgs.writeText(ModuleConfigs.twoModules(moduleASwiftExport = true))

		val dataCode = CodeTemplates.dataFile()
		val screenCode = CodeTemplates.screenWithExternalData()

		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", dataCode),
			*klibSourceFiles().toTypedArray()
		)

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val expectedSwiftOutput = ExpectedOutputs.swiftRepresentableWithExternalDependencies(
			framework = Templates.DEFAULT_FRAMEWORK,
			framework2 = Templates.FRAMEWORK_2,
			functionName = "Screen"
		)

		assertEquals(expectedSwiftOutput, generatedSwiftFiles.first().readText())
	}

	@Test
	fun `TypeAliasForExternalDependencies file will be created when external dependencies exist without flattenPackage configurations`() {
		tempArgs.writeText(ModuleConfigs.treeModules(moduleASwiftExport = true, moduleBSwiftExport = true, moduleCSwiftExport = true))

		val dataCode = CodeTemplates.dataFile()
		val stateCode = CodeTemplates.viewStateFile()
		val screenCode = CodeTemplates.screenWithExternalStateAndData()

		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", dataCode),
			kotlin("State.kt", stateCode),
			*klibSourceFiles().toTypedArray()
		)

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "TypeAliasForExternalDependencies.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val expectedTypeAliasSwiftOutput = ExpectedOutputs.swiftTypeAliasForExternalDependencies()
		assertEquals(expectedTypeAliasSwiftOutput, generatedSwiftFiles.first().readText())
	}

	@Test
	fun `External types inside collections generate correct imports in Kotlin files`() {
		tempArgs.writeText(ModuleConfigs.twoModules())

		val dataCode = CodeTemplates.dataFile()
		val screenCode = CodeTemplates.screenWithExternalDataInCollections()

		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", dataCode),
			*klibSourceFiles().toTypedArray()
		)

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		// Verify Kotlin file has the import for external Data type
		val generatedKotlinFiles = TestFileUtils.findGeneratedKotlinFile(compilation, "ScreenUIViewController.kt")
		assertTrue(generatedKotlinFiles.isNotEmpty())

		val kotlinContent = generatedKotlinFiles.first().readText()
		assertContains(kotlinContent, "import $DATA_PACKAGE.Data")
		assertContains(kotlinContent, "items: List<Data>")
		assertContains(kotlinContent, "itemsMap: Map<String, Data>")
		assertContains(kotlinContent, "nestedItems: List<List<Data>>")
	}

	@Test
	fun `TypeAliasForExternalDependencies file will exclude external dependencies with flattenPackage configurations`() {
		tempArgs.writeText(
			ModuleConfigs.treeModules(
				moduleASwiftExport = true, moduleAFlattenPackage = true,
				moduleBSwiftExport = true, moduleBFlattenPackage = false,
				moduleCSwiftExport = true, moduleCFlattenPackage = true,
			)
		)

		val dataCode = CodeTemplates.dataFile()
		val stateCode = CodeTemplates.viewStateFile()
		val screenCode = CodeTemplates.screenWithExternalStateAndData()

		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", dataCode),
			kotlin("State.kt", stateCode),
			*klibSourceFiles().toTypedArray()
		)

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "TypeAliasForExternalDependencies.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())
		val expectedTypeAliasSwiftOutput = """
            // This file is auto-generated by KSP. Do not edit manually.
            // It contains typealias for external dependencies used in @ComposeUIViewController composables.
            // If you get errors about missing types, consider using the 'flattenPackage' property in KMP swiftExport settings.
            import ExportedKotlinPackages

            //This typealias can be avoided if you use the `flattenPackage = "com.mycomposable.data"` in KMP swiftExport settings
            typealias Data = ExportedKotlinPackages.com.mycomposable.data.Data
        """.trimIndent()
		assertEquals(expectedTypeAliasSwiftOutput, generatedSwiftFiles.first().readText())
	}

	@Test
	fun `Types in sub-packages of rootPackage are qualified with ExportedKotlinPackages`() {
		tempArgs.writeText(ModuleConfigs.singleModuleWithRootPackage("com.mycomposable", "com.mycomposable.test", "com.mycomposable.data"))
		val dataCode = CodeTemplates.dataFile()
		val screenCode = listOf(
			"package com.mycomposable.test",
			Templates.COMMON_IMPORTS,
			"import com.mycomposable.data.Data",
			"@ComposeUIViewController",
			"@Composable",
			"internal fun Screen(items: Set<Data>, onClick: (Data) -> Unit) { }"
		).joinToString("\n")
		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", dataCode),
			*klibSourceFiles().toTypedArray()
		)
		assertEquals(KotlinCompilation.ExitCode.OK, compilation.compile().exitCode)

		val swift = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift").first().readText()
		assertContains(swift, "import ExportedKotlinPackages")
		assertContains(swift, "public let items: Set<ExportedKotlinPackages.com.mycomposable.data.Data>")
		assertContains(swift, "onClick: @escaping (ExportedKotlinPackages.com.mycomposable.data.Data) -> Void")
	}

	@Test
	fun `Framework of a type used only inside a lambda or collection is imported`() {
		tempArgs.writeText(ModuleConfigs.twoModules(moduleASwiftExport = true, moduleBSwiftExport = true))
		val screenCode = listOf(
			"package com.mycomposable.test",
			Templates.COMMON_IMPORTS,
			"import com.mycomposable.data.Data",
			"@ComposeUIViewController",
			"@Composable",
			"internal fun Screen(onSelect: (Data) -> Unit, items: List<Data>) { }"
		).joinToString("\n")
		val compilation = prepareCompilation(
			kotlin("Screen.kt", screenCode),
			kotlin("Data.kt", CodeTemplates.dataFile()),
			*klibSourceFiles().toTypedArray()
		)
		assertEquals(KotlinCompilation.ExitCode.OK, compilation.compile().exitCode)

		val swift = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift").first().readText()
		assertContains(swift, "import ${Templates.FRAMEWORK_2}")
	}

	// endregion

	// region ObjC export type mapping

	@Test
	fun `Function parameters with Kotlin types will map to ObjC-Swift export types`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithKotlinTypes()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val expectedSwiftOutput = ExpectedOutputs.swiftRepresentableWithObjCTypes()
		assertEquals(expectedSwiftOutput, generatedSwiftFiles.first().readText())
	}

	@Test
	fun `Direct primitive parameters use native Swift types in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithDirectPrimitives()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let byteVal: Int8")
		assertContains(swiftContent, "let shortVal: Int16")
		assertContains(swiftContent, "let intVal: Int32")
		assertContains(swiftContent, "let longVal: Int64")
		assertContains(swiftContent, "let floatVal: Float")
		assertContains(swiftContent, "let doubleVal: Double")
		assertContains(swiftContent, "let boolVal: Bool")
		assertContains(swiftContent, "let stringVal: String")
	}

	@Test
	fun `Nullable primitive parameters use Kotlin wrappers in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithNullablePrimitives()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let intVal: KotlinInt?")
		assertContains(swiftContent, "let boolVal: KotlinBoolean?")
		assertContains(swiftContent, "let stringVal: String?") // Exception: String doesn't need wrapper
		assertContains(swiftContent, "let longVal: KotlinLong?")
	}

	@Test
	fun `Primitives inside closures use Kotlin wrappers in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithPrimitivesInClosures()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let onInt: (KotlinInt) -> Void")
		assertContains(swiftContent, "let onBool: (KotlinBoolean) -> Void")
		assertContains(swiftContent, "let onString: (String) -> Void") // Exception: String
		assertContains(swiftContent, "let onMultiple: (KotlinInt, KotlinBoolean, String) -> Void")
	}

	@Test
	fun `Primitives inside collections use Kotlin wrappers in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithPrimitivesInCollections()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let intList: Array<KotlinInt>")
		assertContains(swiftContent, "let boolSet: Set<KotlinBoolean>")
		assertContains(swiftContent, "let stringMap: Dictionary<String, KotlinInt>")
		assertContains(swiftContent, "let mutableIntList: NSMutableArray")
		assertContains(swiftContent, "let mutableBoolSet: KotlinMutableSet<KotlinBoolean>")
		assertContains(swiftContent, "let mutableStringMap: NSMutableDictionary")
	}

	@Test
	fun `Mixed contexts use appropriate type conversions in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithMixedContexts()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let directInt: Int32")
		assertContains(swiftContent, "let nullableInt: KotlinInt?")
		assertContains(swiftContent, "let closureInt: (KotlinInt) -> Void")
		assertContains(swiftContent, "let listInt: Array<KotlinInt>")
		assertContains(swiftContent, "let genericInt: GenericData<KotlinInt>")
		assertContains(swiftContent, "let complexCallback: (Array<KotlinInt>) -> KotlinInt")
	}

	@Test
	fun `Nullable collections are handled correctly in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithNullableCollections()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let nullableList: Array<KotlinInt>?")
		assertContains(swiftContent, "let nullableElementList: Array<KotlinInt?>")
		assertContains(swiftContent, "let bothNullable: Array<KotlinInt?>?")
	}

	@Test
	fun `Char type is handled correctly in different contexts in ObjC export`() {
		tempArgs.writeText(ModuleConfigs.singleModule())
		val code = CodeTemplates.screenWithCharType()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let charVal: unichar")
		assertContains(swiftContent, "let nullableChar: Any?")
		assertContains(swiftContent, "let charList: Array<Any>")
		assertContains(swiftContent, "let charCallback: (Any) -> Void")
	}

	// endregion

	// region Swift export type mapping

	@Test
	fun `Function parameters with Kotlin types will map to Swift export types`() {
		tempArgs.writeText(ModuleConfigs.singleModule(swiftExportEnabled = true))
		val code = CodeTemplates.screenWithKotlinTypes()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val expectedSwiftOutput = ExpectedOutputs.swiftRepresentableWithSwiftExportTypes()
		assertEquals(expectedSwiftOutput, generatedSwiftFiles.first().readText())
	}

	@Test
	fun `Direct primitive parameters use native Swift types in Swift export`() {
		tempArgs.writeText(ModuleConfigs.singleModule(swiftExportEnabled = true))
		val code = CodeTemplates.screenWithDirectPrimitives()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let byteVal: Int8")
		assertContains(swiftContent, "let shortVal: Int16")
		assertContains(swiftContent, "let intVal: Int32")
		assertContains(swiftContent, "let longVal: Int64")
		assertContains(swiftContent, "let boolVal: Bool")
	}

	@Test
	fun `Primitives inside closures use native Swift types in Swift export`() {
		tempArgs.writeText(ModuleConfigs.singleModule(swiftExportEnabled = true))
		val code = CodeTemplates.screenWithPrimitivesInClosures()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		assertContains(swiftContent, "let onInt: (Int32) -> Void")
		assertContains(swiftContent, "let onBool: (Bool) -> Void")
		assertContains(swiftContent, "let onMultiple: (Int32, Bool, String) -> Void")
	}

	@Test
	fun `Primitives inside collections use native Swift types in Swift export`() {
		tempArgs.writeText(ModuleConfigs.singleModule(swiftExportEnabled = true))
		val code = CodeTemplates.screenWithPrimitivesInCollections()
		val compilation = prepareCompilation(kotlin("Screen.kt", code), *klibSourceFiles().toTypedArray())

		val result = compilation.compile()
		assertEquals(KotlinCompilation.ExitCode.OK, result.exitCode)

		val generatedSwiftFiles = findGeneratedSwiftFile(compilation, "ScreenUIViewControllerRepresentable.swift")
		assertTrue(generatedSwiftFiles.isNotEmpty())

		val swiftContent = generatedSwiftFiles.first().readText()
		// Swift export uses native types even inside collections
		assertContains(swiftContent, "let intList: Array<Int32>")
		assertContains(swiftContent, "let boolSet: Set<Bool>")
		assertContains(swiftContent, "let stringMap: Dictionary<String, Int32>")
		// Mutable collections in Swift export become regular collections
		assertContains(swiftContent, "let mutableIntList: Array<Int32>")
		assertContains(swiftContent, "let mutableBoolSet: Set<Bool>")
		assertContains(swiftContent, "let mutableStringMap: Dictionary<String, Int32>")
	}

	// endregion
}
