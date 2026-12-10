package com.sideproject.trip;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan // @ConfigurationProperties가 붙은 설정 클래스를 찾아서 등록해요.
public class TripApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TripApiApplication.class, args);
    }
}
