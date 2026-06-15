package com.github.yildizmy.util;

import lombok.experimental.UtilityClass;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@UtilityClass
public class HashUtil {

    private static final String SHA_256 = "SHA-256";

    public static String calculateHash(String... inputs) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            StringBuilder combined = new StringBuilder();
            for (String input : inputs) {
                combined.append(input != null ? input : "");
            }
            byte[] hashBytes = digest.digest(combined.toString().getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder(2 * bytes.length);
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
