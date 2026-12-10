package model;

import java.io.Serializable;

public class Notification implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String recipient;
    private String actor;
    private String content;
    private String targetAction;
    private boolean isRead;
    private long createdAtMillis;

    public Notification(String id, String recipient, String actor, String content,
                        String targetAction, boolean isRead, long createdAtMillis) {
        this.id = id;
        this.recipient = recipient;
        this.actor = actor;
        this.content = content;
        this.targetAction = targetAction;
        this.isRead = isRead;
        this.createdAtMillis = createdAtMillis;
    }

    public String getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getActor() { return actor; }
    public String getContent() { return content; }
    public String getTargetAction() { return targetAction; }
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
    public long getCreatedAtMillis() { return createdAtMillis; }
}