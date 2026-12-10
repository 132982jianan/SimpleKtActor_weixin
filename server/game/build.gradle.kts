plugins {
    id("java-conventions")
    kotlin("jvm")
}

dependencies {
    api(project(":common"))
    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(project(":center"))
    testImplementation(project(":chat"))
}
