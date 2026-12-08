package models;

/**
 * Super Admin / Operations domain model extending User with 2FA TOTP credentials.
 */
public class Admin extends User {
    private String adminTitle;
    private String totpCode;
    private String department;

    public Admin(String userId, String fullName, String email, String passwordHash,
                 String accountStatus, String phone, String adminTitle, String totpCode, String department) {
        super(userId, "ADMIN", fullName, email, passwordHash, accountStatus, phone);
        this.adminTitle = adminTitle;
        this.totpCode = totpCode;
        this.department = department;
    }

    @Override
    public String getDashboardRoute() {
        return "/member3-admin-ngo/admin-dashboard.html";
    }

    @Override
    public String getDisplayBadge() {
        return adminTitle != null && !adminTitle.isEmpty() ? adminTitle : "Super Admin";
    }

    @Override
    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(userId),
                "ADMIN",
                JsonHelper.sanitizePipe(fullName),
                JsonHelper.sanitizePipe(email),
                JsonHelper.sanitizePipe(passwordHash),
                JsonHelper.sanitizePipe(accountStatus),
                JsonHelper.sanitizePipe(phone),
                "950214-14-0011",
                "1995-02-14",
                "Staff",
                "M",
                JsonHelper.sanitizePipe(department),
                "Kuala Lumpur",
                "50",
                "Mon-Fri",
                "None",
                "None",
                "Admin Account",
                "100",
                "0",
                "0",
                "true",
                "",
                JsonHelper.sanitizePipe(adminTitle),
                JsonHelper.sanitizePipe(totpCode),
                "",
                "",
                "",
                ""
        );
    }

    @Override
    public String toJson() {
        return "{"
                + "\"userId\":" + JsonHelper.jsonStr(userId) + ","
                + "\"role\":" + JsonHelper.jsonStr(role) + ","
                + "\"fullName\":" + JsonHelper.jsonStr(fullName) + ","
                + "\"email\":" + JsonHelper.jsonStr(email) + ","
                + "\"accountStatus\":" + JsonHelper.jsonStr(accountStatus) + ","
                + "\"phone\":" + JsonHelper.jsonStr(phone) + ","
                + "\"adminTitle\":" + JsonHelper.jsonStr(getDisplayBadge()) + ","
                + "\"department\":" + JsonHelper.jsonStr(department) + ","
                + "\"dashboardRoute\":" + JsonHelper.jsonStr(getDashboardRoute())
                + "}";
    }

    public String getAdminTitle() { return adminTitle; }
    public String getTotpCode() { return totpCode; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
}
