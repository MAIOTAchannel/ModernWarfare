plugins { java }

val mwGroup = providers.gradleProperty("mwGroup").getOrElse("com.github.MAIOTAchannel")
val mwVersion = providers.gradleProperty("mwVersion").getOrElse("v1.1.0")

repositories {
    if (mwGroup == "work.maiotanet") mavenLocal()       // ModernWarfare を自分で mvn install した場合 / after a local mvn install
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:26.3-R0.1-SNAPSHOT")
    compileOnly("$mwGroup:ModernWarfare:$mwVersion:api")
}

tasks.compileJava {
    options.release = 25
    options.encoding = "UTF-8"
}
