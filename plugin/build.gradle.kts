plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.7.1"
}

group = "com.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://repo1.maven.org/maven2/") }
    intellijPlatform {
        defaultRepositories()
    }
}

// Configure IntelliJ Platform Gradle Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    intellijPlatform {
        create("IC", "2025.1.4.1")
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)

        // Add necessary plugin dependencies for compilation here, example:
        bundledPlugin("com.intellij.java")
        bundledPlugin("Git4Idea")
    }

    // LangChain4j dependencies
    implementation("dev.langchain4j:langchain4j:0.34.0")
    implementation("dev.langchain4j:langchain4j-open-ai:0.34.0")
    implementation("dev.langchain4j:langchain4j-embeddings-all-minilm-l6-v2:0.34.0")
    implementation("dev.langchain4j:langchain4j-easy-rag:0.34.0")

    // Zhipu AI SDK (GLM-4.5-flash)
    implementation("ai.z.openapi:zai-sdk:0.0.6")

    // Apache Tika for document parsing (disabled due to XPathFactory issues in IntelliJ plugin environment)
    // implementation("org.apache.tika:tika-core:2.9.1")
    // implementation("org.apache.tika:tika-parsers-standard-package:2.9.1")
    // implementation("xalan:xalan:2.7.3")
    // implementation("xerces:xercesImpl:2.12.2")

    // Use Apache PDFBox directly for PDF parsing (more compatible with IntelliJ plugin environment)
    implementation("org.apache.pdfbox:pdfbox:2.0.31")
    implementation("org.apache.poi:poi:5.2.5")
    implementation("org.apache.poi:poi-ooxml:5.2.5")

    // Vector store (in-memory)
    implementation("dev.langchain4j:langchain4j-embeddings:0.34.0")

    // JSON processing
    implementation("com.google.code.gson:gson:2.10.1")

    // HTTP client
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Markdown rendering
    implementation("com.vladsch.flexmark:flexmark-all:0.64.8")
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "251"
        }

        changeNotes = """
            Initial version
        """.trimIndent()
    }
}

tasks {
    // Set the JVM compatibility versions
    withType<JavaCompile> {
        sourceCompatibility = "21"
        targetCompatibility = "21"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}
