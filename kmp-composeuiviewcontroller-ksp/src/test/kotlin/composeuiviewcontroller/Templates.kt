@file:Suppress("TestFunctionName", "SpellCheckingInspection", "unused")
@file:OptIn(ExperimentalCompilerApi::class)

package composeuiviewcontroller

import com.github.guilhe.kmp.composeuiviewcontroller.ksp.COMPOSABLE_ANNOTATION_NAME
import com.github.guilhe.kmp.composeuiviewcontroller.ksp.COMPOSABLE_STATE_ANNOTATION_NAME
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.kspSourcesDir
import java.io.File
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi

object Templates {

	const val TEST_PACKAGE = "com.mycomposable.test"
	const val DATA_PACKAGE = "com.mycomposable.data"
	const val STATE_PACKAGE = "com.mycomposable.state"
	const val DEFAULT_FRAMEWORK = "ComposablesFramework"
	const val FRAMEWORK_2 = "ComposablesFramework2"
	const val FRAMEWORK_3 = "ComposablesFramework3"
	val COMMON_IMPORTS = """
        import $COMPOSABLE_ANNOTATION_NAME
        import $COMPOSABLE_STATE_ANNOTATION_NAME
        import androidx.compose.runtime.Composable
    """.trimIndent()

	object DataClasses {
		val viewState = """
            data class ViewState(val field: Int = 0)
        """.trimIndent()

		val viewAState = """
            data class ViewAState(val field: Int)
        """.trimIndent()

		val viewBState = """
            data class ViewBState(val field: Int)
        """.trimIndent()

		val someClass = """
            data class SomeClass(val field: Int)
        """.trimIndent()

		val genericData = """
            data class GenericData<T>(val value: T)
        """.trimIndent()

		val data = """
            data class Data(val field: Int)
        """.trimIndent()
	}

	object Composables {
		fun composableWithoutAnnotation(
			functionName: String = "Screen",
			stateType: String = "ViewState"
		) = """
            @Composable
            fun $functionName(state: $stateType) { }
        """.trimIndent()

		fun simpleComposableWithoutState(
			functionName: String = "Screen",
			params: String
		) = """
            @ComposeUIViewController
            @Composable
            fun $functionName($params) { }
        """.trimIndent()

		fun simpleComposableWithState(
			functionName: String = "Screen",
			stateType: String = "ViewState",
			additionalParams: String = ""
		) = """
            @ComposeUIViewController
            @Composable
            fun $functionName(@ComposeUIViewControllerState state: $stateType${if (additionalParams.isNotEmpty()) ", $additionalParams" else ""}) { }
        """.trimIndent()

		fun simpleComposableWithoutParams(
			functionName: String = "Screen",
		) = """
            @ComposeUIViewController
            @Composable
            fun $functionName() { }
        """.trimIndent()

		fun composableWithStateAnnotationOnly(
			functionName: String = "Screen",
			stateType: String = "ViewState"
		) = """
            @Composable
            fun $functionName(@ComposeUIViewControllerState state: $stateType) { }
        """.trimIndent()
	}

	object CodeTemplates {
		fun viewStateFile(packageName: String = STATE_PACKAGE) = """
            package $packageName
            ${DataClasses.viewState}
        """.trimIndent()

		fun dataFile(packageName: String = DATA_PACKAGE) = """
            package $packageName
            ${DataClasses.data}
        """.trimIndent()

		fun basicScreenWithState(
			packageName: String = TEST_PACKAGE
		) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewState}
            
            ${Composables.simpleComposableWithState()}
        """.trimIndent()

		fun screenWithOpaqueDisabled(
			packageName: String = TEST_PACKAGE
		) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController(opaque = false)
            @Composable
            fun Screen(@ComposeUIViewControllerState state: ViewState) { }
        """.trimIndent()

		fun basicScreenWithoutStateAndParams(
			packageName: String = TEST_PACKAGE
		) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${Composables.simpleComposableWithoutParams()}
        """.trimIndent()

		fun screenWithoutState(
			packageName: String = TEST_PACKAGE
		) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.someClass}
            
            ${
			Composables.simpleComposableWithoutState(
				params = "data: SomeClass, value: Int, callBack: () -> Unit"
			)
		}
        """.trimIndent()

