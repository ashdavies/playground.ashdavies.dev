plugins {
    id("dev.ashdavies.android.library")
    id("dev.ashdavies.jvm")
    id("dev.ashdavies.kotlin")
    id("dev.ashdavies.wasm")
}

kotlin {
    android.namespace = "dev.ashdavies.sql"

    sourceSets {
        commonMain.dependencies {
            api(projects.platformSupport)
            api(libs.sqldelight.runtime)

            implementation(libs.sqldelight.async.extensions)
        }

        androidMain.dependencies {
            implementation(libs.sqldelight.android.driver)
        }

        jvmMain.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }

        wasmJsMain.dependencies {
            implementation(libs.sqldelight.web.driver)

            npm("@cashapp/sqldelight-sqljs-worker", libs.versions.cash.sqldelight.get())
            npm("sql.js", libs.versions.sqlJs.get())

            devNpm("copy-webpack-plugin", libs.versions.webPack.get())
        }
    }
}
