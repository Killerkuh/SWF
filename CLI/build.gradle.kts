plugins {
    steamwar.kotlin
    application
}

kotlin {
    jvmToolchain(21)
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

application {
    mainClass.set("de.steamwar.MainKt")
    applicationName = "sw"
}

dependencies {
    implementation(project(":CommonCore:SQL"))

    implementation("com.github.ajalt.clikt:clikt:5.0.3")
    implementation("com.github.ajalt.mordant:mordant:3.0.2")
    implementation(libs.logback)
    implementation("org.mariadb.jdbc:mariadb-java-client:3.3.1")

    implementation(libs.exposedCore)
    implementation(libs.exposedDao)
    implementation(libs.exposedJdbc)
    implementation(libs.exposedTime)
}
