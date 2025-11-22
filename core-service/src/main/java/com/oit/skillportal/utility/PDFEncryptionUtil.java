package com.oit.skillportal.utility;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.KeyGenerator;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.io.ByteArrayOutputStream;

public class PDFEncryptionUtil {

    private static final String AES_ALGORITHM = "AES";
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12; // 96 bits
    private static final int GCM_TAG_LENGTH = 128; // 128 bits authentication tag

    /**
     * Encrypts the input byte array (PDF content) using AES-256 GCM
     *
     * @param input     PDF file as byte array
     * @param secretKey AES-256 key
     * @return Encrypted byte array with IV prepended
     */
    public static byte[] encrypt(byte[] input, SecretKey secretKey) throws Exception {
        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        byte[] iv = new byte[GCM_IV_LENGTH];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(iv); // generate random IV

        GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

        byte[] encryptedBytes = cipher.doFinal(input);

        // prepend IV to encrypted data
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(iv);
        outputStream.write(encryptedBytes);
        return outputStream.toByteArray();
    }

    /**
     * Decrypts the encrypted byte array (with IV prepended)
     *
     * @param encryptedData Encrypted byte array (IV + Ciphertext)
     * @param secretKey     AES-256 key
     * @return Decrypted byte array (original PDF content)
     */
    public static byte[] decrypt(byte[] encryptedData, SecretKey secretKey) throws Exception {
        byte[] iv = Arrays.copyOfRange(encryptedData, 0, GCM_IV_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(encryptedData, GCM_IV_LENGTH, encryptedData.length);

        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

        return cipher.doFinal(ciphertext);
    }

    /**
     * Decodes a Base64 encoded AES key string to SecretKey
     *
     * @param base64Key Base64 encoded AES key
     * @return SecretKey instance
     */
    public static SecretKey getAESKeyFromBase64(String base64Key) {
        byte[] decodedKey = Base64.getDecoder().decode(base64Key);
        return new SecretKeySpec(decodedKey, 0, decodedKey.length, AES_ALGORITHM);
    }

    /**
     * Generate a new random AES-256 key and return Base64 string (for setup or testing)
     */
    public static String generateNewAES256KeyBase64() {
        try {
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(256); // Ensure JCE Unlimited Strength is enabled (Java 8+)
            SecretKey secretKey = keyGen.generateKey();
            return Base64.getEncoder().encodeToString(secretKey.getEncoded());
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error generating AES-256 key", e);
        }
    }

    public static SecretKey generateSecureAES256Key() {
        try {
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(256);
            return keyGen.generateKey();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("AES-256 not supported", e);
        }
    }

}

