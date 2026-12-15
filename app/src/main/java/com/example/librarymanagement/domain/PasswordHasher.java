package com.example.librarymanagement.domain;

import com.example.librarymanagement.data.local.model.User;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {
    public static final int DEFAULT_ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final SecureRandom secureRandom;

    public PasswordHasher() {
        this(new SecureRandom());
    }

    PasswordHasher(SecureRandom secureRandom) {
        this.secureRandom = secureRandom;
    }

    public PasswordData hash(char[] password) throws GeneralSecurityException {
    // Khởi tạo mảng byte để lưu salt
    byte[] salt = new byte[SALT_BYTES];

    // Sinh salt ngẫu nhiên bằng SecureRandom
    secureRandom.nextBytes(salt);

    // Băm mật khẩu kết hợp với salt và số vòng lặp mặc định
    byte[] hash = derive(password, salt, DEFAULT_ITERATIONS);

    // Đóng gói thông tin mật khẩu để lưu vào cơ sở dữ liệu
    return new PasswordData(
            Base64.getEncoder().encodeToString(hash), // Giá trị băm
            Base64.getEncoder().encodeToString(salt), // Salt
            DEFAULT_ITERATIONS);                     // Số vòng lặp
    }

    public boolean verify(char[] password, User user) throws GeneralSecurityException {
        try {
            byte[] expected = Base64.getDecoder().decode(user.passwordHash);
            byte[] salt = Base64.getDecoder().decode(user.passwordSalt);
            byte[] actual = derive(password, salt, user.passwordIterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException invalidStoredValue) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations)
            throws GeneralSecurityException {
        PBEKeySpec specification = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(specification).getEncoded();
        } finally {
            specification.clearPassword();
        }
    }

    public static final class PasswordData {
        public final String hash;
        public final String salt;
        public final int iterations;

        PasswordData(String hash, String salt, int iterations) {
            this.hash = hash;
            this.salt = salt;
            this.iterations = iterations;
        }
    }
}
