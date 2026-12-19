// Convention for third-party libraries that are vendored into this fork (see /libs),
// so that they can be compiled for Java 17 (Minecraft 1.19.2 / Forge 43).
plugins {
    id ( "bluemap.base" )
    java
    `java-library`
}

var libs = project.extensions.getByType(VersionCatalogsExtension::class).named("libs")

dependencies {
    compileOnly ( libs.findLibrary("jetbrains-annotations").get() )
    compileOnly ( libs.findLibrary("lombok").get() )
    annotationProcessor ( libs.findLibrary("lombok").get() )
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.withType(JavaCompile::class).configureEach {
    options.encoding = "utf-8"
    options.release = 17
}

tasks.withType(AbstractArchiveTask::class).configureEach {
    isReproducibleFileOrder = true
    isPreserveFileTimestamps = false
}
