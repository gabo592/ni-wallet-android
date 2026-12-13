import java.util.Properties
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension

plugins {
    jacoco
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun publicConfig(name: String): String =
    providers.environmentVariable(name).orNull ?: localProperties.getProperty(name, "")

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r") + "\""

android {
    namespace = "com.gaach.niwallet"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.gaach.niwallet"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "SUPABASE_URL", publicConfig("SUPABASE_URL").asBuildConfigString())
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", publicConfig("SUPABASE_PUBLISHABLE_KEY").asBuildConfigString())

    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    testImplementation(libs.robolectric)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.kotlinx.coroutines.test)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    coreLibraryDesugaring(libs.android.desugar)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.storage)
    implementation(libs.ktor.client.okhttp)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

val coverageClasses = files(
    fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
        exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*")
    }
)
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}
val coverageData = layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")

tasks.register<JacocoReport>("coverageReport") {
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(coverageClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(coverageData)
    reports { html.required = true; xml.required = true }
}

tasks.register<JacocoCoverageVerification>("coverageVerification") {
    dependsOn("coverageReport")
    classDirectories.setFrom(coverageClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(coverageData)
    violationRules {
        rule {
            limit { counter = "LINE"; minimum = "0.90".toBigDecimal() }
            limit { counter = "INSTRUCTION"; minimum = "0.90".toBigDecimal() }
            limit { counter = "BRANCH"; minimum = "0.90".toBigDecimal() }
        }
        rule {
            element = "SOURCEFILE"
            limit { counter = "LINE"; minimum = "0.90".toBigDecimal() }
        }
    }
}

abstract class VerifyTestStructure : DefaultTask() {
    @get:InputDirectory abstract val mainSources: DirectoryProperty
    @get:InputDirectory abstract val testSources: DirectoryProperty

    @TaskAction
    fun verify() {
        val mainSourceRoot = mainSources.get().asFile
        val testSourceRoot = testSources.get().asFile
        val problems = mutableListOf<String>()
        mainSourceRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { source ->
            val relative = source.relativeTo(mainSourceRoot)
            val expected = testSourceRoot.resolve(relative.parent.orEmpty()).resolve(source.nameWithoutExtension + "Test.kt")
            if (!expected.isFile) problems += "Missing test: ${expected.path}"
            else {
                val packageLine = source.readLines().firstOrNull { it.startsWith("package ") }
                if (expected.readLines().firstOrNull { it.startsWith("package ") } != packageLine)
                    problems += "Package mismatch: ${expected.path}"
            }
        }
        testSourceRoot.walkTopDown().filter { it.isFile && it.name.endsWith("Test.kt") }.forEach { test ->
            val relative = test.relativeTo(testSourceRoot)
            val source = mainSourceRoot.resolve(relative.parent.orEmpty()).resolve(test.name.removeSuffix("Test.kt") + ".kt")
            if (!source.isFile) problems += "Test without matching source: ${test.path}"
        }
        check(problems.isEmpty()) { problems.joinToString("\n") }
    }
}

tasks.register<VerifyTestStructure>("verifyTestStructure") {
    group = "verification"
    description = "Requires a matching package and FileNameTest.kt for each source file."
    mainSources.set(layout.projectDirectory.dir("src/main/java"))
    testSources.set(layout.projectDirectory.dir("src/test/java"))
}

tasks.named("check") { dependsOn("coverageVerification", "verifyTestStructure") }
