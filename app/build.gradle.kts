import com.android.build.gradle.internal.tasks.factory.dependsOn

plugins {
    alias(libs.plugins.android.application)
}

kotlin {
    jvmToolchain(21)
}

// Keep the AOSP manifest package for Soong; AGP needs a copy without that attribute.
val standaloneManifest = layout.buildDirectory.file("generated/cn/AndroidManifest.xml")
val prepareStandaloneManifest = tasks.register("prepareStandaloneManifest") {
    val original = layout.projectDirectory.file("src/main/AndroidManifest.xml")
    inputs.file(original)
    outputs.file(standaloneManifest)
    doLast {
        val target = standaloneManifest.get().asFile
        target.parentFile.mkdirs()
        val text = original.asFile.readLines().filterNot {
            it.trimStart().startsWith("package=")
        }.joinToString(System.lineSeparator())
        target.writeText(text)
    }
}

android {
    sourceSets.getByName("main").manifest.srcFile(standaloneManifest)
	namespace = "ws.xsoh.etar"
	testNamespace = "com.android.calendar.tests"
	compileSdk = 37

	defaultConfig {
		minSdk = 24
		targetSdk = 37
        versionCode = 74
        versionName = "1.0.59.cn"
		applicationId = "cn.ying.etar"
		testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
	}

	buildTypes {
		release {
			// TODO: could be enabled for ProGuard minimization
			isMinifyEnabled = false
			resValue(
				"string",
				"search_authority",
				defaultConfig.applicationId + ".CalendarRecentSuggestionsProvider"
			)
		}

		debug {
			isMinifyEnabled = false

			applicationIdSuffix = ".debug"
			resValue(
				"string",
				"search_authority",
				defaultConfig.applicationId + ".debug.CalendarRecentSuggestionsProvider"
			)
		}
	}

	buildFeatures {
        buildConfig = true
		viewBinding = true
		resValues = true
	}

	lint {
		lintConfig = file("lint.xml")
		// TODO: Resolve lint errors due to 363aa9c237a33e9e1a40bdfd9039dcaaa855a5a0
		abortOnError = false
	}

	compileOptions {
		isCoreLibraryDesugaringEnabled = true

		sourceCompatibility(JavaVersion.VERSION_21)
		targetCompatibility(JavaVersion.VERSION_21)
	}

	useLibrary("android.test.base")
	useLibrary("android.test.mock")

	androidResources {
		generateLocaleConfig = false
	}

}

dependencies {
    implementation(files("libs/lunar-1.7.9.jar"))

	// Core
	implementation(libs.androidx.core)
	implementation(libs.androidx.preference)
	implementation(libs.androidx.appcompat)
	implementation(libs.androidx.constraintlayout)
	implementation(libs.google.android.material)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.concurrent.futures)
    testImplementation(libs.junit)
	testImplementation(libs.androidx.test.runner)
	androidTestImplementation(libs.androidx.test.runner)

	coreLibraryDesugaring(libs.android.tools.desugar)

	// Coroutines
	implementation(libs.kotlinx.coroutines.android)

	// https://mvnrepository.com/artifact/org.dmfs/lib-recur
	implementation(libs.dmfs.lib.recur)

	// lifecycle
	implementation(libs.androidx.lifecycle.livedata)
}


tasks.named("preBuild") { dependsOn(prepareStandaloneManifest) }

val sharedSigning = rootProject.file("../../tools/release-signing.gradle")
apply(from = if (sharedSigning.isFile) sharedSigning else rootProject.file("tools/release-signing.gradle"))
