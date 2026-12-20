package io.kmpbits.splash

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional

/**
 * Extension for configuring the KMP Splash screen.
 *
 * Example usage:
 * ```kotlin
 * kmpSplash {
 *     backgroundColor = SplashColor.hex("#FFFFFF")
 *     backgroundColorNight = SplashColor.rgb(26, 26, 46)
 *     logo = SplashLogo.resource("logo.png")
 * }
 * ```
 */
abstract class KmpSplashExtension {

    /** Background color for light mode. Mandatory. */
    @get:Input
    abstract val backgroundColor: Property<SplashColor>

    /**
     * Optional dark-mode background color. When set, a `values-night/themes.xml` is
     * generated for Android and iOS will use it when the system is in dark mode.
     */
    @get:Input
    @get:Optional
    abstract val backgroundColorNight: Property<SplashColor>

    /**
     * Logo for light mode. Use [SplashLogo.resource] for files in composeResources/drawable,
     * or [SplashLogo.path] for a custom path relative to the module.
     */
    @get:Input
    @get:Optional
    abstract val logo: Property<SplashLogo>

    /**
     * Optional logo for dark mode. If set, this file will be used when the system is in dark mode.
     */
    @get:Input
    @get:Optional
    abstract val logoDark: Property<SplashLogo>

    /**
     * Exit animation for the splash screen.
     *
     * Currently applied on **iOS only**. Android exit animation support is planned
     * for a future release.
     *
     * Defaults to [ExitAnimation.None].
     *
     * Example:
     * ```kotlin
     * exitAnimation = ExitAnimation.FadeOut(300)
     * ```
     */
    @get:Input
    @get:Optional
    abstract val exitAnimation: Property<ExitAnimation>

    /**
     * Path to the Xcode project folder that contains `Info.plist`.
     * Defaults to `"iosApp/iosApp"`.
     */
    @get:Input
    abstract val iosProjectPath: Property<String>

    /**
     * Path to the separate Android app module, relative to the root project.
     *
     * Use this when your project uses the new KMP structure where the Android app
     * lives in a dedicated module (e.g. `"androidApp"`), separate from `composeApp`.
     *
     * In either mode the plugin generates everything into the module's `build/` folder
     * (resources, a patched copy of the `AndroidManifest.xml`, and Kotlin sources) and
     * registers those generated directories into the Android app's source sets. Source
     * files are never modified in place.
     *
     * When not set (default), the plugin targets the current module's `androidMain`
     * sourceSets, which is the classic KMP structure.
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     backgroundColor = SplashColor.white
     *     androidAppPath = "androidApp"
     * }
     * ```
     */
    @get:Input
    @get:Optional
    abstract val androidAppPath: Property<String>

    /**
     * Overrides the inferred Compose Multiplatform resource package (the package that
     * contains the generated `Res` class, e.g. `com.example.myapp.generated.resources`).
     *
     * By default, the plugin reads this from `compose { resources { packageOfResClass = ... } }`
     * if you've set it, or replicates Compose's own default formula if you haven't. Set this
     * explicitly only if that auto-detection doesn't find the right value for your project.
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     resourcePackage = "com.example.myapp.generated.resources"
     * }
     * ```
     */
    @get:Input
    @get:Optional
    abstract val resourcePackage: Property<String>

    /**
     * How [logo] is fitted when rasterized for the Android splash icon and the generated app
     * icons. [LogoFit.Trim] (default) trims transparent borders and scales into each safe zone;
     * [LogoFit.AsIs] keeps your image exactly as drawn, padding included.
     *
     * Only applies to raster logos (PNG, JPEG, GIF, BMP); vector logos are copied through.
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     logo = SplashLogo.resource("logo_padded.png")
     *     logoFit = LogoFit.AsIs
     * }
     * ```
     */
    @get:Input
    abstract val logoFit: Property<LogoFit>

