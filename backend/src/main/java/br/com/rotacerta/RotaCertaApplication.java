package br.com.rotacerta;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableCaching
public class RotaCertaApplication {

    public static void main(String[] args) {
        SpringApplication.run(RotaCertaApplication.class, args);
    }
}
