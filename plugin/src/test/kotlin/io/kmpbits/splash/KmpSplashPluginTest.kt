package io.kmpbits.splash

import org.gradle.api.Project
import org.gradle.api.internal.project.ProjectInternal
import org.gradle.testfixtures.ProjectBuilder
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class KmpSplashPluginTest {
    @Test
    fun `plugin registers kmpSplash extension`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        assertNotNull(project.extensions.findByName("kmpSplash"))
    }

    private fun legacyExtension(project: Project) =
        project.extensions.getByName("splashScreen") as KmpSplashExtension

    @Test
    fun `deprecated splashScreen block still configures the tasks`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        val legacy = legacyExtension(project)
        legacy.uiFramework.set(UiFramework.Native)
        legacy.generateAppIcon.set(true)

        val task = project.generateLaunchScreenTask()
        assertEquals(UiFramework.Native, task.uiFramework.get())
        assertEquals(true, task.generateAppIcon.get())
    }

    @Test
    fun `kmpSplash wins over the deprecated splashScreen block`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        legacyExtension(project).resourcePackage.set("com.example.old")
        project.extensions.getByType(KmpSplashExtension::class.java).resourcePackage.set("com.example.new")

        assertEquals("com.example.new", project.generateLaunchScreenTask().resourcePackage.get())
    }

    @Test
    fun `plugin registers generateLaunchScreen task`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        assertNotNull(project.tasks.findByName("generateLaunchScreen"))
    }

    @Test
    fun `plugin registers generateAppIcon task`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        assertNotNull(project.tasks.findByName("generateAppIcon"))
    }

    @Test
    fun `generateAppIcon defaults to false`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        val ext = project.extensions.getByType(KmpSplashExtension::class.java)
        assertEquals(false, ext.generateAppIcon.get())
    }

    @Test
    fun `generateAppIcon flag is wired into the generateLaunchScreen task`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        val ext = project.extensions.getByType(KmpSplashExtension::class.java)
        ext.generateAppIcon.set(true)

        assertEquals(true, project.generateLaunchScreenTask().generateAppIcon.get())
    }

    @Test
    fun `uiFramework defaults to Compose`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        val ext = project.extensions.getByType(KmpSplashExtension::class.java)
        assertEquals(UiFramework.Compose, ext.uiFramework.get())
    }

    @Test
    fun `uiFramework is wired into the generateLaunchScreen task`() {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        val ext = project.extensions.getByType(KmpSplashExtension::class.java)
        ext.uiFramework.set(UiFramework.Native)

        assertEquals(UiFramework.Native, project.generateLaunchScreenTask().uiFramework.get())
    }

    @Test
    fun `requiresAndroidAppPathForNativeUi is true only when Android applies, uiFramework is Native, and androidAppPath is unset`() {
        assertTrue(requiresAndroidAppPathForNativeUi(appliesAndroid = true, uiFramework = UiFramework.Native, androidAppPathPresent = false))
        assertFalse(requiresAndroidAppPathForNativeUi(appliesAndroid = true, uiFramework = UiFramework.Native, androidAppPathPresent = true))
        assertFalse(requiresAndroidAppPathForNativeUi(appliesAndroid = false, uiFramework = UiFramework.Native, androidAppPathPresent = false))
        assertFalse(requiresAndroidAppPathForNativeUi(appliesAndroid = true, uiFramework = UiFramework.Compose, androidAppPathPresent = false))
    }

    @Test
    fun `does not throw when uiFramework is Native but no Android plugin is applied`() {
        val project = ProjectBuilder.builder().build() as ProjectInternal
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")

        val ext = project.extensions.getByType(KmpSplashExtension::class.java)
        ext.uiFramework.set(UiFramework.Native)

        project.evaluate() // must not throw — nothing Android to misconfigure
    }

    private fun evaluateWithLogoScale(scale: Double) {
        val project = ProjectBuilder.builder().build() as ProjectInternal
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("io.github.kmpbits.splash")
        project.extensions.getByType(KmpSplashExtension::class.java).logoScale.set(scale)
        project.evaluate()
    }

    @Test
    fun `logoScale outside 0 to 1 fails evaluation`() {
        for (invalid in listOf(-0.5, 0.0, 1.5)) {
            val error = kotlin.test.assertFailsWith<Exception>("expected $invalid to be rejected") {
                evaluateWithLogoScale(invalid)
            }
            val messages = generateSequence<Throwable>(error) { it.cause }.mapNotNull { it.message }.toList()
            assertTrue(messages.any { "logoScale" in it }, "expected a logoScale message for $invalid, got $messages")
        }
    }

    @Test
    fun `logoScale within 0 to 1 passes evaluation`() {
        evaluateWithLogoScale(0.5)
        evaluateWithLogoScale(1.0)
    }

    @Test
    fun `ExitAnimation None toKotlinExpression returns null`() {
        kotlin.test.assertNull(ExitAnimation.None.toKotlinExpression())
    }

    @Test
    fun `ExitAnimation FadeOut toKotlinExpression returns correct expression`() {
        kotlin.test.assertEquals("ExitAnimation.FadeOut(300)", ExitAnimation.FadeOut(300).toKotlinExpression())
        kotlin.test.assertEquals("ExitAnimation.FadeOut(500)", ExitAnimation.FadeOut(500).toKotlinExpression())
    }

    @Test
    fun `ExitAnimation SlideUp toKotlinExpression returns correct expression`() {
        kotlin.test.assertEquals("ExitAnimation.SlideUp(400)", ExitAnimation.SlideUp(400).toKotlinExpression())
    }

    @Test
    fun `ExitAnimation SlideDown toKotlinExpression returns correct expression`() {
        kotlin.test.assertEquals("ExitAnimation.SlideDown(400)", ExitAnimation.SlideDown(400).toKotlinExpression())
    }

    /** A project with kotlin-multiplatform, org.jetbrains.compose and this plugin already applied. */
    private fun composeEnabledProject(): Pair<Project, ResourcesExtension> {
        val project = ProjectBuilder.builder().build()
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("org.jetbrains.compose")
        project.plugins.apply("io.github.kmpbits.splash")

        val resources = project.extensions.getByType(ComposeExtension::class.java)
            .extensions.getByType(ResourcesExtension::class.java)
        return project to resources
    }

    private fun Project.generateLaunchScreenTask() =
        tasks.getByName("generateLaunchScreen") as io.kmpbits.splash.tasks.GenerateLaunchScreenTask

    @Test
    fun `resourcePackage resolves the configured compose packageOfResClass`() {
        val (project, resources) = composeEnabledProject()
        resources.packageOfResClass = "com.example.custom.generated.resources"

        assertEquals("com.example.custom.generated.resources", project.generateLaunchScreenTask().resourcePackage.get())
    }

    @Test
    fun `resourcePackage DSL override wins over compose packageOfResClass`() {
        val (project, resources) = composeEnabledProject()
        resources.packageOfResClass = "com.example.fromcompose.generated.resources"

        val ext = project.extensions.getByType(KmpSplashExtension::class.java)
        ext.resourcePackage.set("com.example.fromoverride.generated.resources")

        assertEquals("com.example.fromoverride.generated.resources", project.generateLaunchScreenTask().resourcePackage.get())
    }

    @Test
    fun `resourcePackage falls back to Compose's own default formula`() {
        // Custom name/group needed before the plugins are applied, so this can't reuse
        // composeEnabledProject() as-is.
        val project = ProjectBuilder.builder().withName("my-module").build()
        project.group = "com.example"
        project.plugins.apply("org.jetbrains.kotlin.multiplatform")
        project.plugins.apply("org.jetbrains.compose")
        project.plugins.apply("io.github.kmpbits.splash")

        // Compose's own `asUnderscoredIdentifier()` (compose-gradle-plugin's
        // GenerateResourceAccessorsTask.kt) only replaces '-' with '_' (and prefixes a leading
        // digit with '_') — it doesn't touch '.', so a dotted group like "com.example" is passed
        // through as-is; only the hyphenated module name gets underscored.
        assertEquals("com.example.my_module.generated.resources", project.generateLaunchScreenTask().resourcePackage.get())
    }
}
