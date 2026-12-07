package com.moajob;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MoajobApplication {

    public static void main(String[] args) {
        SpringApplication.run(MoajobApplication.class, args);
    }
}
