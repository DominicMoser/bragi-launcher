plugins {
    id("java")
    id("application")
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "com.dmoser.codyssey.bragi"
version = "2.0"

repositories {
    mavenCentral()
    maven {
        isAllowInsecureProtocol = true
        url = uri(findProperty("repositoryUrl") as String)
        credentials.username = providers.gradleProperty("repositoryUsername").get()
        credentials.password = providers.gradleProperty("repositoryPassword").get()

    }
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    implementation("org.jline:jline:3.25.0")
    implementation("org.fusesource.jansi:jansi:2.4.1") // Replace with the latest version if needed
    implementation("com.dmoser.codyssey.bragi:vidar:1.1.7")
    implementation("com.dmoser.codyssey.bragi.snapcast:api:4.0-alpha-10")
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
        archiveBaseName.set("bragi") // Set to your desired jar name
        archiveClassifier.set("") // Empty to make it the default artifact
        archiveVersion.set(version.toString())
        manifest {
            attributes["Main-Class"] = application.mainClass.get() // <- Replace with your main class
        }
    }
}
