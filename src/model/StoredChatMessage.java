package model;

import java.io.Serializable;

public class StoredChatMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    private String id;
    private final String sender;
    private final String receiver;
    private final String msgType; // "TEXT" hoặc "VOICE"
    private final String content;
    private final byte[] audioData;
    private final int audioDuration;
    private final String createdAt;
    private boolean deletedBySender;
    private boolean deletedByReceiver;

    public StoredChatMessage(String sender, String receiver, String msgType, String content,
                             byte[] audioData, int audioDuration, String createdAt) {
        this.sender = sender;
        this.receiver = receiver;
        this.msgType = msgType;
        this.content = content;
        this.audioData = audioData;
        this.audioDuration = audioDuration;
        this.createdAt = createdAt;
    }
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isDeletedBySender() { return deletedBySender; }
    public void setDeletedBySender(boolean deletedBySender) { this.deletedBySender = deletedBySender; }

    public boolean isDeletedByReceiver() { return deletedByReceiver; }
    public void setDeletedByReceiver(boolean deletedByReceiver) { this.deletedByReceiver = deletedByReceiver; }
    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public String getMsgType() { return msgType; }
    public String getContent() { return content; }
    public byte[] getAudioData() { return audioData; }
    public int getAudioDuration() { return audioDuration; }
    public String getCreatedAt() { return createdAt; }
}