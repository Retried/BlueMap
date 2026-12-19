logger.lifecycle("""
## Building BlueMap ...
Java: ${System.getProperty("java.version")}
JVM: ${System.getProperty("java.vm.version")} (${System.getProperty("java.vendor")})
Arch: ${System.getProperty("os.arch")} 
""")

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven ("https://maven.minecraftforge.net" )
        maven ("https://maven.fabricmc.net/" )
        maven ("https://maven.neoforged.net/releases" )
    }
}

rootProject.name = "bluemap"

includeBuild("api")

include(":core")
include(":common")

// vendored libraries, compiled for Java 17
vendored("bluenbt")
vendored("bluecommands-core")
vendored("bluecommands-brigadier")

// This fork is a backport for Minecraft 1.19.2 (Forge 43), only cli and forge are maintained
implementation("cli")
implementation("forge")
//implementation("fabric")
//implementation("neoforge")
//implementation("paper")
//implementation("spigot")
//implementation("sponge")

fun vendored(name: String) {
    val project = ":$name"
    include(project)
    project(project).projectDir = file("libs/$name")
}

fun implementation(name: String) {
    val project = ":$name"
    include(project)
    project(project).projectDir = file("implementations/$name")
}
