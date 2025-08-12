plugins {
    id("java")
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    id("org.sonarqube") version "4.3.1.3277"
}

group = "com.medhir"
version = "0.0.1"


sonarqube {
    properties {
        property("sonar.projectKey", "api")
        property("sonar.host.url", "http://localhost:9000")
        property("sonar.login", "cb0e646e6a066ba9840b74bf6ba4f923df159504")
        property("sonar.sourceEncoding", "UTF-8")
        property("sonar.sources", "src/main/java")
        property("sonar.tests", "src/test/java")
        property("sonar.java.binaries", "build/classes/java/main")
        property("sonar.gradle.skipCompile", "true")
    }
}

//java {
//    toolchain {
//        languageVersion = JavaLanguageVersion.of(23)
//    }
//}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

repositories {
    maven {
        name = "reposiliteRepositoryReleases"
        url = uri("https://repo.home.medhir.in/releases")
    }
    maven {
        name = "reposiliteRepositoryReleases"
        url = uri("http://10.0.3.90:9021/releases")
        isAllowInsecureProtocol = true
    }
    mavenCentral()
}

dependencies {
    // Spring Boot Dependencies
    implementation(libs.springboot.starter.web){
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-tomcat")
    }
    implementation(libs.springboot.starter.undertow)
    implementation(libs.springboot.starter.mongodb)
    implementation(libs.springboot.starter.validation)
    implementation(libs.springboot.starter.security)
    implementation(libs.springboot.starter.webflux)
    implementation(libs.springboot.starter.outh.server)
    implementation(libs.springboot.starter.outh.client)

    testAnnotationProcessor(libs.lombok) // for tests using Lombok

    // JWT Dependencies
    implementation(libs.jwt.api)
    implementation(libs.jwt.impl)
    implementation(libs.jwt.jackson)

    // Lombok
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    //mapstruct for mapping
    implementation("org.mapstruct:mapstruct:1.5.5.Final")
    annotationProcessor("org.mapstruct:mapstruct-processor:1.5.5.Final")

    // Development Tools
    developmentOnly("org.springframework.boot:spring-boot-devtools")

    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    implementation("org.springframework.boot:spring-boot-starter-actuator")

}

tasks.named<Test>("test") {
    useJUnitPlatform()
}