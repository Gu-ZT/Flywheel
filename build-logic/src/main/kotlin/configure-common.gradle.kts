import dev.engine_room.gradle.versionOf

plugins {
    id("net.neoforged.moddev")
}

neoForge {
    version = versionOf("neoforge")
    validateAccessTransformers = true
    accessTransformers.from(rootProject.file("neoforge/src/main/resources/META-INF/accesstransformer.cfg"))
}
