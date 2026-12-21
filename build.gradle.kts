plugins {
    `java-library`
    id("com.gradleup.shadow") version "8.3.5"
}

group = "dev.aqua"
version = "1.0.0"

java {
    toolchain {
        // Paper 26.3 is built and distributed against JDK 25 - see the README's
        // "Build environment notes" section for how to install it / adjust this
        // if your own server runs on a different JDK requirement.
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Dynamic "latest build of 26.3" coordinate, as recommended by docs.papermc.io.
    // Pin this to an exact build number (e.g. 26.3.build.42) for reproducible builds
    // once you've picked a version to ship.
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")

    // Bundled (shaded) into the final jar so the server doesn't need it installed separately.
    implementation("org.xerial:sqlite-jdbc:3.46.1.3")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
    }

    processResources {
        filteringCharset = "UTF-8"
        expand("version" to project.version)
    }

    shadowJar {
        archiveClassifier.set("")
        // Avoids clashing with any other plugin that also bundles sqlite-jdbc.
        relocate("org.sqlite", "dev.aqua.libs.sqlite")
    }

    build {
        dependsOn(shadowJar)
    }
}
