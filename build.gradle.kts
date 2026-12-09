import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.compose") version "2.3.21"
    id("org.jetbrains.compose") version "1.12.2"
}

group = "edu.psu.coursescheduler"
version = "1.0.0"

repositories {
    mavenCentral()
    google()
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.9.0")
    implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
    // Network client for the Derby (Java DB) server the app connects to.
    implementation("org.apache.derby:derbyclient:10.16.1.1")

    testImplementation(kotlin("test"))
    testRuntimeOnly("org.apache.derby:derby:10.16.1.1") // in-memory database for tests
}

kotlin {
    jvmToolchain(21)
}

compose.desktop {
    application {
        mainClass = "MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Dmg, TargetFormat.Msi)
            packageName = "CourseScheduler"
            packageVersion = "1.0.0"
            modules("java.sql")
        }
    }
}

tasks.test {
    useJUnitPlatform()
    systemProperty("derby.stream.error.file", layout.buildDirectory.file("derby.log").get().asFile.path)
}
