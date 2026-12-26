plugins {
    alias(libs.plugins.flywheel.gradle)
    alias(libs.plugins.configure.base)
    alias(libs.plugins.configure.common)
    alias(libs.plugins.setup.repositories)
}

val api = sourceSets.create("api")
val lib = sourceSets.create("lib")
val backend = sourceSets.create("backend")
val main = sourceSets.getByName("main")

transitiveSourceSets {
    compileClasspath = main.compileClasspath
    runtimeClasspath = main.runtimeClasspath

    sourceSet(api) {
        rootCompile()
        outgoingClasses()
    }
    sourceSet(lib) {
        rootCompile()
        compileClasspath(api)
        outgoing()
    }
    sourceSet(backend) {
        rootCompile()
        compileClasspath(api, lib)
        outgoing()
    }
    sourceSet(main) {
        compileClasspath(api, lib, backend)
        outgoing()
    }
    sourceSet(sourceSets.getByName("test")) {
        implementation(api, lib, backend, main)
    }
}

sourceSets.named("test") {
    compileClasspath += main.compileClasspath
    runtimeClasspath += main.runtimeClasspath
}

defaultPackageInfos {
    sources(api, lib, backend, main)
}

jarSets {
    create("api", api, lib).apply {
        addToAssemble()
        publish()
    }
}

dependencies {
    implementation(libs.bundles.anvillib)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
}
