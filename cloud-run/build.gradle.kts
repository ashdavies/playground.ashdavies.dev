import dev.zacsweers.metro.gradle.ExperimentalMetroGradleApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

private object CloudRunConfig {
    const val PACKAGE_NAME = "dev.ashdavies.cloud"
    const val MAIN_CLASS = "${PACKAGE_NAME}.CloudRunServiceKt"
}

plugins {
    id("dev.ashdavies.cloud.build")
    id("dev.ashdavies.integration")
    id("dev.ashdavies.jvm")
    id("dev.ashdavies.kotlin")
    id("dev.ashdavies.properties")

    alias(libs.plugins.build.config)
    alias(libs.plugins.metro)
}

buildConfig {
    sourceSets.named("jvmIntegrationTest") {
        buildConfigField("APP_CHECK_TOKEN", stringPropertyOrNull("appCheckToken"))
    }

    buildConfigField("PROJECT_NUMBER", stringPropertyOrNull("projectNumber"))
    buildConfigField("VERSION_NAME", stringPropertyOrNull("versionName") ?: "UNKNOWN")

    packageName.set(CloudRunConfig.PACKAGE_NAME)
}

kotlin {
    explicitApiWarning()

    jvm {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        binaries {
            executable {
                mainClass.set(CloudRunConfig.MAIN_CLASS)
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.asgService)
            implementation(projects.core.http.client)

            implementation(libs.google.firebase.admin)
            implementation(libs.kotlinx.serialization.properties)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.server.auth.jwt)
            implementation(libs.ktor.server.call.logging)
            implementation(libs.ktor.server.compression)
            implementation(libs.ktor.server.conditional.headers)
            implementation(libs.ktor.server.content.negotiation)
            implementation(libs.ktor.server.default.headers)
            implementation(libs.ktor.server.host.common)
            implementation(libs.ktor.server.netty)
            implementation(libs.squareup.okio)
            implementation(libs.yubico.webauthn.server)
        }

        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.guava)
            runtimeOnly(libs.logback.classic)
        }

        commonTest.dependencies {
            implementation(projects.fixtures.events)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        jvmIntegrationTest.dependencies {
            implementation(projects.fixtures.events)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.server.test.host)
        }
    }
}

configurations.configureEach {
    exclude("io.ktor", "ktor-client-apache5")
}

@OptIn(ExperimentalMetroGradleApi::class)
metro.enableSuspendProviders = true

tasks.register<BuildImageTask>("deploy") {
    val jvmJar = tasks.getByName<Jar>("jvmJar")
    image.set(project.provider { project.property("image") as String })
    jarFile.set(jvmJar.archiveFile.get().asFile)
    mainClass.set(CloudRunConfig.MAIN_CLASS)
    runtimeClasspath.setFrom(project.configurations.getByName("jvmRuntimeClasspath"))
    dependsOn(jvmJar)
}
