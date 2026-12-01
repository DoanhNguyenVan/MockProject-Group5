package com.boxcinema;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class BoxCinemaApplication {

    static {
        System.setProperty("java.net.preferIPv4Stack", "true");
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        SpringApplication.run(BoxCinemaApplication.class, args);
    }
}
