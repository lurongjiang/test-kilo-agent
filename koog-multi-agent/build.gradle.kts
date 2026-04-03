plugins {
    kotlin("jvm") version "2.0.0"
    application
}

group = "com.example"
version = "1.0.0"

application {
    mainClass.set("com.example.agent.MainKt")
}

repositories {
    mavenCentral()
    maven { url = uri("https://maven.pkg.jetbrains.space/public/p/koog/release") }
}

dependencies {
    implementation("ai.koog:koog-core:0.4.0")
    implementation("ai.koog:koog-langchain:0.4.0")
    implementation("ai.koog:koog-http-client:0.4.0")
    
    implementation("org.slf4j:slf4j-simple:2.0.0")
    
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}