    /**
     * Overrides the fraction (0.0 exclusive to 1.0 inclusive) of each icon canvas the logo fills.
     * Smaller values add more padding. With [LogoFit.Trim] it replaces the built-in per-target
     * defaults (0.60 adaptive icon, 0.72 legacy/iOS icon, 0.66 splash icon); with [LogoFit.AsIs]
     * it scales the whole image (default 1.0).
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     logoScale = 0.5
     * }
     * ```
     */
    @get:Input
    @get:Optional
    abstract val logoScale: Property<Double>

    /**
     * Whether to generate an Android adaptive app icon (and legacy square/round PNG fallbacks)
     * from [logo] and [backgroundColor].
     *
     * Off by default — changing the app's launcher icon is a visible, home-screen-facing change,
     * so it's opt-in rather than automatic whenever [logo] is set.
     *
     * Requires [logo] to be set, in a rasterizable format (PNG, JPEG, GIF, or BMP — not WebP,
     * `.svg`, or Android vector `.xml`).
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     backgroundColor = SplashColor.white
     *     logo = SplashLogo.resource("logo.png")
     *     generateAppIcon = true
     * }
     * ```
     */
    @get:Input
    abstract val generateAppIcon: Property<Boolean>

    /**
     * Overrides `postSplashScreenTheme` with your own theme, instead of the plugin-generated
     * `Theme.App`.
     *
     * Needed if `MainActivity` extends `AppCompatActivity` (via `installKmpSplash()`):
     * `AppCompatActivity` requires an AppCompat-descended theme to be active by the time
     * `setContentView()` runs, and the generated `Theme.App` intentionally isn't one — pure
     * Compose apps shouldn't be forced onto AppCompat. Redefining `Theme.App` yourself in
     * `src/main/res` does **not** work as an override: the plugin's generated resources take
     * priority over your module's own `src/main/res` in AGP's resource merge, so your
     * definition would be silently ignored. Point this at your own, differently-named theme
     * instead — the plugin will reference it directly.
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     androidPostSplashTheme = "@style/Theme.MyApp"
     * }
     * ```
     */
    @get:Input
    @get:Optional
    abstract val androidPostSplashTheme: Property<String>

    /**
     * Which iOS UI toolkit the app uses. Defaults to [UiFramework.Compose].
     *
     * Set to [UiFramework.Native] for a KMP app with a SwiftUI iOS frontend: the plugin then
     * generates a `KmpSplashView.swift` into your Xcode project — no `splash-runtime`
     * dependency required — instead of the Compose `SplashInit.kt`.
     *
     * Example:
     * ```kotlin
     * kmpSplash {
     *     uiFramework = UiFramework.Native
     * }
     * ```
     */
    @get:Input
    @get:Optional
    abstract val uiFramework: Property<UiFramework>
}

/** Makes every unset property fall back to [legacy] (the old `splashScreen` block), then to the default. */
internal fun KmpSplashExtension.inheritFrom(legacy: KmpSplashExtension) {
    backgroundColor.convention(legacy.backgroundColor)
    backgroundColorNight.convention(legacy.backgroundColorNight)
    logo.convention(legacy.logo)
    logoDark.convention(legacy.logoDark)
    exitAnimation.convention(legacy.exitAnimation)
    iosProjectPath.convention(legacy.iosProjectPath.orElse("iosApp/iosApp"))
    androidAppPath.convention(legacy.androidAppPath)
    resourcePackage.convention(legacy.resourcePackage)
    logoFit.convention(legacy.logoFit.orElse(LogoFit.Trim))
    logoScale.convention(legacy.logoScale)
    generateAppIcon.convention(legacy.generateAppIcon.orElse(false))
    androidPostSplashTheme.convention(legacy.androidPostSplashTheme)
    uiFramework.convention(legacy.uiFramework.orElse(UiFramework.Compose))
}

internal fun KmpSplashExtension.isConfigured(): Boolean =
    listOf(
        backgroundColor,
        backgroundColorNight,
        logo,
        logoDark,
        exitAnimation,
        iosProjectPath,
        androidAppPath,
        resourcePackage,
        logoFit,
        logoScale,
        generateAppIcon,
        androidPostSplashTheme,
        uiFramework,
    ).any { it.isPresent }
