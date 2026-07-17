package com.smartapply.analyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the whole application.
 *
 * Running this class's main() method starts an embedded Tomcat server
 * (default port 8080) and wires up all our @RestController, @Service,
 * and @Repository classes automatically via Spring's component scanning.
 *
 * Run with:  mvn spring-boot:run
 * Or build a jar with: mvn clean package  ->  java -jar target/analyzer-1.0.0.jar
 */
@SpringBootApplication
public class SmartApplyApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartApplyApplication.class, args);
        System.out.println("=======================================================");
        System.out.println(" Smart Apply & Gap Analyzer is running!");
        System.out.println(" Try:  POST http://localhost:8080/api/resume/upload");
        System.out.println("=======================================================");
    }
}
