package models;

/**
 * Abstract base class for all MULA platform users (Volunteer and Admin).
 * Demonstrates inheritance and runtime polymorphism.
 */
public abstract class User {
    protected String userId;
    protected String role;
    protected String fullName;
    protected String email;
    protected String passwordHash;
    protected String accountStatus;
    protected String phone;

    public User(String userId, String role, String fullName, String email,
                String passwordHash, String accountStatus, String phone) {
        this.userId = userId;
        this.role = role;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.accountStatus = accountStatus;
        this.phone = phone;
    }

    public abstract String getDashboardRoute();

    public String getDisplayBadge() {
        return role + " (" + accountStatus + ")";
    }

    public abstract String toPipeString();

    public abstract String toJson();

    public String getUserId() { return userId; }
    public String getRole() { return role; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
