plugins {
    steamwar.kotlin
}

dependencies {
    compileOnly(libs.paperapi21)
    compileOnly(project(":SpigotCore", "default"))
    compileOnly(project(":KotlinCore", "default"))
}