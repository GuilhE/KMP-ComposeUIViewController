# Changelog

## ["2.5.0-1.13.0-1"]
- Compatible with 2.5.0-1.13.0-1
- `modules.json` now also stores the module's Swift Export `rootPackage`, used by the KSP processor to qualify sub-package types.

## ["2.5.0-1.13.0"]
- Compatible with 2.5.0-1.13.0

## ["2.5.0-RC2-1.13.0-rc01"]
- Compatible with 2.5.0-RC2-1.13.0-rc01

## ["2.5.0-RC-1.12.2"]
- Compatible with 2.5.0-RC-1.12.2

## [2.5.0-Beta2-1.12.2-3]
- Compatible with 2.5.0-Beta2-1.12.2-3
- Fixes nested modules with the same project name (e.g. `:a:shared` and `:b:shared`) replacing each other's entry in `modules.json`: entries are now keyed by project path.
- Fixes `copyFilesToXcode` and `exportToSpm` deleting the whole temp folder, including `modules.json`, at the end of every build: they now delete only their own temp script, so the Configuration Cache is no longer invalidated on every Xcode build.

## [2.5.0-Beta2-1.12.2-2]
- Compatible with 2.5.0-Beta2-1.12.2-2
- Adds support to Gradle configuration cache

## [2.5.0-Beta2-1.12.2-1]
- Compatible with 2.5.0-Beta2-1.12.2-1
- Adds support for `export { swift { swiftPackageIntegration() } }` as an alternative to `xcodeIntegration()`: the Representables SPM package now auto-regenerates as a finalizer of `exportDebugSwiftPackage`/`exportReleaseSwiftPackage` too, declaring the exported Swift package as a normal local package dependency (`.package(path:)` + `.product(name:)`) instead of the `unsafeFlags`/pre-compiled-interfaces approach used for `xcodeIntegration()`'s `embedSwiftExportForXcode`. See the new `sample-swift-export-spm` sample.
- Fixes `EmptyFrameworkBaseNameException` when a `@ComposeUIViewController` function lives in a package that only exists in `iosMain` (e.g. `com.example.shared.ios` while `commonMain` only has `com.example.shared`): the plugin now also collects packages from the iOS source sets (`iosMain`, `appleMain`, `nativeMain` and the iOS targets' main source sets), not only from `commonMain`.
 
## [2.5.0-Beta2-1.12.2]
- Compatible with 2.5.0-Beta2-1.12.2
- Detects `moduleName`/`rootPackage` from the replacement `export { swift { } }` DSL too, not just the legacy `swiftExport { }` one (deprecated, scheduled for removal in Kotlin 2.7). The replacement DSL doesn't expose these values through a public API, so they're read back from the build script text — same approach already used to detect a module exported by a sibling project.

## [2.4.10-1.12.0]
- Compatible with 2.4.10-1.12.0

## [2.4.10-1.11.1]
- Compatible with 2.4.10-1.11.1

## [2.4.0-1.11.1-5]
- Compatible with 2.4.0-1.11.1-5

## [2.4.0-1.11.1-4]
- Compatible with 2.4.0-1.11.1-4

## [2.4.0-1.11.1-3]
- Compatible with 2.4.0-1.11.1-3

## [2.4.0-1.11.1-2]
- Compatible with 2.4.0-1.11.1-2

## [2.4.0-1.11.1-1]
- Compatible with 2.4.0-1.11.1-1

## [2.4.0-1.11.1]
- Compatible with 2.4.0-1.11.1

## [2.4.0-RC2-1.11.1]
- Compatible with 2.4.0-RC2-1.11.1

## [2.4.0-RC2-1.11.0-1]
- Compatible with 2.4.0-RC2-1.11.0-1

## [2.4.0-RC2-1.11.0]
- Compatible with 2.4.0-RC2-1.11.0

## [2.4.0-RC-1.11.0]
- Compatible with 2.4.0-RC-1.11.0

## [2.4.0-Beta2-1.11.0-rc01]
- Compatible with 2.4.0-Beta2-1.11.0-rc01

## [2.3.20-1.10.3-1]
- Compatible with 2.3.20-1.10.3-1

## [2.3.20-1.10.3]
- Compatible with 2.3.20-1.10.3

## [2.4.0-Beta1-1.11.0-beta01-1]
- Compatible with 2.4.0-Beta1-1.11.0-beta01-1

## [2.4.0-Beta1-1.11.0-beta01]
- Compatible with 2.4.0-Beta1-1.11.0-beta01

## [2.3.20-1.11.0-alpha04]
- Compatible with 2.3.20-1.11.0-alpha04

## [2.3.20-1.10.1]
- Compatible with 2.3.20-1.10.1

## [2.3.20-RC2-1.10.1]
- Compatible with 2.3.20-RC2-1.10.1

## [2.3.20-RC-1.10.1]
- Compatible with 2.3.20-RC-1.10.1

## [2.3.20-Beta2-1.10.1]
- Compatible with 2.3.20-Beta2-1.10.1

## [2.3.20-Beta2-1.10.0-1]
- Compatible with 2.3.20-Beta2-1.10.0-1

## [2.3.20-Beta2-1.10.0]
- Compatible with 2.3.20-Beta2-1.10.0
- Plugin now throws when no iOS export configuration is found, instead of defaulting to module name

## [2.3.20-Beta1-1.10.0]
- Compatible with 2.3.20-Beta1-1.10.0

## [2.3.20-Beta1-1.10.0-rc02]
- Compatible with 2.3.20-Beta1-1.10.0-rc02

## [2.3.0-1.10.0-rc02-6]
- Compatible with 2.3.0-1.10.0-rc02-6

## [2.3.0-1.10.0-rc02-5]
- Compatible with 2.3.0-1.10.0-rc02-5

## [2.3.0-1.10.0-rc02-4]
- Compatible with 2.3.0-1.10.0-rc02-4

## [2.3.0-1.10.0-rc02-3]
- Compatible with 2.3.0-1.10.0-rc02-3

## [2.3.0-1.10.0-rc02-2]
- Compatible with 2.3.0-1.10.0-rc02-2

## [2.3.0-1.10.0-rc02-1]
- Compatible with 2.3.0-1.10.0-rc02-1

## [2.3.0-1.10.0-rc02]
- Compatible with 2.3.0-1.10.0-rc02

## [2.3.0-RC3-1.10.0-rc02-4]
- Compatible with 2.3.0-RC3-1.10.0-rc02-4

## [2.3.0-RC3-1.10.0-rc02-3]
- Compatible with 2.3.0-RC3-1.10.0-rc02-3

## [2.3.0-RC3-1.10.0-rc02-2]
- Compatible with 2.3.0-RC3-1.10.0-rc02-2

## [2.3.0-RC3-1.10.0-rc02-1]
- Compatible with 2.3.0-RC3-1.10.0-rc02-1

## [2.3.0-RC3-1.10.0-rc02]
- Compatible with 2.3.0-RC3-1.10.0-rc02

## [2.3.0-RC2-1.10.0-rc01]
- Compatible with 2.3.0-RC2-1.10.0-rc01

## [2.3.0-RC-1.10.0-beta02]
- Compatible with 2.3.0-RC-1.10.0-beta02

## [2.3.0-RC-1.10.0-beta01]
- Compatible with 2.3.0-RC-1.10.0-beta01

## [2.3.0-Beta2-1.10.0-beta01]
- Compatible with 2.3.0-Beta2-1.10.0-beta01

## [2.3.0-Beta2-1.10.0-alpha03]
- Compatible with 2.3.0-Beta2-1.10.0-alpha03

## [2.3.0-Beta2-91-1.10.0-alpha03]
- Compatible with 2.3.0-Beta2-91-1.10.0-alpha03

## [2.2.21-1.9.1]
- Compatible with 2.2.21-1.9.1

## [2.3.0-Beta1-1.9.0]
- Compatible with 2.3.0-Beta1-1.9.0

## [2.3.0-dev-5897-1.9.0]
- Compatible with 2.3.0-dev-5897-1.9.0

## [2.2.20-1.9.0-rc01]
- Compatible with 2.2.20-1.9.0-rc01

## [2.3.0-dev-5897-1.9.0-rc01]
- Compatible with 2.3.0-dev-5897-1.9.0-rc01

## [2.2.20-RC2-1.9.0-rc01]
- Compatible with 2.2.20-RC2-1.9.0-rc01

## [2.3.0-dev-4778-1.9.0-beta03-1]
- Compatible with 2.3.0-dev-4778-1.9.0-beta03-1

## [2.3.0-dev-4778-1.9.0-beta03]
- Compatible with 2.3.0-dev-4778-1.9.0-beta03

## [2.2.20-RC-1.9.0-beta03]
- Compatible with 2.2.20-RC-1.9.0-beta03

## [2.2.10-1.9.0-beta03]
- Compatible with 2.2.10-1.9.0-beta03

## [2.2.0-1.8.2]
- Compatible with 2.2.0-1.8.2

## [2.1.21-1.8.1]
From now on `KMP-ComposeUIViewController` gradle plugin's version will map `Kotlin` and `Compose Multiplatform` versions
- Compatible with 2.1.21-1.8.1

## [1.2.10]
- Compatible with 2.1.21-1.8.1

## [1.2.9]
- Compatible with 2.1.21-1.8.0

## [1.2.8]
- Compatible with 2.1.20-1.8.0-beta02-BETA

## [1.2.7]
- Compatible with 2.1.20-1.8.0-beta01-BETA

## [1.2.6]
- Compatible with 2.1.10-1.8.0-alpha04-BETA

## [1.2.5]
- Compatible with 2.1.10-1.8.0-alpha03-BETA

## [1.2.4]
- Compatible with 2.1.0-1.8.0-alpha02-BETA

## [1.2.3]
- Compatible with 2.1.0-1.7.2-BETA

## [1.2.2]
- Changed file creation logic from `registerCopyFilesToXcodeTask`

## [1.2.1]
- Compatible with 2.1.0-1.7.1-BETA

## [1.2.0]
- Compatible with 2.0.21-1.7.0-BETA-1

## [1.1.11]
- Compatible with 2.0.21-1.7.0-BETA

## [1.1.10]
- Compatible with 2.0.21-1.7.0-rc01-BETA

## [1.1.9]
- Compatible with 2.0.20-1.7.0-rc01-BETA-1

## [1.1.8]
- Compatible with 2.0.20-1.7.0-beta01-BETA-2

## [1.1.7]
- Compatible with 2.0.20-1.7.0-beta01-BETA-1

## [1.1.6]
- Compatible with 2.0.20-1.7.0-alpha03-BETA-1

## [1.1.5]
- Adds flag to enable/disable experimental namespace feature ([2.0.20-Beta1-1.6.11-BETA-4])
- Compatible with 2.0.20-Beta1-1.6.11-BETA-7

## [1.1.4]
- Adds clean up task to remove temp files
- Compatible with 2.0.20-Beta1-1.6.11-BETA-6

## [1.1.3]
- Improves exportToXcode.sh
- Compatible with 2.0.20-Beta1-1.6.11-BETA-6

## [1.1.2]
- Compatible with 2.0.20-Beta1-1.6.11-BETA-5

## [1.1.1]
- Compatible with 2.0.20-Beta1-1.6.11-BETA-3

## [1.1.0]
- Removes the responsibility of ensuring that the `frameworkName` [parameter](https://github.com/GuilhE/KMP-ComposeUIViewController/blob/c821f0945c8a9e18da869df9d45dd5e7da1bbb83/kmp-composeuiviewcontroller-annotations/src/commonMain/kotlin/com/github/guilhe/kmp/composeuiviewcontroller/Annotations.kt#L13) is defined in all `@ComposeUIViewController` annotations, and matching the KMP module framework's [base name](https://github.com/GuilhE/KMP-ComposeUIViewController/blob/c821f0945c8a9e18da869df9d45dd5e7da1bbb83/sample/shared/build.gradle.kts#L25). It's now all done automatically.

## [1.0.1]
- Removes unique VERSION logic since KPS and Plugin will have different versions

## [1.0.0]
Hello world!