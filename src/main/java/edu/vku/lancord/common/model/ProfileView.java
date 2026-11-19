package edu.vku.lancord.common.model;

public class ProfileView extends User {
    private String email;
    private boolean emailVerified;

    public ProfileView() {}

    public ProfileView(int id, String username, String displayName, String avatarPath, String email, boolean emailVerified) {
        super(id, username, displayName, avatarPath);
        this.email = email;
        this.emailVerified = emailVerified;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
}
