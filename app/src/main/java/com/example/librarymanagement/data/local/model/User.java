package com.example.librarymanagement.data.local.model;

public final class User {
    public final long id;
    public final String email;
    public final String fullName;
    public final String passwordHash;
    public final String passwordSalt;
    public final int passwordIterations;
    public final String role;
    public final boolean mustChangePassword;
    public final String avatarUri;
    public final long createdAt;

    public User(long id, String email, String fullName, String passwordHash,
                String passwordSalt, int passwordIterations, String role,
                boolean mustChangePassword, long createdAt) {
        this(id, email, fullName, passwordHash, passwordSalt, passwordIterations,
                role, mustChangePassword, null, createdAt);
    }

    public User(long id, String email, String fullName, String passwordHash,
                String passwordSalt, int passwordIterations, String role,
                boolean mustChangePassword, String avatarUri, long createdAt) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.passwordIterations = passwordIterations;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
        this.avatarUri = avatarUri;
        this.createdAt = createdAt;
    }
}
