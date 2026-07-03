package com.example.experivent.model;

public class User {
    private String uid;
    private String nama;
    private String email;
    private String noTelp;
    private String role; // "penyelenggara" atau "peserta"
    private String fotoUrl;
    private long createdAt;

    public User() {}

    public User(String uid, String nama, String email, String noTelp, String role) {
        this.uid = uid;
        this.nama = nama;
        this.email = email;
        this.noTelp = noTelp;
        this.role = role;
        this.fotoUrl = "";
        this.createdAt = System.currentTimeMillis();
    }

    // Getters & Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNoTelp() { return noTelp; }
    public void setNoTelp(String noTelp) { this.noTelp = noTelp; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}