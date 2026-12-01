package com.hyeon.lim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MallinkConsumerApplication {

    public static void main(String[] args) {
        SpringApplication.run(MallinkConsumerApplication.class, args);
    }

}
