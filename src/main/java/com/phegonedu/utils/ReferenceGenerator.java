package com.phegonedu.utils;

import java.security.SecureRandom;

public class ReferenceGenerator {
    // Removed easily confused chars: 0/O, 1/I/L
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom secureRandom = new SecureRandom();
    
    public static String generatePaymentReference() {
        StringBuilder sb = new StringBuilder("PHEDU"); // Your prefix
        
        // Add 20 random chars from ALPHABET
        for (int i = 0; i < 20; i++) {
            sb.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        
        return sb.toString(); // e.g. "PHEDU4F8J2K5M9P3Q6R7S1T4"
    }
}