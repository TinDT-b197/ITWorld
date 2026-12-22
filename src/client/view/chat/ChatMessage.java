package client.view.chat;

public class ChatMessage {
    private String id;
    private final String sender;
    private final String content;
    private final String time;
    private final boolean isMe;
    private final boolean isSystem;
    private final boolean isFile;
    private final String fileName;
    private final String filePath;
    private boolean recalled = false;

    private byte[] audioData;
    private int audioDurationSec;

    public ChatMessage(String sender, String content, String time, boolean isMe,
                       boolean isSystem, boolean isFile, String fileName, String filePath) {
        this.sender = sender;
        this.content = content;
        this.time = time;
        this.isMe = isMe;
        this.isSystem = isSystem;
        this.isFile = isFile;
        this.fileName = fileName;
        this.filePath = filePath;
    }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String sender() { return sender; }
    public String content() { return content; }
    public String text() { return content; }
    public String time() { return time; }
    public boolean isMe() { return isMe; }
    public boolean isSystem() { return isSystem; }
    public boolean isFile() { return isFile; }
    public String fileName() { return fileName; }
    public String filePath() { return filePath; }

    public String getSender() { return sender; }
    public String getContent() { return content; }
    public String getText() { return content; }
    public String getTime() { return time; }
    public boolean isFileMessage() { return isFile; }
    public String getFileName() { return fileName; }
    public String getFilePath() { return filePath; }

    public boolean isVoiceMessage() {
        return audioData != null && audioData.length > 0;
    }

    public byte[] getAudioData() { return audioData; }
    public void setAudioData(byte[] audioData) { this.audioData = audioData; }

    public int getAudioDurationSec() { return audioDurationSec; }
    public void setAudioDurationSec(int audioDurationSec) { this.audioDurationSec = audioDurationSec; }
    public boolean isRecalled() { return recalled; }
    public void setRecalled(boolean recalled) { this.recalled = recalled; }
}