package models;

/**
 * Event-day QR scan attendance log record.
 */
public class AttendanceRecord {
    private String attendanceId;
    private String regId;
    private String userId;
    private String programmeId;
    private String qrToken;
    private String scanState;
    private String scannedBy;
    private String scannedAt;

    public AttendanceRecord(String attendanceId, String regId, String userId, String programmeId,
                            String qrToken, String scanState, String scannedBy, String scannedAt) {
        this.attendanceId = attendanceId;
        this.regId = regId;
        this.userId = userId;
        this.programmeId = programmeId;
        this.qrToken = qrToken;
        this.scanState = scanState;
        this.scannedBy = scannedBy;
        this.scannedAt = scannedAt;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(attendanceId),
                JsonHelper.sanitizePipe(regId),
                JsonHelper.sanitizePipe(userId),
                JsonHelper.sanitizePipe(programmeId),
                JsonHelper.sanitizePipe(qrToken),
                JsonHelper.sanitizePipe(scanState),
                JsonHelper.sanitizePipe(scannedBy),
                JsonHelper.sanitizePipe(scannedAt)
        );
    }

    public String toJson() {
        return "{"
                + "\"attendanceId\":" + JsonHelper.jsonStr(attendanceId) + ","
                + "\"regId\":" + JsonHelper.jsonStr(regId) + ","
                + "\"userId\":" + JsonHelper.jsonStr(userId) + ","
                + "\"programmeId\":" + JsonHelper.jsonStr(programmeId) + ","
                + "\"qrToken\":" + JsonHelper.jsonStr(qrToken) + ","
                + "\"scanState\":" + JsonHelper.jsonStr(scanState) + ","
                + "\"scannedBy\":" + JsonHelper.jsonStr(scannedBy) + ","
                + "\"scannedAt\":" + JsonHelper.jsonStr(scannedAt)
                + "}";
    }

    public String getAttendanceId() { return attendanceId; }
    public String getRegId() { return regId; }
    public String getUserId() { return userId; }
    public String getProgrammeId() { return programmeId; }
    public String getQrToken() { return qrToken; }
    public String getScanState() { return scanState; }
}
