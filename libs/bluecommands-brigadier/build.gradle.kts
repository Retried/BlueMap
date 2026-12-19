// Vendored from https://github.com/TBlueF/BlueCommands (v2.0.0, MIT License)
plugins {
    bluemap.vendored
}

version = "2.0.0-java17"

dependencies {
    api ( project(":bluecommands-core") )
    compileOnly ( libs.brigadier )
}
