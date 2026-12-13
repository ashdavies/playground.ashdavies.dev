import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        plugins.apply(libs.plugins.android.library)
        plugins.apply(libs.plugins.kotlin.multiplatform)

        extensions.configure<KotlinMultiplatformExtension> {
            configure<KotlinMultiplatformAndroidLibraryTarget> {
                val androidProjectConvention = androidProjectConventionProvider.get()
                val compileSdkVersion = androidProjectConvention
                    .compileSdkVersion
                    .toInt()

                compileSdk {
                    version = release(compileSdkVersion) {
                        minorApiLevel = 2
                    }
                }

                minSdk = androidProjectConvention
                    .minSdkVersion
                    .toInt()
            }
        }
    }
}
