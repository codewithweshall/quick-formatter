plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.5.0"
}

group = "com.vishal.formatter"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("org.yaml:snakeyaml:2.0")

    intellijPlatform {

        intellijIdeaCommunity("2025.1")
    }
}

tasks.test {
    useJUnitPlatform()
}
java {

    toolchain {

        languageVersion.set(
            JavaLanguageVersion.of(21)
        )
    }
}