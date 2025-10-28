import org.jetbrains.gradle.ext.Gradle
import org.jetbrains.gradle.ext.RunConfigurationContainer

plugins {
  id("java-library")
  id("maven-publish")
  id("org.jetbrains.gradle.plugin.idea-ext") version "1.1.8"
  id("eclipse")
  id("com.gtnewhorizons.retrofuturagradle") version "1.4.0"
}

group = "com.mikkerlo.gtnhNeiAdditionalSupport"
version = "1.0.0"

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(8))
    vendor.set(org.gradle.jvm.toolchain.JvmVendorSpec.AZUL)
  }
  withSourcesJar()
  withJavadocJar()
}

minecraft {
  mcVersion.set("1.7.10")
  username.set("mikkerlo")
  injectedTags.put("VERSION", project.version)
  extraRunJvmArguments.add("-ea:${project.group}")
  groupsToExcludeFromAutoReobfMapping.addAll("com.diffplug", "com.diffplug.durian", "net.industrial-craft")
}

tasks.injectTags.configure {
  outputClassName.set("${project.group}.Tags")
}

tasks.processResources.configure {
  val projVersion = project.version.toString()
  inputs.property("version", projVersion)

  filesMatching("mcmod.info") {
    expand(mapOf("modVersion" to projVersion))
  }
}

val runtimeOnlyNonPublishable: Configuration by configurations.creating {
  description = "Runtime only dependencies that are not published alongside the jar"
  isCanBeConsumed = false
  isCanBeResolved = false
}
listOf(configurations.runtimeClasspath, configurations.testRuntimeClasspath).forEach {
  it.configure {
    extendsFrom(runtimeOnlyNonPublishable)
  }
}

repositories {
  maven {
    name = "OvermindDL1 Maven"
    url = uri("https://gregtech.overminddl1.com/")
  }
  maven {
    name = "GTNH Maven"
    url = uri("https://nexus.gtnewhorizons.com/repository/public/")
  }
  mavenCentral()
}

dependencies {
  compileOnly("com.github.GTNewHorizons:NotEnoughItems:2.8.19-GTNH:dev")
  runtimeOnlyNonPublishable("com.github.GTNewHorizons:NotEnoughItems:2.8.19-GTNH:dev")
}

publishing {
  publications {
    create<MavenPublication>("maven") {
      from(components["java"])
    }
  }
  repositories {
    maven {
      url = uri("https://nexus.gtnewhorizons.com/repository/releases/")
      credentials {
        username = System.getenv("MAVEN_USER") ?: "NONE"
        password = System.getenv("MAVEN_PASSWORD") ?: "NONE"
      }
    }
  }
}

eclipse {
  classpath {
    isDownloadSources = true
    isDownloadJavadoc = true
  }
}

idea {
  module {
    isDownloadJavadoc = true
    isDownloadSources = true
    inheritOutputDirs = true
  }
  project {
    this.withGroovyBuilder {
      "settings" {
        "runConfigurations" {
          val self = this.delegate as RunConfigurationContainer
          self.add(Gradle("1. Run Client").apply { setProperty("taskNames", listOf("runClient")) })
          self.add(Gradle("2. Run Server").apply { setProperty("taskNames", listOf("runServer")) })
          self.add(Gradle("3. Run Obfuscated Client").apply { setProperty("taskNames", listOf("runObfClient")) })
          self.add(Gradle("4. Run Obfuscated Server").apply { setProperty("taskNames", listOf("runObfServer")) })
        }
        "compiler" {
          val self = this.delegate as org.jetbrains.gradle.ext.IdeaCompilerConfiguration
          afterEvaluate {
            self.javac.moduleJavacAdditionalOptions = mapOf(
              (project.name + ".main") to
                tasks.compileJava.get().options.compilerArgs.map { '"' + it + '"' }.joinToString(" ")
            )
          }
        }
      }
    }
  }
}

tasks.processIdeaSettings.configure {
  dependsOn(tasks.injectTags)
}
