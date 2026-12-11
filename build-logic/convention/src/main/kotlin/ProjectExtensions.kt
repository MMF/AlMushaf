import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal object Sdk {
    // 37, not 36: Compose 1.12 will not build against anything older. Compiling against 37
    // changes no behaviour; the app targets 36 (TARGET), which is what Play and the platform go by.
    const val COMPILE = 37
    const val TARGET = 36
    const val MIN = 24
}

/** Shared Android settings for application and library modules. */
internal fun Project.configureAndroid(extension: CommonExtension) {
    extension.apply {
        compileSdk = Sdk.COMPILE
        defaultConfig.minSdk = Sdk.MIN
        defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        compileOptions.sourceCompatibility = JavaVersion.VERSION_17
        compileOptions.targetCompatibility = JavaVersion.VERSION_17
        // java.time on API 24-25.
        compileOptions.isCoreLibraryDesugaringEnabled = true
        testOptions.unitTests.isReturnDefaultValues = true
        lint.abortOnError = true
        lint.warningsAsErrors = false
        lint.disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        lint.disable += "UnsafeOptInUsageError"
    }
    configureKotlin()
    dependencies {
        add("coreLibraryDesugaring", libs.findLibrary("desugar-jdk-libs").get())
    }
}

internal fun Project.configureKotlin() {
    extensions.getByType<KotlinBaseExtension>().jvmToolchain(17)
    tasks.withType(KotlinCompilationTask::class.java).configureEach {
        val opts = compilerOptions
        if (opts is KotlinJvmCompilerOptions) opts.jvmTarget.set(JvmTarget.JVM_17)
        opts.freeCompilerArgs.addAll(
            "-Xannotation-default-target=param-property",
        )
    }
}
