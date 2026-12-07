package models;

/**
 * Audit trail entry for Admin Command Suite & AI governance tracking.
 */
public class AuditLog {
    private String logId;
    private String actor;
    private String action;
    private String target;
    private String details;
    private String timestamp;

    public AuditLog(String logId, String actor, String action, String target,
                    String details, String timestamp) {
        this.logId = logId;
        this.actor = actor;
        this.action = action;
        this.target = target;
        this.details = details;
        this.timestamp = timestamp;
    }

    public String getLogId() { return logId; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getTarget() { return target; }
    public String getDetails() { return details; }
    public String getTimestamp() { return timestamp; }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(logId),
                JsonHelper.sanitizePipe(actor),
                JsonHelper.sanitizePipe(action),
                JsonHelper.sanitizePipe(target),
                JsonHelper.sanitizePipe(details),
                JsonHelper.sanitizePipe(timestamp)
        );
    }

    public String toJson() {
        return "{"
                + "\"logId\":" + JsonHelper.jsonStr(logId) + ","
                + "\"actor\":" + JsonHelper.jsonStr(actor) + ","
                + "\"action\":" + JsonHelper.jsonStr(action) + ","
                + "\"target\":" + JsonHelper.jsonStr(target) + ","
                + "\"details\":" + JsonHelper.jsonStr(details) + ","
                + "\"timestamp\":" + JsonHelper.jsonStr(timestamp)
                + "}";
    }

    public String getLogId() { return logId; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getTarget() { return target; }
    public String getDetails() { return details; }
    public String getTimestamp() { return timestamp; }
}
