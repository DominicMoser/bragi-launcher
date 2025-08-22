plugins {
    id("java")
    id("application")
    id("com.github.johnrengelman.shadow") version "8.1.1"
    id("maven-publish")
}

group = "com.dmoser.codyssey.bragi"
version = "2.0"

repositories {
    mavenCentral()
    maven("https://jitpack.io")
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    implementation("org.jline:jline:3.25.0")
    implementation("org.fusesource.jansi:jansi:2.4.1") // Replace with the latest version if needed
    implementation("com.github.DominicMoser:SnapcastApi:4.0-alpha-14")
    implementation("org.apache.logging.log4j:log4j-api:2.22.1")
    runtimeOnly("org.apache.logging.log4j:log4j-core:2.22.1")
    implementation("org.slf4j:slf4j-log4j12:2.0.17")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.19.0")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.19.0")
}

tasks.test {
    useJUnitPlatform()
}

application {
    // 👇 Replace with your actual main class (with package)
    mainClass.set("com.dmoser.codyssey.bragi.launcher.Launcher") // For Kotlin
    // Or for Java: mainClass.set("com.dmoser.codyssey.bragi.Main")
}

tasks {
    shadowJar {
        archiveBaseName.set("bragi-launcher") // Set to your desired jar name
        archiveClassifier.set("") // Empty to make it the default artifact
        archiveVersion.set("")
        manifest {
            attributes["Main-Class"] = application.mainClass.get() // <- Replace with your main class
        }
    }
}
