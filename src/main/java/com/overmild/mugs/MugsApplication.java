package com.overmild.mugs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MugsApplication {

    public static void main(String[] args) {
        SpringApplication.run(MugsApplication.class, args);
    }

}
