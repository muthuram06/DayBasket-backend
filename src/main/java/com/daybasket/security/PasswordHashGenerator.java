package com.daybasket.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {

    public static void main(String[] args) {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String password = "DayBasketDemo2026";

        String hash = encoder.encode(password);

        System.out.println("Generated BCrypt Hash:");
        System.out.println(hash);

        System.out.println("Password matches: "
                + encoder.matches(password, hash));
    }
}