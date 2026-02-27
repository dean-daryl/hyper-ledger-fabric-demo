package com.demo.fabric;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Spring Boot application.
 *
 * Once started, this app exposes a REST API that talks to the
 * Hyperledger Fabric blockchain network via gRPC.
 *
 * API base URL: http://localhost:8080/api
 */
@SpringBootApplication
public class FabricDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(FabricDemoApplication.class, args);
    }
}