		fun screenWithoutAnnotations(packageName: String = TEST_PACKAGE) = """
            package $packageName
            
            import $COMPOSABLE_STATE_ANNOTATION_NAME
            import androidx.compose.runtime.Composable
            
            ${DataClasses.viewState}
            
            ${Composables.composableWithoutAnnotation()}
            
            ${Composables.composableWithStateAnnotationOnly("ScreenB")}
        """.trimIndent()

		fun multipleScreensInSameFile(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            import androidx.compose.ui.window.ComposeUIViewController
            import platform.UIKit.UIViewController
            import androidx.compose.runtime.*
            
            ${DataClasses.viewState}
            
            ${Composables.simpleComposableWithState("ScreenA")}
            
            ${Composables.simpleComposableWithState("ScreenB", additionalParams = "callBackA: () -> Unit")}
            
            ${
			Composables.simpleComposableWithState(
				"ScreenC",
				additionalParams = "callBackA: () -> Unit, callBackB: () -> Unit"
			)
		}
        """.trimIndent()

		fun multipleScreensWithDifferentStates(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewAState}
            ${DataClasses.viewBState}
            
            ${Composables.simpleComposableWithState("ScreenA", "ViewAState")}
            
            private fun dummy() {}
            
            ${Composables.simpleComposableWithState("ScreenB", "ViewBState")}
        """.trimIndent()

		fun screenWithKotlinTypes(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            import $packageName.ViewState                       
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                    @ComposeUIViewControllerState state: ViewState,
                    callBackA: () -> Unit,
                    callBackB: (List<Map<String, List<Int>>>) -> List<String>,
                    callBackS: (Set<Int>) -> Unit,
                    callBackC: (MutableList<String>) -> Unit,
                    callBackD: (Map<String, String>) -> Unit,
                    callBackE: (MutableMap<String, String>) -> Unit,
                    callBackF: (Byte) -> Unit,
                    callBackG: (UByte) -> Unit,
                    callBackH: (Short) -> Unit,
                    callBackI: (UShort) -> Unit,
                    callBackJ: (Int) -> Unit,
                    callBackK: (UInt) -> Unit,
                    callBackL: (Long) -> Unit,
                    callBackM: (ULong) -> Unit,
                    callBackN: (Float) -> Unit,
                    callBackO: (Double) -> Unit,
                    callBackP: (Boolean) -> Unit
            ) { }
        """.trimIndent()

		fun screenWithCrossPackageImport(
			functionName: String = "ScreenA",
			packageName: String = TEST_PACKAGE,
			dataPackage: String = DATA_PACKAGE,
		) = """
            package $packageName
            $COMMON_IMPORTS
            import $dataPackage.*
            
            ${Composables.simpleComposableWithState(functionName, "ViewState")}
        """.trimIndent()

		fun screenWithMultipleStateAnnotations(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController
            @Composable
            fun Screen(@ComposeUIViewControllerState state: ViewState, @ComposeUIViewControllerState state2: ViewState) { }
        """.trimIndent()

		fun screenWithComposableParameter(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                @ComposeUIViewControllerState state: ViewState,
                callback: () -> Unit,
                @Composable content: () -> Unit
            ) { }
        """.trimIndent()

		fun screenWithEmptyFramework(packageName: String = TEST_PACKAGE) = """
            package $packageName
            import $COMPOSABLE_ANNOTATION_NAME
            import $COMPOSABLE_STATE_ANNOTATION_NAME
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController
            @Composable
            fun Screen(@ComposeUIViewControllerState state: ViewState) { }
        """.trimIndent()

		fun screenWithFrameworkOverride(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController
            @Composable
            fun Screen(@ComposeUIViewControllerState state: ViewState) { }
        """.trimIndent()

		fun screenWithExternalData(packageName: String = TEST_PACKAGE) = """
            package $packageName
            import $COMPOSABLE_ANNOTATION_NAME
            import $COMPOSABLE_STATE_ANNOTATION_NAME
            import androidx.compose.runtime.Composable
            import $DATA_PACKAGE.Data
            
            @ComposeUIViewController
            @Composable
            fun Screen(data: Data) { }
        """.trimIndent()

		fun screenWithParameterType(parameterType: String, packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.viewState}
            
            @ComposeUIViewController
            @Composable
            fun Screen(@ComposeUIViewControllerState state: ViewState, callback: ($parameterType) -> Unit) { }
        """.trimIndent()

		fun screenWithGenericData(packageName: String = TEST_PACKAGE) = """
            package $packageName
            import $COMPOSABLE_ANNOTATION_NAME
            import androidx.compose.runtime.Composable
            
            ${DataClasses.genericData}
            
            @ComposeUIViewController
            @Composable
            fun Screen(data: GenericData<Int>) { }
        """.trimIndent()

		fun screenWithComplexGenerics(packageName: String = TEST_PACKAGE) = """
            package $packageName
            import $COMPOSABLE_ANNOTATION_NAME
            import androidx.compose.runtime.Composable
            
            @ComposeUIViewController
            @Composable
            fun Screen(callback: (Map<String, List<Map<String, Int>>>) -> List<Map<String, String>>) { }
        """.trimIndent()

		fun screenWithExternalStateAndData(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            import $DATA_PACKAGE.Data
            import $STATE_PACKAGE.ViewState

            @ComposeUIViewController
            @Composable
            fun Screen(@ComposeUIViewControllerState state: ViewState, data: Data) { }
        """.trimIndent()

		fun screenWithExternalDataInCollections(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            import $DATA_PACKAGE.Data

            @ComposeUIViewController
            @Composable
            fun Screen(
                items: List<Data>,
                itemsMap: Map<String, Data>,
                nestedItems: List<List<Data>>
            ) { }
        """.trimIndent()

		fun screenWithDirectPrimitives(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                byteVal: Byte,
                shortVal: Short,
                intVal: Int,
                longVal: Long,
                floatVal: Float,
                doubleVal: Double,
                boolVal: Boolean,
                stringVal: String
            ) { }
        """.trimIndent()

		fun screenWithNullablePrimitives(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                intVal: Int?,
                boolVal: Boolean?,
                stringVal: String?,
                longVal: Long?
            ) { }
        """.trimIndent()

		fun screenWithPrimitivesInClosures(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                onInt: (Int) -> Unit,
                onBool: (Boolean) -> Unit,
                onString: (String) -> Unit,
                onMultiple: (Int, Boolean, String) -> Unit
            ) { }
        """.trimIndent()

		fun screenWithPrimitivesInCollections(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                intList: List<Int>,
                boolSet: Set<Boolean>,
                stringMap: Map<String, Int>,
                mutableIntList: MutableList<Int>,
                mutableBoolSet: MutableSet<Boolean>,
                mutableStringMap: MutableMap<String, Int>
            ) { }
        """.trimIndent()

		fun screenWithMixedContexts(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            ${DataClasses.genericData}
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                directInt: Int,
                nullableInt: Int?,
                closureInt: (Int) -> Unit,
                listInt: List<Int>,
                genericInt: GenericData<Int>,
                complexCallback: (List<Int>) -> Int
            ) { }
        """.trimIndent()

		fun screenWithNullableCollections(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                nullableList: List<Int>?,
                nullableElementList: List<Int?>,
                bothNullable: List<Int?>?
            ) { }
        """.trimIndent()

		fun screenWithCharType(packageName: String = TEST_PACKAGE) = """
            package $packageName
            $COMMON_IMPORTS
            
            @ComposeUIViewController
            @Composable
            fun Screen(
                charVal: Char,
                nullableChar: Char?,
                charList: List<Char>,
                charCallback: (Char) -> Unit
            ) { }
        """.trimIndent()
	}

	object ModuleConfigs {
		fun singleModuleWithRootPackage(rootPackage: String, vararg packages: String) =
			"""[{"name":"module-test","packageNames":[${packages.joinToString(",") { "\"$it\"" }}],"frameworkBaseName":"$DEFAULT_FRAMEWORK",
            |"swiftExportEnabled":true,"flattenPackageConfigured":true,"rootPackage":"$rootPackage"}]""".trimMargin()

		fun singleModule(
			moduleName: String = "module-test",
			packageName: String = TEST_PACKAGE,
			framework: String = DEFAULT_FRAMEWORK,
			swiftExportEnabled: Boolean = false,
			flattenPackageConfigured: Boolean = false
		) = """[{"name":"$moduleName","packageNames":["$packageName"],"frameworkBaseName":"$framework","swiftExportEnabled":$swiftExportEnabled,
            |"flattenPackageConfigured":$flattenPackageConfigured}]""".trimMargin()

		fun twoModules(
			testFramework: String = DEFAULT_FRAMEWORK,
			dataFramework: String = FRAMEWORK_2,
		) = twoModules(moduleA = testFramework, moduleB = dataFramework)

		fun twoModules(
			moduleA: String = DEFAULT_FRAMEWORK,
			moduleASwiftExport: Boolean = false,
			moduleAFlattenPackage: Boolean = false,
			moduleB: String = FRAMEWORK_2,
			moduleBSwiftExport: Boolean = false,
			moduleBFlattenPackage: Boolean = false
		) = """
            [
                {"name":"module-test","packageNames":["$TEST_PACKAGE"],"frameworkBaseName":"$moduleA","swiftExportEnabled":$moduleASwiftExport,
                "flattenPackageConfigured":"$moduleAFlattenPackage"},
                {"name":"module-data","packageNames":["$DATA_PACKAGE"],"frameworkBaseName":"$moduleB","swiftExportEnabled":$moduleBSwiftExport,
                "flattenPackageConfigured":$moduleBFlattenPackage}
            ]
        """.trimIndent()

		fun treeModules(
			testFramework: String = DEFAULT_FRAMEWORK,
			dataFramework: String = FRAMEWORK_2,
			stateFramework: String = FRAMEWORK_3,
		) = treeModules(moduleA = testFramework, moduleB = dataFramework, moduleC = stateFramework)

		fun treeModules(
			moduleA: String = DEFAULT_FRAMEWORK,
			moduleASwiftExport: Boolean = false,
			moduleAFlattenPackage: Boolean = false,
			moduleB: String = FRAMEWORK_2,
			moduleBSwiftExport: Boolean = false,
			moduleBFlattenPackage: Boolean = false,
			moduleC: String = FRAMEWORK_3,
			moduleCSwiftExport: Boolean = false,
			moduleCFlattenPackage: Boolean = false
		) = """
            [
                {"name":"module-test","packageNames":["$TEST_PACKAGE"],"frameworkBaseName":"$moduleA","swiftExportEnabled":$moduleASwiftExport,
                "flattenPackageConfigured":$moduleAFlattenPackage},
                {"name":"module-data","packageNames":["$DATA_PACKAGE"],"frameworkBaseName":"$moduleB","swiftExportEnabled":$moduleBSwiftExport,
                "flattenPackageConfigured":$moduleBFlattenPackage},
                {"name":"module-state","packageNames":["$STATE_PACKAGE"],"frameworkBaseName":"$moduleC","swiftExportEnabled":$moduleCSwiftExport,
                "flattenPackageConfigured":$moduleCFlattenPackage}
            ]
        """.trimIndent()
	}

	object ExpectedOutputs {
		private fun withEscapingIfNeeded(type: String): String =
			if (type.contains("->") && !type.endsWith("?")) "@escaping $type" else type

		fun kotlinUIViewControllerWithoutState(
			packageName: String = TEST_PACKAGE,
			functionName: String = "Screen",
			params: String = "data: SomeClass, value: Int, callBack: () -> Unit"
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            @file:Suppress("unused")
            @file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
            package $packageName

            import androidx.compose.ui.window.ComposeUIViewController
            import platform.UIKit.UIViewController

            object ${functionName}UIViewController {
                fun make($params): UIViewController {
                    return ComposeUIViewController(configure = { opaque = true }) {
                        $functionName(${params.split(", ").joinToString(", ") { it.split(":")[0].trim() }})
                    }
                }
            }
        """.trimIndent()

		fun kotlinUIViewControllerWithState(
			packageName: String = TEST_PACKAGE,
			functionName: String = "ScreenA",
			stateType: String = "ViewAState"
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            @file:Suppress("unused")
            @file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
            package $packageName

            import androidx.compose.runtime.mutableStateOf
            import androidx.compose.ui.window.ComposeUIViewController
            import platform.UIKit.UIViewController

            object ${functionName}UIViewController {
                private val state = mutableStateOf<$stateType?>(null)

                fun make(): UIViewController {
                    return ComposeUIViewController(configure = { opaque = true }) {
                        state.value?.let { $functionName(it) }
                    }
                }

                fun update(state: $stateType) {
                    this.state.value = state
                }
            }
        """.trimIndent()

		fun kotlinUIViewControllerWithOpaqueDisabled(
			packageName: String = TEST_PACKAGE,
			functionName: String = "Screen",
			stateType: String = "ViewState"
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            @file:Suppress("unused")
            @file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
            package $packageName

            import androidx.compose.runtime.mutableStateOf
            import androidx.compose.ui.window.ComposeUIViewController
            import platform.UIKit.UIViewController

            object ${functionName}UIViewController {
                private val state = mutableStateOf<$stateType?>(null)

                fun make(): UIViewController {
                    return ComposeUIViewController(configure = { opaque = false }) {
                        state.value?.let { $functionName(it) }
                    }
                }

                fun update(state: $stateType) {
                    this.state.value = state
                }
            }
        """.trimIndent()

		fun swiftRepresentableWithoutState(
			framework: String = DEFAULT_FRAMEWORK,
			functionName: String = "Screen",
			params: List<Pair<String, String>> = listOf(
				"data" to "SomeClass",
				"value" to "KotlinInt",
				"callBack" to "() -> Void"
			),
			isSharedInstance: Boolean = false
		): String {
			val letProps = params.joinToString("\n    ") { "public let ${it.first}: ${it.second}" }
			val initParams = params.joinToString(", ") { (name, type) -> "$name: ${withEscapingIfNeeded(type)}" }
			val initBody = params.joinToString("\n    ") { "self.${it.first} = ${it.first}" }
			val publicInit = "public init($initParams) {\n    $initBody\n    }"
			val makeParams = params.joinToString(", ") { "${it.first}: ${it.first}" }
			return """
// This file is auto-generated by KSP. Do not edit manually.
import $framework
import SwiftUI

public struct ${functionName}Representable: UIViewControllerRepresentable {
    $letProps

    $publicInit

    public func makeUIViewController(context _: Context) -> UIViewController {
        ${functionName}UIViewController${if (isSharedInstance) ".shared" else "()"}.make($makeParams)
    }

    public func updateUIViewController(_: UIViewController, context _: Context) {
        // unused
    }
}

""".trimIndent()
		}

		fun swiftRepresentableWithState(
			framework: String = DEFAULT_FRAMEWORK,
			functionName: String = "Screen",
			stateType: String = "ViewState",
			isSharedInstance: Boolean = false
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            import $framework
            import SwiftUI

            public struct ${functionName}Representable: UIViewControllerRepresentable {
                @Binding public var state: $stateType
                public init(state: Binding<$stateType>) {
                self._state = state
                }

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${functionName}UIViewController${if (isSharedInstance) ".shared" else "()"}.make()
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    ${functionName}UIViewController${if (isSharedInstance) ".shared" else "()"}.update(state: state)
                }
            }

        """.trimIndent()

		fun swiftRepresentableWithExternalDependency(framework: String = DEFAULT_FRAMEWORK, functionName: String = "Screen") = """
            // This file is auto-generated by KSP. Do not edit manually.
            import $framework
            import SwiftUI

            public struct ${functionName}Representable: UIViewControllerRepresentable {
                public let data: Data
				
                public init(data: Data) {
                self.data = data
                }

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${functionName}UIViewController().make(data: data)
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    // unused
                }
            }

        """.trimIndent()

		fun swiftRepresentableWithExternalDependencies(
			framework: String = DEFAULT_FRAMEWORK,
			framework2: String = FRAMEWORK_2,
			functionName: String = "Screen"
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            import $framework
            import $framework2
            import SwiftUI

            public struct ${functionName}Representable: UIViewControllerRepresentable {
                public let data: Data
				
                public init(data: Data) {
                self.data = data
                }

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${functionName}UIViewController.shared.make(data: data)
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    // unused
                }
            }

        """.trimIndent()

		fun swiftRepresentableWithObjCTypes(
			framework: String = DEFAULT_FRAMEWORK,
			functionName: String = "Screen"
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            import $framework
            import SwiftUI

            public struct ${functionName}Representable: UIViewControllerRepresentable {
                @Binding public var state: ViewState
                public let callBackA: () -> Void
                public let callBackB: (Array<Dictionary<String, Array<KotlinInt>>>) -> Array<String>
                public let callBackS: (Set<KotlinInt>) -> Void
                public let callBackC: (NSMutableArray) -> Void
                public let callBackD: (Dictionary<String, String>) -> Void
                public let callBackE: (NSMutableDictionary) -> Void
                public let callBackF: (KotlinByte) -> Void
                public let callBackG: (KotlinUByte) -> Void
                public let callBackH: (KotlinShort) -> Void
                public let callBackI: (KotlinUShort) -> Void
                public let callBackJ: (KotlinInt) -> Void
                public let callBackK: (KotlinUInt) -> Void
                public let callBackL: (KotlinLong) -> Void
                public let callBackM: (KotlinULong) -> Void
                public let callBackN: (KotlinFloat) -> Void
                public let callBackO: (KotlinDouble) -> Void
                public let callBackP: (KotlinBoolean) -> Void
				
                public init(state: Binding<ViewState>, callBackA: @escaping () -> Void, callBackB: @escaping (Array<Dictionary<String, Array<KotlinInt>>>) -> Array<String>, callBackS: @escaping (Set<KotlinInt>) -> Void, callBackC: @escaping (NSMutableArray) -> Void, callBackD: @escaping (Dictionary<String, String>) -> Void, callBackE: @escaping (NSMutableDictionary) -> Void, callBackF: @escaping (KotlinByte) -> Void, callBackG: @escaping (KotlinUByte) -> Void, callBackH: @escaping (KotlinShort) -> Void, callBackI: @escaping (KotlinUShort) -> Void, callBackJ: @escaping (KotlinInt) -> Void, callBackK: @escaping (KotlinUInt) -> Void, callBackL: @escaping (KotlinLong) -> Void, callBackM: @escaping (KotlinULong) -> Void, callBackN: @escaping (KotlinFloat) -> Void, callBackO: @escaping (KotlinDouble) -> Void, callBackP: @escaping (KotlinBoolean) -> Void) {
                self._state = state
                self.callBackA = callBackA
                self.callBackB = callBackB
                self.callBackS = callBackS
                self.callBackC = callBackC
                self.callBackD = callBackD
                self.callBackE = callBackE
                self.callBackF = callBackF
                self.callBackG = callBackG
                self.callBackH = callBackH
                self.callBackI = callBackI
                self.callBackJ = callBackJ
                self.callBackK = callBackK
                self.callBackL = callBackL
                self.callBackM = callBackM
                self.callBackN = callBackN
                self.callBackO = callBackO
                self.callBackP = callBackP
                }

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${functionName}UIViewController().make(callBackA: callBackA, callBackB: callBackB, callBackS: callBackS, callBackC: callBackC, callBackD: callBackD, callBackE: callBackE, callBackF: callBackF, callBackG: callBackG, callBackH: callBackH, callBackI: callBackI, callBackJ: callBackJ, callBackK: callBackK, callBackL: callBackL, callBackM: callBackM, callBackN: callBackN, callBackO: callBackO, callBackP: callBackP)
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    ${functionName}UIViewController().update(state: state)
                }
            }

        """.trimIndent()

		fun swiftRepresentableWithSwiftExportTypes(
			framework: String = DEFAULT_FRAMEWORK,
			functionName: String = "Screen"
		) = """
            // This file is auto-generated by KSP. Do not edit manually.
            import $framework
            import SwiftUI

            public struct ${functionName}Representable: UIViewControllerRepresentable {
                @Binding public var state: ViewState
                public let callBackA: () -> Void
                public let callBackB: (Array<Dictionary<String, Array<Int32>>>) -> Array<String>
                public let callBackS: (Set<Int32>) -> Void
                public let callBackC: (Array<String>) -> Void
                public let callBackD: (Dictionary<String, String>) -> Void
                public let callBackE: (Dictionary<String, String>) -> Void
                public let callBackF: (Int8) -> Void
                public let callBackG: (UInt8) -> Void
                public let callBackH: (Int16) -> Void
                public let callBackI: (UInt16) -> Void
                public let callBackJ: (Int32) -> Void
                public let callBackK: (UInt32) -> Void
                public let callBackL: (Int64) -> Void
                public let callBackM: (UInt64) -> Void
                public let callBackN: (Float) -> Void
                public let callBackO: (Double) -> Void
                public let callBackP: (Bool) -> Void
				
                public init(state: Binding<ViewState>, callBackA: @escaping () -> Void, callBackB: @escaping (Array<Dictionary<String, Array<Int32>>>) -> Array<String>, callBackS: @escaping (Set<Int32>) -> Void, callBackC: @escaping (Array<String>) -> Void, callBackD: @escaping (Dictionary<String, String>) -> Void, callBackE: @escaping (Dictionary<String, String>) -> Void, callBackF: @escaping (Int8) -> Void, callBackG: @escaping (UInt8) -> Void, callBackH: @escaping (Int16) -> Void, callBackI: @escaping (UInt16) -> Void, callBackJ: @escaping (Int32) -> Void, callBackK: @escaping (UInt32) -> Void, callBackL: @escaping (Int64) -> Void, callBackM: @escaping (UInt64) -> Void, callBackN: @escaping (Float) -> Void, callBackO: @escaping (Double) -> Void, callBackP: @escaping (Bool) -> Void) {
                self._state = state
                self.callBackA = callBackA
                self.callBackB = callBackB
                self.callBackS = callBackS
                self.callBackC = callBackC
                self.callBackD = callBackD
                self.callBackE = callBackE
                self.callBackF = callBackF
                self.callBackG = callBackG
                self.callBackH = callBackH
                self.callBackI = callBackI
                self.callBackJ = callBackJ
                self.callBackK = callBackK
                self.callBackL = callBackL
                self.callBackM = callBackM
                self.callBackN = callBackN
                self.callBackO = callBackO
                self.callBackP = callBackP
                }

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ${functionName}UIViewController.shared.make(callBackA: callBackA, callBackB: callBackB, callBackS: callBackS, callBackC: callBackC, callBackD: callBackD, callBackE: callBackE, callBackF: callBackF, callBackG: callBackG, callBackH: callBackH, callBackI: callBackI, callBackJ: callBackJ, callBackK: callBackK, callBackL: callBackL, callBackM: callBackM, callBackN: callBackN, callBackO: callBackO, callBackP: callBackP)
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    ${functionName}UIViewController.shared.update(state: state)
                }
            }

        """.trimIndent()

		fun swiftTypeAliasForExternalDependencies() = """
            // This file is auto-generated by KSP. Do not edit manually.
            // It contains typealias for external dependencies used in @ComposeUIViewController composables.
            // If you get errors about missing types, consider using the 'flattenPackage' property in KMP swiftExport settings.
            import ExportedKotlinPackages

            //This typealias can be avoided if you use the `flattenPackage = "com.mycomposable.test"` in KMP swiftExport settings
            typealias ScreenUIViewController = ExportedKotlinPackages.com.mycomposable.test.ScreenUIViewController
            //This typealias can be avoided if you use the `flattenPackage = "com.mycomposable.data"` in KMP swiftExport settings
            typealias Data = ExportedKotlinPackages.com.mycomposable.data.Data
            //This typealias can be avoided if you use the `flattenPackage = "com.mycomposable.state"` in KMP swiftExport settings
            typealias ViewState = ExportedKotlinPackages.com.mycomposable.state.ViewState
        """.trimIndent()

		fun swiftFormatTemplate1() = """
            // This file is auto-generated by KSP. Do not edit manually.
            import $DEFAULT_FRAMEWORK
            import SwiftUI

            public struct ScreenRepresentable: UIViewControllerRepresentable {
                public init() {}

                public func makeUIViewController(context _: Context) -> UIViewController {
                    ScreenUIViewController().make()
                }

                public func updateUIViewController(_: UIViewController, context _: Context) {
                    // unused
                }
            }

        """.trimIndent()
	}

	object TestFileUtils {
		fun findGeneratedKotlinFile(compilation: KotlinCompilation, fileName: String): List<File> = compilation.kspSourcesDir
			.walkTopDown()
			.filter { it.name == fileName }
			.toList()

		fun findGeneratedSwiftFile(compilation: KotlinCompilation, fileName: String): List<File> = compilation.kspSourcesDir
			.walkTopDown()
			.filter { it.name == fileName }
			.toList()

		fun countGeneratedFiles(compilation: KotlinCompilation, vararg fileNames: String): Int = compilation.kspSourcesDir
			.walkTopDown()
			.filter { it.name in fileNames }
			.toList()
			.size

		fun hasNoGeneratedFiles(compilation: KotlinCompilation): Boolean = compilation.kspSourcesDir
			.walkTopDown()
			.filter { it.extension == "kt" || it.extension == "swift" }
			.toList()
			.isEmpty()
	}
}