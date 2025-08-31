plugins {
    id("java")
    id("com.gradleup.shadow") version "8.3.9"
}

group = "ru.minecraftonly"
version = "from-26-07-25"


repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    testImplementation(platform("org.junit:junit-bom:5.9.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}


tasks {
    shadowJar {
        archiveBaseName.set("launcher-$version")
        archiveVersion.set("")
        archiveClassifier.set("")
//        duplicatesStrategy.set(DuplicatesStrategy.EXCLUDE)

        manifest {
            attributes("Main-Class" to "ru.minecraftonly.launcher.Main")
        }
    }
}

tasks.test {
    useJUnitPlatform()
}