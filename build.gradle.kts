import java.security.DigestInputStream
import java.security.MessageDigest
import java.io.OutputStream
import java.util.HexFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/*
 Sonoro - A software tool for estimating the audio-band signal-to-noise ratio of live receiver audio.
 Copyright (C) 2026  Dr Christos Bohoris

 This program is free software: you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation, either version 3 of the License, or
 any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
plugins {
    application
    jacoco
    pmd
    id("com.github.spotbugs") version "6.5.15"
}

group = "uk.co.connectina"
val versionPart = "1.0.2"
val buildDate = LocalDate.now()
val buildNumber = providers.environmentVariable("BUILD_NUMBER").orElse("0").get()
val releaseVersion = providers.gradleProperty("version").orNull
val appVersion = releaseVersion ?: versionPart
version = releaseVersion ?: "$versionPart-${buildDate.format(DateTimeFormatter.BASIC_ISO_DATE)}-$buildNumber"

val displayBuildDate = buildDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
val generatedVersionDir = layout.buildDirectory.dir("generated/sonoro-version")
val generateVersionProperties = tasks.register("generateVersionProperties") {
    val outputFile = generatedVersionDir.map { it.file("version.properties") }
    inputs.property("appVersion", appVersion)
    inputs.property("buildDate", displayBuildDate)
    inputs.property("buildNumber", buildNumber)
    outputs.file(outputFile)
    doLast {
        val target = outputFile.get().asFile
        target.parentFile.mkdirs()
        target.writeText("app.version=$appVersion\napp.date=$displayBuildDate\napp.build=$buildNumber\n", Charsets.UTF_8)
    }
}

tasks.processResources {
    dependsOn(generateVersionProperties)
    from(generatedVersionDir)
}

repositories { mavenCentral() }

// Apply a specific Java toolchain to ease working on different environments.
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

val javafxSdk = file(providers.gradleProperty("javafxLibPath")
    .orElse(providers.environmentVariable("PATH_TO_FX"))
    .orElse("/opt/javafx/lib").get())
val javafxJars = fileTree(javafxSdk) { include("javafx.*.jar", "jdk.jsobject.jar", "jdk-jsobject.jar") }

application {
    applicationName = "sonoro"
    mainClass.set("uk.co.connectina.sonoro.Main")

    applicationDefaultJvmArgs = listOf(
        "-Dfile.encoding=UTF-8",
        "-XX:+UseCompactObjectHeaders",
        "--enable-native-access=ALL-UNNAMED",
        "--enable-native-access=javafx.graphics",
        "--enable-native-access=javafx.web",
        "--module-path", javafxSdk.absolutePath,
        "--add-modules", "javafx.controls,javafx.fxml,javafx.web"
    )
}

tasks.register<JavaExec>("runSonoro") {
    group = "application"
    description = "Runs the Sonoro application"

    mainClass.set(application.mainClass)

    classpath = sourceSets.main.get().runtimeClasspath
    jvmArgs(application.applicationDefaultJvmArgs)
}

dependencies {
    compileOnly(javafxJars)
    testImplementation(javafxJars)
    // Apache Log4j
    implementation("org.apache.logging.log4j:log4j-core:2.25.6")
    implementation("org.apache.logging.log4j:log4j-api:2.25.6")

    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
}

tasks.test {
    useJUnitPlatform()
}

tasks.named<Jar>("jar") {
    // Custom JAR name
    archiveBaseName.set("sonoro")                   // the base name
    archiveVersion.set(project.version.toString())   // or empty if you don't want version
    archiveClassifier.set("")                        // ensures no "-plain" suffix

    // Custom manifest attributes
    manifest {
        attributes(
            "Implementation-Title" to "Sonoro",
            "Implementation-Version" to project.version,
            "Built-Date" to buildDate.toString(),
            "Build-Number" to buildNumber,
            "Main-Class" to application.mainClass.get()
        )
    }
}

jacoco { toolVersion = "0.8.16" }
tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports { xml.required.set(true); html.required.set(true) }
}

val releaseDependencies = configurations.runtimeClasspath.get().filter {
    it.extension.equals("jar", true) &&
        !it.name.startsWith("javafx", true) &&
        !it.name.startsWith("jdk-jsobject", true) &&
        !it.name.startsWith("jdk.jsobject", true)
}
val applicationJar = tasks.named<Jar>("jar").flatMap { it.archiveFile }
val releaseDirectory = layout.projectDirectory.dir("src/native/release-libs")

tasks.register("prepareReleaseLibs") {
    group = "distribution"
    description = "Prepare Sonoro and its platform-independent runtime JARs"
    dependsOn(tasks.jar)
    inputs.files(releaseDependencies)
    inputs.file(applicationJar)
    doLast {
        val destination = releaseDirectory.asFile
        val dependencies = releaseDependencies.files
        val names = dependencies.map { it.name } + "sonoro.jar"
        check(names.size == names.toSet().size) { "Duplicate release JAR names" }
        destination.mkdirs()
        dependencies.forEach { it.copyTo(destination.resolve(it.name), overwrite = true) }
        applicationJar.get().asFile.copyTo(destination.resolve("sonoro.jar"), overwrite = true)
        destination.listFiles()?.filter { it.isFile && it.extension.equals("jar", true) && it.name !in names }?.forEach {
            check(it.delete()) { "Cannot remove obsolete JAR: $it" }
        }
        // Both packaging hosts verify this exact JAR set; do not silently relabel or mix releases.
        val checksums = names.sorted().joinToString(separator = "\n", postfix = "\n") { name ->
            val digest = MessageDigest.getInstance("SHA-256")
            DigestInputStream(destination.resolve(name).inputStream(), digest).use {
                it.transferTo(OutputStream.nullOutputStream())
            }
            "${HexFormat.of().formatHex(digest.digest())}  $name"
        }
        destination.resolve("SHA256SUMS").writeText(checksums, Charsets.UTF_8)
        logger.lifecycle("Prepared ${names.size} JARs and SHA256SUMS in $destination")
    }
}

// Advisory production-code reliability analysis, aligned with Picondo.
spotbugs {
    toolVersion.set("4.10.2")
    ignoreFailures.set(true)
    effort.set(com.github.spotbugs.snom.Effort.MAX)
    reportLevel.set(com.github.spotbugs.snom.Confidence.LOW)
    includeFilter.set(file("config/spotbugs/reliability-inclusions.xml"))
}

tasks.withType<com.github.spotbugs.snom.SpotBugsTask>().configureEach {
    val reportName = name.removePrefix("spotbugs").replaceFirstChar { it.lowercaseChar() }
    reports.maybeCreate("html").apply {
        required.set(true)
        outputLocation.set(layout.buildDirectory.file("reports/spotbugs/$reportName.html"))
        setStylesheet("fancy-hist.xsl")
    }
    reports.maybeCreate("xml").apply {
        required.set(true)
        outputLocation.set(layout.buildDirectory.file("reports/spotbugs/$reportName.xml"))
    }
}

pmd {
    toolVersion = "7.29.0"
    isIgnoreFailures = true
    ruleSets = emptyList()
    ruleSetFiles = files("config/pmd/reliability.xml")
}

tasks.withType<Pmd>().configureEach {
    val jdk = javaToolchains.launcherFor(java.toolchain)
    classpath = files(classpath, jdk.map {
        it.metadata.installationPath.file("lib/jrt-fs.jar")
    })
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}

tasks.register("staticAnalysis") {
    group = "verification"
    description = "Generate advisory production-code SpotBugs and PMD reports."
    dependsOn("spotbugsMain", "pmdMain")
}
