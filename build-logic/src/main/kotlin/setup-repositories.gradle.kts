repositories {
    mavenCentral()
    maven("https://maven.neoforged.net/releases")
    exclusiveContent {
        forRepositories(
            maven {
                name = "Cjsah Maven"
                url = uri("https://server.cjsah.net:1002/maven/releases/")
            }
        )
        filter {
            includeGroup("dev.anvilcraft.lib")
            includeGroup("dev.dubhe")
        }
    }
}
