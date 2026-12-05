# Changelog

## ["2.5.0-1.13.0-1"]
- Fixes Swift Export `cannot find type ... in scope` in the generated `*UIViewControllerRepresentable.swift` when a parameter type lives in a sub-package of the module's `rootPackage`: such types (including generic/collection/function type arguments) are now emitted as `ExportedKotlinPackages.<package>.<Type>` with `import ExportedKotlinPackages`.
- Fixes missing `import <Module>` in generated Representables when a type from another module is only used as a type argument (e.g. `(Class) -> Unit`, `List<T>`, `Set<T>`).

## ["2.5.0-1.13.0"]
- Kotlin 2.5.0
- CMP 1.13.0

## ["2.5.0-RC2-1.13.0-rc01"]
- Kotlin 2.5.0-RC2
- KSP 2.3.14
- CMP 1.13.0-rc01

## ["2.5.0-RC-1.12.2"]
- Kotlin 2.5.0-RC

## [2.5.0-Beta2-1.12.2-3]
- Fixes nested modules with the same project name replacing each other's entry in `modules.json` (`EmptyFrameworkBaseNameException`).
- Fixes the Gradle Configuration Cache being invalidated on every Xcode build ([issue 8](https://github.com/GuilhE/KMP-ComposeUIViewController/issues/8)): the export tasks no longer delete `modules.json`.

## [2.5.0-Beta2-1.12.2-2]

- Fixes [issue 8](https://github.com/GuilhE/KMP-ComposeUIViewController/issues/8): Support Gradle Configuration Cache.

## [2.5.0-Beta2-1.12.2-1]
- KSP 2.3.13
- Fixes [issue 7](https://github.com/GuilhE/KMP-ComposeUIViewController/issues/7): Collecting the module's packages from `commonMain` only.

## [2.5.0-Beta2-1.12.2]
- Kotlin 2.5.0-Beta2
- KSP 2.3.12
- CMP 1.12.2
- KSerialization 1.12.0

## [2.4.20-1.12.0]
- Kotlin 2.4.20
- KSP 2.3.11
- CMP 1.12.0
- Fixes `buildAllSamples` intermittently failing (`Platform is not supported`, or `embedAndSignAppleFrameworkForXcode`/`embedSwiftExportForXcode` silently disabling themselves):
  - All `clean`/`prepare`/`xcrun`/`xcodebuild` subprocesses now start from a minimal environment allowlist instead of inheriting the caller's full environment. A reused Gradle daemon never refreshes its process environment, so leftover Xcode build-phase variables (`PLATFORM_NAME`, `SDK_NAME`, `SWIFT_*`, ...) from a previous invocation — or from an IDE that injects them into its own Gradle daemon — could leak in and trip Kotlin's Xcode-environment detection.
  - `simulatorSdkVersion` no longer trusts `xcrun`'s raw stdout+stderr merge: if `xcrun` emits an "unknown environment variable" warning (exactly the kind of leaked variable above), it used to get woven straight into the derived `SDK_NAME`, corrupting it into a multi-line value that Kotlin's Xcode-requested-binary matching would silently reject. Only the line that actually looks like a version number is now trusted.
  - Each sample's `.gradle/` directory (Gradle's task-execution-history cache, never touched by `./gradlew clean`) is now deleted before every clean, since it can pin a task's `onlyIf` outcome to a stale environment snapshot.
  - `exportToSpm.sh` no longer silently falls back to a stub `Package.swift` when the expected KMP build output isn't found: it now waits briefly for it to appear and fails loudly with a clear message instead of exiting 0, so a mismatch surfaces immediately instead of downstream as a confusing Swift `'Binding' is only available in iOS 13.0 or newer`-style compile error.
  - The `prepare` step retries once (with `--info` diagnostics on the retry) if the embed task still doesn't produce output.

## [2.4.10-1.11.1]
- Kotlin 2.4.10
- KSP 2.3.10

> [!CAUTION]
> **Breaking change**: SPM export is now the default (previously opt-in via `experimentalSpmExport`). The old `xcodeproj`-gem-based export is
> still available, renamed to `legacyMode`.
>
> - **If you had `experimentalSpmExport = true`**: remove that line. Behavior is unchanged — SPM export is now the default, no other action needed.
> - **If you never set `experimentalSpmExport`** (i.e. you were using the `xcodeproj`-gem-based export): add `legacyMode = true` to your
>   `ComposeUiViewController` block to keep the current behavior. Everything else stays the same.
> - **If you want to move to the new default**: remove `legacyMode`/`experimentalSpmExport` entirely and run `./gradlew :<module>:createRepresentablesPackage`
>   once before your first Xcode build (the plugin also warns automatically if this step is missing). See [SPM export](README.md#spm-export).
>
> `experimentalSpmExport` has been removed (not deprecated) — referencing it after upgrading fails to compile with an "unresolved reference"
> error, so migration can't happen silently. Projects that are not ready to migrate should stay on a version below `2.4.10-1.11.1`; nothing forces
> an upgrade.
>
> Sample modules were renamed to match: `sample-objc-export-spm` → `sample-objc-export` (now the default-config sample), `sample-objc-export` →
> `sample-objc-export-legacy`, and the same pattern for `sample-swift-export*`.

## [2.4.0-1.11.1-5]
- Fixes silent framework corruption when a `ksp*` task's Gradle UP-TO-DATE check gets stuck on a stale, empty result (e.g. after an interrupted build): since nothing about the task's declared inputs changed since then, Gradle would otherwise keep skipping it forever, silently producing a framework missing the expected `UIViewController` symbols.
- Adds `configureKspOutputSelfHeal`: whenever a `ksp*` task's declared output has no `*UIViewController.kt` file despite `@ComposeUIViewController` annotations still being present in the module's Kotlin source, its `outputs.upToDateWhen` is overridden to force a real re-execution within the same build, logging a warning when it does. A no-op otherwise, so the normal KSP incremental cache is left untouched.
- `copyFilesToXcode` and `exportToSpm` perform the same annotation-vs-output check as a fallback safety net: if KSP output is still empty after the self-heal above (e.g. the underlying KSP run is itself non-deterministic), the build now fails immediately with an actionable message pointing to `./gradlew :<module>:kspKotlin<Target> --rerun-tasks`, instead of silently preserving stale Representables. The previous behavior (warn + preserve destination) is kept for the case where no annotations remain in source, which still indicates an intentional removal.

## [2.4.0-1.11.1-4]
- Fixes intermittent `Undefined symbols for architecture arm64` linker errors when using `experimentalSpmExport = true` with ObjC Export. The generated `Package.swift` now includes `linkerSettings: [.unsafeFlags(["-F", "...", "-framework", "<FrameworkName>"])]` alongside the existing `swiftSettings`, making the linker flag explicit instead of relying on Swift auto-linking (which is fragile in SPM static-library contexts).

## [2.4.0-1.11.1-3]
- Fixes `createRepresentablesPackage` and `exportToSpm` scripts crashing with `undefined method 'add_build_file'` — the `PBXBuildFile` entry is now omitted from the script since Xcode adds it automatically when it resolves the package on first build.

## [2.4.0-1.11.1-2]
- Fixes `deleteRepresentablesPackage`, `createRepresentablesPackage`, and `exportToSpm` scripts to detect and remove orphaned `XCSwiftPackageProductDependency` entries (entries without a `package` pointer left behind by previous manual or tool-assisted additions). These orphaned entries caused intermittent build failures — Xcode could resolve them from DerivedData cache, but failed with "cannot find type in scope" errors after a clean build or cache reset.

## [2.4.0-1.11.1-1]
- Adds `composeuiviewcontroller.metadataPath` to pass the absolute path passed by the Gradle plugin. This is always correct regardless of the 
  working directory at KSP execution time.

## [2.4.0-1.11.1]
- Kotlin 2.4.0 🥳
- Adds Gradle task `buildAllSamples` to test building all samples with a single command (`./gradlew buildAllSamples`)

## [2.4.0-RC2-1.11.1]
- CMP 1.11.0

### Experimental SPM export mode

#### Plugin

Adds `experimentalSpmExport = true` to `PluginParameters` as an alternative to the `xcodeproj`-gem-based export.
When enabled, the plugin generates a local Swift Package at `{iosAppFolderName}/{exportFolderName}/` instead of manipulating `project.pbxproj` on every build.
Works with **both Swift Export and ObjC Export** — no additional configuration required:

- New `PluginParameters` properties: `experimentalSpmExport`, `iosDeploymentTarget`, `swiftToolsVersion`
- `exportToSpm` task — hooks into `embedAndSignAppleFrameworkForXcode`, `embedSwiftExportForXcode`, and `syncFramework`; syncs KSP-generated Swift files to `Sources/{exportFolderName}/` and generates `Package.swift` using `unsafeFlags` to reference pre-compiled build artifacts, avoiding Xcode from recompiling the KMP module with a mismatched deployment target:
  - **Swift Export**: `unsafeFlags(["-I", "build/SPMBuild/SwiftInterfaces"])` — points to pre-compiled `.swiftmodule` interfaces
  - **ObjC Export**: `unsafeFlags(["-F", "build/xcode-frameworks/current"])` — adds the `.framework` directory to the Swift framework search path
- `createRepresentablesPackage` task — one-time setup that creates the stub `Package.swift` with a placeholder source file and automatically adds the `XCLocalSwiftPackageReference` to the Xcode project via xcodeproj gem (idempotent — safe to re-run after `./gradlew clean`)
- `deleteRepresentablesPackage` task — reverses the setup: removes the SPM package directory, build symlinks, and the Xcode project reference
- Stable symlinks so `Package.swift` does not change when switching between simulator/device or Debug/Release:
  - Swift Export: `build/SPMBuild/SwiftInterfaces` and `build/SPMPackage/OtherIncludes`
  - ObjC Export: `build/xcode-frameworks/current`
- `Placeholder.swift` is kept permanently in `Sources/{exportFolderName}/` to prevent the SPM "target is empty" error; it is excluded from `validateRepresentables` comparisons to avoid false stale warnings
- `Package.swift` is automatically reset to a stub after `./gradlew clean` so Xcode can open the project without SPM resolution errors
- `validateRepresentables` in SPM mode checks `Package.swift` existence and `Sources/{exportFolderName}/` (excluding `Placeholder.swift`) instead of the xcodeproj reference check

#### KSP Processor

Generated Swift `UIViewControllerRepresentable` structs now expose a fully public API required for cross-module access when using the SPM export mode:

- Stored properties changed from `let` to `public let`
- State binding changed from `@Binding var` to `@Binding public var`
- Explicit `public init(...)` generated for all structs — Swift's synthesised memberwise initialiser is `internal` by default, which makes it inaccessible from other modules; the generated init uses `Binding<T>` for the state parameter and `@escaping` for closure parameters
- Protocol conformance methods changed from `func` to `public func`
- Fixes `indentParameters` to use `lastOrNull { it.isNotEmpty() }` instead of `lastOrNull()`: the previous implementation returned zero indentation when a multi-line string (e.g. `letParameters`) was immediately followed by another multi-line string, causing the second block to be written at column 0

## Bug fixes

- Fixes `cleanTempFilesFolder` task failing with `--no-build-cache` under Gradle 9.5: removed `task.inputs.dir(tempFolder).optional()` which was causing a validation error when the temp folder does not exist yet

## [2.4.0-RC2-1.11.0-1]
- Fixes `modules.json` stale entries: module metadata is now replaced (not accumulated) on each
  configuration phase, preventing the KSP processor from picking up outdated `frameworkBaseName`
  or `packageNames` entries when module structure changes between builds
- Fixes `copyFilesToXcode` data loss: when no Swift files are found in the KSP output directory,
  existing Representables in the destination are now preserved instead of deleted — this guards
  against a Gradle UP-TO-DATE cache hit, or a KSP run that cleared its aggregating outputs before
  writing new ones (e.g. a mid-build failure triggered by a non-composable Kotlin change)
- Adds KSP output count log (`KSP output: N Swift file(s) found`) to make build diagnostics easier
- Adds `validateRepresentables` Gradle task to diagnose the full Representables pipeline without
  doing a build: checks KSP output, destination sync, and xcodeproj references, reporting
  `[OK]`, `[WARN]`, or `[FAIL]` for each step
- Fixes `rebuild_file_references` silent skip: when no Swift files are found on disk but the
  xcodeproj already has references, the script now warns about potential stale references and
  suggests `./gradlew clean` instead of silently exiting

## [2.4.0-RC2-1.11.0]
- Kotlin 2.4.0-RC2
- KSP 2.3.8

## [2.4.0-RC-1.11.0]
- Kotlin 2.4.0-RC
- CMP 1.11.0

## [2.4.0-Beta2-1.11.0-rc01]
- Kotlin 2.4.0-Beta2
- KSP 2.3.7
- CMP 1.11.0-rc01
- Serialization 1.11.0

## [2.3.20-1.10.3-1]
- Removes `frameworkBaseName`

## [2.3.20-1.10.3]
- CMP 1.10.3
- Deprecates `frameworkBaseName`
- Fixes false KSP UP-TO-DATE cache hits: `modules.json` is now declared as a Gradle task input
  for all `ksp*` tasks, and its content hash is passed as a KSP processor argument — busting
  both the Gradle-level and KSP-internal incremental caches whenever module metadata changes.

## [2.4.0-Beta1-1.11.0-beta01-1]
- Fixes false KSP UP-TO-DATE cache hits: `modules.json` is now declared as a Gradle task input
  for all `ksp*` tasks, and its content hash is passed as a KSP processor argument — busting
  both the Gradle-level and KSP-internal incremental caches whenever module metadata changes.

## [2.4.0-Beta1-1.11.0-beta01]
- Kotlin 2.4.0-Beta1
- CMP 1.11.0-beta01

## [2.3.20-1.11.0-alpha04]
- CMP 1.11.0-alpha04

## [2.3.20-1.10.1]
- Kotlin 2.3.20

## [2.3.20-RC2-1.10.1]
- Kotlin 2.3.20-RC2

## [2.3.20-RC-1.10.1]
- Kotlin 2.3.20-RC
- KSP 2.3.6

## [2.3.20-Beta2-1.10.1]
- CMP 1.10.1
- Adds swiftFormat Task to format generated .swift files with `swiftformat` default rules. This task is executed after the KSP code generation.
- Fixed: Import generation now correctly handles external types nested in generic collections (List<Data>, Map<String, CustomType>, etc.)

## [2.3.20-Beta2-1.10.0]
- Kotlin 2.3.20-Beta2
- KSP 2.3.5
- Serialization 1.10.0

## [2.3.20-Beta1-1.10.0]
- CMP 1.10.0

## [2.3.20-Beta1-1.10.0-rc02]
- Kotlin 2.3.20-Beta1

## [2.3.0-1.10.0-rc02-6]
- Fixes `Processor` bug when fetching annotations parameters

## [2.3.0-1.10.0-rc02-5]
- Adds `opaque` property to `@ComposeUIViewController` to activate `ComposeUIViewController` `opaque` configuration.

## [2.3.0-1.10.0-rc02-4]
- Improves Processor `importsParsed` logic
- Adds new Sample with 3 cases:
  - `GradientScreenCompose`: 100% Compose UI with state managed by iOS
  - `GradientScreenSwift`: 100% Swift UI with state managed by iOS
  - `GradientScreenMixed`: 50% Compose UI with state managed by iOS and 50% Swift View inside Composable

## [2.3.0-1.10.0-rc02-3]

- Improves swift output to match `swiftformat` default rules

## [2.3.0-1.10.0-rc02-2]

- Improves swift output to match `swiftformat` default rules

## [2.3.0-1.10.0-rc02-1]

- Fixes state type in swift export and name in composable export

## [2.3.0-1.10.0-rc02]

- Kotlin 2.3.0

## [2.3.0-RC3-1.10.0-rc02-4]

- Global code review for improvements and optimization
- KSP 2.3.4

## [2.3.0-RC3-1.10.0-rc02-3]

- Fixes type conversion from Kotlin to Swift (from objcExport)

## [2.3.0-RC3-1.10.0-rc02-2]

- Improves Xcode code export script

## [2.3.0-RC3-1.10.0-rc02-1]

- Improves Xcode code export script and sets xcodeproj minimum version to 1.27.0

## [2.3.0-RC3-1.10.0-rc02]

- Kotlin 2.3.0-RC3
- CMP 1.10.0-rc02

## [2.3.0-RC2-1.10.0-rc01]

- Kotlin 2.3.0-RC2
- CMP 1.10.0-rc01

## [2.3.0-RC-1.10.0-beta01]

- CMP 1.10.0-beta02
- KSP 2.3.3
- Removes necessity of adding ksp dependency in the module that applies the plugin. User can still override KSP version by adding the dependency manually.

## [2.3.0-RC-1.10.0-beta01]

- Kotlin 2.3.0-RC
- KSP 2.3.2
- SerializationPlugin 2.3.0-RC

## [2.3.0-Beta2-1.10.0-beta01]

- CMP 1.10.0-beta01

## [2.3.0-Beta2-1.10.0-alpha03]

- Kotlin 2.3.0-Beta2

## [2.3.0-Beta2-91-1.10.0-alpha03]

- Kotlin 2.3.0-Beta2-91
- CMP 1.10.0-alpha03
- KSP 2.3.0

## [2.2.21-1.9.1]

- Kotlin 2.0.21
- CMP 1.9.1
- KSP 2.3.0

## [2.3.0-Beta1-1.9.0]

- Kotlin 2.3.0-Beta1

## [2.2.20-1.9.0]

- CMP 1.9.0

## [2.3.0-dev-5897-1.9.0]

- CMP 1.9.0

## [2.2.20-1.9.0-rc01]

- Kotlin 2.2.20
- SerializationPlugin 2.2.20

## [2.3.0-dev-5897-1.9.0-rc01]

- Kotlin 2.3.0-dev-5897
- CMP 1.9.0-rc01

## [2.2.20-RC2-1.9.0-rc01]

- Kotlin 2.2.20-RC2
- CMP 1.9.0-rc01

## [2.3.0-dev-4778-1.9.0-beta03-1]

Fixes bug in flattenConfigured logic

## [2.3.0-dev-4778-1.9.0-beta03]

- Kotlin 2.3.0-dev-4778

__Note:__ This development version is required for Swift Export support until the official release of Kotlin 2.3.0.

## [2.2.20-RC-1.9.0-beta03-1]

- Kotlin 2.2.20-RC
- Adds experimental support to Swift Export

**Note:** Kotlin 2.2.20-RC has the following issues with Swift Export: [KT-80347](https://youtrack.jetbrains.com/issue/KT-80347/Swift-Export-IllegalArgumentException-Collection-contains-more-than-one-matching-element), [KT-79889](https://youtrack.jetbrains.com/issue/KT-79889/K-N-swift-export-fails-under-several-different-conditions).  
Use `2.3.0-dev-4778-1.9.0-beta03` if you need Swift Export support.

## [2.2.10-1.9.0-beta03]

- Kotlin 2.2.10
- CMP 1.9.0-beta03

## [2.2.0-1.8.2]

- Kotlin 2.2.0
- KSP 2.0.2
- CMP 1.8.2

## [2.1.21-1.8.1]

- CMP 1.8.1

## [2.1.21-1.8.0]

- CMP 1.8.0 is [stable](https://blog.jetbrains.com/kotlin/2025/05/compose-multiplatform-1-8-0-released-compose-multiplatform-for-ios-is-stable-and-production-ready/) for iOS 🎉
- Kotlin 2.1.21
- KSP 2.0.1
- Kotlin 2.1.21
- Serialization 1.8.1
- SerializationPlugin 2.1.21

## [2.1.20-1.8.0-beta02-BETA]

- KSP 2.0.0
- CMP 1.8.0-beta02

## [2.1.20-1.8.0-beta01-BETA]

- Kotlin 2.1.20
- CMP 1.8.0-beta01

## [2.1.10-1.8.0-alpha04-BETA]

- KSP 1.0.31
- CMP 1.8.0-alpha04

## [2.1.10-1.8.0-alpha03-BETA]

- Kotlin 2.1.10
- KSP 1.0.30
- CMP 1.8.0-alpha03

## [2.1.0-1.8.0-alpha02-BETA]

- CMP 1.8.0-alpha02
- Serialization 1.8.0

## [2.1.0-1.7.2-BETA]

- CMP 1.7.2

## [2.1.0-1.7.1-BETA]

- Kotlin 2.1.0
- KSP 1.0.29
- CMP 1.7.1
- Removes junit dependencies
- Migrates to [ZacSweers/kotlin-compile-testing](https://github.com/ZacSweers/kotlin-compile-testing)

## [2.0.21-1.7.0-BETA-1]

- Fixes type resolve for Functions when `ksp.useKSP2=true`
- Adds generics to List, Map, MutableList and MutableMap

## [2.0.21-1.7.0-BETA]

- CMP 1.7.0

## [2.0.21-1.7.0-rc01-BETA]

- Kotlin 2.0.21
- KSP 1.0.25

## [2.0.20-1.7.0-rc01-BETA-1]

- CMP 1.7.0-rc01

## [2.0.20-1.7.0-beta01-BETA-2]

- Adds exception print to ModuleDecodeException
- Fixes `getFrameworkMetadataFromDisk()` throwing not found for cocoapods projects

## [2.0.20-1.7.0-beta01-BETA-1]

- CMP 1.7.0-beta01
- KSP 1.0.25

## [2.0.20-1.7.0-alpha03-BETA-1]

- Kotlin 2.0.20
- KSP 1.0.24
## [2.0.20-Beta1-1.6.11-BETA-7]

- Adds `experimentalNamespaceFeature` flag to enable/disable experimental feature to import types from external modules. Read more in [CHANGELOG.md#2020-beta1-1611-beta-4](CHANGELOG.md#2020-beta1-1611-beta-4)

## [2.0.20-Beta1-1.6.11-BETA-6]

- Fixes EmptyFrameworkBaseNameException bug (incorrectly using `contains` instead of `startsWith`)

## [2.0.20-Beta1-1.6.11-BETA-5]

- Fixes EmptyFrameworkBaseNameException bug

## [2.0.20-Beta1-1.6.11-BETA-4]

- Adds experimental feature to import types from external modules.

> [!CAUTION]
> There's an [actual limitation](https://kotlinlang.slack.com/archives/C3SGXARS6/p1719961104891399) on Kotlin Multiplatform where each binary framework is compiled as a "closed world“, meaning it's not possible to pass custom type between two frameworks even it’s the same in Kotlin.
>
> Let’s say I have two modules, `shared` and `shared-models`, each providing their own binary frameworks: “Shared” and “SharedModels” respectively. The `shared-models` contains a `data class Hello`, and the `shared` module `implements(project(":shared-models"))` and has a public method that takes `Hello` as a parameter.
>
> When these modules are exported to Swift, we see the following:
>
> SharedModels: `public class Hello : KotlinBase`  
> Shared: `public class Shared_modelsHello : KotlinBase`  
> Shared: `open func update(state: Shared_modelsHello)`
>
> Instead of:
>
> SharedModels: `public class Hello : KotlinBase`  
> Shared: `open func update(state: Hello)`
>
> It means that the "Shared" framework will include all this external dependencies (from the "SharedModel" in this case) and will generate new types to reference those external types. That's why we endup having `Shared_modelsHello` instead of just `Hello`.
>
> A workaround to "solve" this limitation is to use the `export()` function (inside `binaries.framework` configuration) to add a dependency to be exported in the framework.
> ```
> iosTarget.binaries.framework {
>    baseName = "Shared"
>    export(projects.sharedModels)
> }
> ```
> When using this approach this experimental feature should be disabled.

Modules that provide external dependencies must include the plugin in their `build.gradle`:

```
plugins {
    id("io.github.guilhe.kmp.plugin-composeuiviewcontroller")
}

ComposeUiViewController {
    autoExport = false
}
```

## [2.0.20-Beta1-1.6.11-BETA-3]

- Adds all KMP targets available to `kmp-composeuiviewcontroller-annotations`

## [2.0.20-Beta1-1.6.11-BETA-2]

- Compatible with Plugin 1.1.0

## [2.0.20-Beta1-1.6.11-BETA-1]

- Prepares Processor for Plugin 1.1.0 where it will be capable of checking for compilerArgs

## [2.0.20-Beta1-1.6.11-BETA]

- Kotlin 2.0.20-Beta1
- KSP 1.0.22

## [2.0.0-1.6.11-BETA-1]

- Improves `exportToXcode.sh`
- Renames iosApp sample to Gradient

## [2.0.0-1.6.11]

- Compose Multiplatform 1.6.11

## [2.0.0-1.6.10-BETA-4]

Reverts `@ComposeUIViewController` default parameter to `SharedComposables`

## [2.0.0-1.6.10-BETA-3]

`@ComposeUIViewController` uses `ComposeApp` as default parameter to match [Kotlin Multiplatform Wizard](https://kmp.jetbrains.com/)

## [2.0.0-1.6.10-BETA-2]

Removes the necessity for default values of `@ComposeUIViewControllerState`

## [2.0.0-1.6.10-BETA-1]

Allows `@ComposeUIViewController` without `@ComposeUIViewControllerState` for simples wrapper cases.

## [2.0.0-1.6.10-BETA]

- Gradle wrapper 8.6

From now on `KMP-ComposeUIViewController` version will map `Kotlin` and `Compose Multiplatform` versions

## [1.8.0-ALPHA]

- Kotlin 2.0.0
- KSP 1.0.21

## [1.8.0-ALPHA]

- Kotlin 2.0.0-RC3
- Compose 1.6.10

## [1.7.0-ALPHA]

- Kotlin 2.0.0-RC2
## [1.6.0-ALPHA]

- Kotlin 2.0.0-RC1
- KSP 1.0.20

## [1.5.0-ALPHA]

- Kotlin 1.9.23
- KSP 1.0.19

## [1.4.4-ALPHA]

- Adds `indentParameters` and `removeAdjacentEmptyLines` for better code indentation in `.swift` files.

## [1.4.3-ALPHA]

- Fixes Processor bug in `getFrameworkNameFromAnnotations()` function that was accepting empty values

## [1.4.2-ALPHA]

- Fixes Processor bug where functions that should be discarded from the analysis were not
- Sample updated with a use-case with a function parameter with a Kotlin primitive type

## [1.4.1-ALPHA]

Adds `kotlinTypeToSwift` function to reflect https://kotlinlang.org/docs/apple-framework.html#generated-framework-headers

## [1.4.0-ALPHA]

- Kotlin 1.9.22
- KSP 1.0.17

## [1.3.0-ALPHA]

- Kotlin 1.9.21
- KSP 1.0.15

## [1.2.0-ALPHA]

- Kotlin 1.9.20
- KSP 1.0.13

## [1.1.0-ALPHA]

- Adds capability to generate `.swift` files with `UIViewControllerRepresentables`.
- Adds script to include those generated files into `xcodeproj` to be accessible in iOS project;

## [1.0.0-ALPHA-1]

Hello world!