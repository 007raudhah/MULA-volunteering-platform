package models;

/**
 * Post-event 2-hour safety and vibe check-in feedback from volunteers.
 */
public class Feedback {
    private String feedbackId;
    private String userId;
    private String userName;
    private String programmeId;
    private String ngoId;
    private int rating;
    private String vibeTag;
    private String comment;
    private String submittedAt;

    public Feedback(String feedbackId, String userId, String userName, String programmeId,
                    String ngoId, int rating, String vibeTag, String comment, String submittedAt) {
        this.feedbackId = feedbackId;
        this.userId = userId;
        this.userName = userName;
        this.programmeId = programmeId;
        this.ngoId = ngoId;
        this.rating = rating;
        this.vibeTag = vibeTag;
        this.comment = comment;
        this.submittedAt = submittedAt;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(feedbackId),
                JsonHelper.sanitizePipe(userId),
                JsonHelper.sanitizePipe(userName),
                JsonHelper.sanitizePipe(programmeId),
                JsonHelper.sanitizePipe(ngoId),
                String.valueOf(rating),
                JsonHelper.sanitizePipe(vibeTag),
                JsonHelper.sanitizePipe(comment),
                JsonHelper.sanitizePipe(submittedAt)
        );
    }

    public String toJson() {
        return "{"
                + "\"feedbackId\":" + JsonHelper.jsonStr(feedbackId) + ","
                + "\"userId\":" + JsonHelper.jsonStr(userId) + ","
                + "\"userName\":" + JsonHelper.jsonStr(userName) + ","
                + "\"programmeId\":" + JsonHelper.jsonStr(programmeId) + ","
                + "\"ngoId\":" + JsonHelper.jsonStr(ngoId) + ","
                + "\"rating\":" + rating + ","
                + "\"vibeTag\":" + JsonHelper.jsonStr(vibeTag) + ","
                + "\"comment\":" + JsonHelper.jsonStr(comment) + ","
                + "\"submittedAt\":" + JsonHelper.jsonStr(submittedAt)
                + "}";
    }

    public String getFeedbackId() { return feedbackId; }
    public String getUserId() { return userId; }
    public String getProgrammeId() { return programmeId; }
    public String getNgoId() { return ngoId; }
    public int getRating() { return rating; }
}
