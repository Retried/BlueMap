plugins {
    bluemap.implementation
    bluemap.modrinth
    bluemap.curseforge
    alias ( libs.plugins.forgegradle )
    alias ( libs.plugins.jarjar )
    alias ( libs.plugins.renamer )
}

val supportedMinecraftVersions = listOf(
    "1.19.2"
)

val minecraftVersion = supportedMinecraftVersions.first()
val forgeVersion = "43.3.8"

// Forge for Minecraft 1.19.2 runs with SRG names in production, so the mod-jar needs to be
// re-obfuscated from the official (mojang) mappings to SRG. This is the MCPConfig version for 1.19.2.
val mcpConfigVersion = "1.19.2-20220805.130853"

val shadowInclude: Configuration = configurations.create("shadowInclude")
configurations.api.get().extendsFrom(shadowInclude)
jarJar.register();

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
}

dependencies {

    shadowInclude ( project( ":common" ) ) {
        exclude ( group = "com.google.code.gson", module = "gson" )
    }

    implementation ( minecraft.dependency("net.minecraftforge:forge:$minecraftVersion-$forgeVersion") )

    shadowInclude ( libs.bluecommands.brigadier ) {
        exclude ( group = "com.mojang", module = "brigadier" )
    }
    shadowInclude ( libs.adventure.gson ) {
        exclude ( group = "com.google.code.gson", module = "gson" )
    }

    // bluenbt is vendored and compiled for java 17, so it is shaded instead of jar-in-jar'd
    shadowInclude ( libs.bluenbt )

    "jarJar" ( libs.flow.math )

}

tasks.shadowJar {
    configurations = listOf(shadowInclude)

    // exclude jarInJar
    dependencies {
        exclude( dependency ( libs.flow.math.get() ) )
    }

    // adventure
    relocate ("net.kyori", "de.bluecolored.shadow.adventure")

    // airlift
    relocate ("io.airlift", "de.bluecolored.shadow.airlift")

    // caffeine
    relocate ("com.github.benmanes.caffeine", "de.bluecolored.shadow.caffeine")
    relocate ("org.checkerframework", "de.bluecolored.shadow.checkerframework")
    relocate ("com.google.errorprone", "de.bluecolored.shadow.errorprone")

    // dbcp2
    relocate ("org.apache.commons", "de.bluecolored.shadow.apache.commons")

    // configurate
    relocate ("org.spongepowered.configurate", "de.bluecolored.shadow.configurate")
    relocate ("com.typesafe.config", "de.bluecolored.shadow.typesafe.config")
    relocate ("io.leangen.geantyref", "de.bluecolored.shadow.geantyref")

    // lz4
    relocate ("net.jpountz", "de.bluecolored.shadow.jpountz")

    // bstats
    relocate ("org.bstats", "de.bluecolored.shadow.bstats")

}

tasks.withType(ProcessResources::class).configureEach {
    val replacements = mapOf(
        "version" to project.version,
        "minecraft_version" to minecraftVersion,
        "forge_version" to forgeVersion,
    )
    inputs.properties(replacements)
    filesMatching(listOf(
        "META-INF/mods.toml",
        "pack.mcmeta"
    )) { expand(replacements) }
}

val jarJarTask = tasks.named<Jar>("jarJar") {
    archiveFileName = "${project.name}-${project.version}-jarjar.jar"
}

val mergeShadowAndJarJar = tasks.register<Jar>("mergeShadowAndJarJar") {
    dependsOn( tasks.shadowJar, jarJarTask )
    from (
        zipTree( tasks.shadowJar.map { it.outputs.files.singleFile } ),
        zipTree( jarJarTask.map { it.outputs.files.singleFile } ).matching {
            include("META-INF/jarjar/**")
        }
    ).exclude(
        // not correctly relocated and not needed -> exclude
        "META-INF/services/net.kyori.adventure*",
        "META-INF/services/org.spongepowered.configurate*"
    )
    archiveFileName = "${project.name}-${project.version}-merged.jar"
}

renamer.mappings("net.minecraft:mappings_official:$mcpConfigVersion:map2srg@tsrg.gz")

val reobfJar = renamer.classes("reobfJar", mergeShadowAndJarJar) {
    libraries.from(configurations.compileClasspath)
    archiveClassifier = "reobf"

    // the renamer defaults to a java 8 toolchain, which is not available without toolchain-provisioning (e.g. on CI)
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
}

tasks.getByName<CopyFileTask>("release") {
    dependsOn( reobfJar )
    inputFile = reobfJar.flatMap { it.output }
}

modrinth {
    gameVersions.addAll(supportedMinecraftVersions)
}

curseforgeBlueMap {
    modLoaderGameVersion("forge")
    supportedMinecraftVersions.forEach {
        minecraftGameVersion(it)
    }
}
