package client.presenter;

import client.network.ClientNetworkService;
import client.network.PeerService;
import client.view.chat.ChatAreaPanel;
import client.view.chat.ChatMessage;
import client.view.main.SidebarPanel;
import model.StoredChatMessage;
import model.User;

import javax.swing.*;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Tầng Presenter điều phối logic Phân hệ Tin nhắn thời gian thực & Truyền tệp P2P
 */
public class ChatPresenter {
    private final String myUsername;
    private final int myPeerPort;
    private final ObjectOutputStream out;

    private SidebarPanel sidebar;
    private ChatAreaPanel chatArea;
    private final Map<String, List<ChatMessage>> histories = new HashMap<>();
    private Set<String> onlineUsers = new HashSet<>();
    private String pendingFilePath = "";

    public ChatPresenter(String myUsername, int myPeerPort, ObjectOutputStream out) {
        this.myUsername = myUsername;
        this.myPeerPort = myPeerPort;
        this.out = out;
    }

    public void setViews(SidebarPanel sidebar, ChatAreaPanel chatArea) {
        this.sidebar = sidebar;
        this.chatArea = chatArea;
        if (this.chatArea != null) {
            this.chatArea.setOnSendVoice(this::sendVoiceMessage);
        }
    }

    public void selectUser(String user) {
        if (chatArea != null) {
            chatArea.selectChat(user);
            if (user != null) {
                chatArea.setTargetOnlineStatus(onlineUsers.contains(user));
                chatArea.displayHistory(histories.get(user));
                try {
                    ClientNetworkService.requestChatHistory(out, myUsername, user);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void sendTextMessage(String text) {
        String receiver = (sidebar != null) ? sidebar.getSelectedUser() : null;
        if (receiver == null) return;
        try {
            ClientNetworkService.sendText(out, myUsername, receiver, text);
            addTextMessage(receiver, myUsername, text, true);
        } catch (IOException e) {
            addTextMessage(receiver, "System", "[!] Lỗi kết nối máy chủ", true);
        }
    }

    public void sendVoiceMessage(byte[] wavData, int durationSec) {
        String receiver = (sidebar != null) ? sidebar.getSelectedUser() : null;
        if (receiver == null || wavData == null || wavData.length == 0) return;
        try {
            ClientNetworkService.sendVoiceMessage(out, myUsername, receiver, wavData, durationSec);
            addVoiceMessage(receiver, myUsername, wavData, durationSec, true);
        } catch (IOException e) {
            addTextMessage(receiver, "System", "[!] Lỗi gửi tin nhắn thoại", true);
        }
    }

    public void onVoiceMessageReceived(String sender, byte[] wavData, int durationSec) {
        SwingUtilities.invokeLater(() -> addVoiceMessage(sender, sender, wavData, durationSec, false));
    }

    public void onChatHistoryReceived(String targetUser, List<StoredChatMessage> storedList) {
        List<ChatMessage> converted = new ArrayList<>();
        if (storedList != null) {
            for (StoredChatMessage s : storedList) {
                boolean isMe = s.getSender().equalsIgnoreCase(myUsername);
                ChatMessage cm = new ChatMessage(
                        s.getSender(), s.getContent(), s.getCreatedAt(),
                        isMe, false, false, null, null
                );
                if ("VOICE".equalsIgnoreCase(s.getMsgType()) && s.getAudioData() != null) {
                    cm.setAudioData(s.getAudioData());
                    cm.setAudioDurationSec(s.getAudioDuration());
                }
                converted.add(cm);
            }
        }
        histories.put(targetUser, converted);

        SwingUtilities.invokeLater(() -> {
            if (!converted.isEmpty() && sidebar != null) {
                ChatMessage last = converted.get(converted.size() - 1);
                String snippet = last.isVoiceMessage()
                        ? String.format("[Thoại] 00:%02d", last.getAudioDurationSec())
                        : last.getContent();
                sidebar.updateSnippet(targetUser, snippet, last.getTime());
            }
            if (sidebar != null && targetUser.equals(sidebar.getSelectedUser()) && chatArea != null) {
                chatArea.displayHistory(converted);
            }
        });
    }

    public void attachFile(String filePath) {
        String receiver = (sidebar != null) ? sidebar.getSelectedUser() : null;
        if (receiver == null || filePath == null || filePath.trim().isEmpty()) return;
        this.pendingFilePath = filePath;
        try {
            ClientNetworkService.requestIp(out, myUsername, receiver);
        } catch (IOException e) {
            addTextMessage(receiver, "System", "[!] Không thể gửi yêu cầu truyền file", true);
        }
    }

    public void clearChat() {
        String receiver = (sidebar != null) ? sidebar.getSelectedUser() : null;
        if (receiver == null) return;
        histories.remove(receiver);
        if (sidebar != null) sidebar.clearUserHistory(receiver);
        if (chatArea != null) chatArea.displayHistory(null);
        try {
            ClientNetworkService.clearChatHistory(out, myUsername, receiver);
        } catch (IOException ignored) {}
    }

    public void onTextMessageReceived(String sender, String content) {
        SwingUtilities.invokeLater(() -> addTextMessage(sender, sender, content, false));
    }

    public void onUserListUpdated(List<User> users) {
        List<String> names = new ArrayList<>();
        Set<String> newOnlineSet = new HashSet<>();

        if (users != null) {
            for (User u : users) {
                if (!u.getUsername().equals(myUsername)) {
                    names.add(u.getUsername());
                    if (u.getPeerPort() > 0) {
                        newOnlineSet.add(u.getUsername());
                    }
                    if (!histories.containsKey(u.getUsername())) {
                        try {
                            ClientNetworkService.requestChatHistory(out, myUsername, u.getUsername());
                        } catch (IOException ignored) {}
                    }
                }
            }
        }
        this.onlineUsers = newOnlineSet;

        SwingUtilities.invokeLater(() -> {
            if (sidebar != null) {
                String currentSelected = sidebar.getSelectedUser();
                sidebar.setOnlineUsers(newOnlineSet);
                sidebar.setUsers(names);

                if (currentSelected != null && !names.contains(currentSelected)) {
                    sidebar.selectUser(null);
                    selectUser(null);
                } else if (currentSelected != null && chatArea != null) {
                    chatArea.setTargetOnlineStatus(newOnlineSet.contains(currentSelected));
                }
            }
        });
    }

    public void onGetIpResponse(User target) {
        SwingUtilities.invokeLater(() -> addTextMessage(target.getUsername(), "System", "<i>Đang gửi file...</i>", true));

        PeerService.sendFile(target.getIpAddress(), target.getPeerPort(), myUsername, pendingFilePath, target.getUsername(), new PeerService.FileCallback() {
            public void onFileSent(String receiver, String fname, String path) {
                onFileSentSuccess(receiver, fname, path);
            }
            public void onFileReceived(String sender, String fname, String path) {}
            public void onError(String targetUser, String err) {
                onPeerError(targetUser, err);
            }
        });
    }

    public void onFileSentSuccess(String receiver, String fname, String path) {
        SwingUtilities.invokeLater(() -> addFileMessage(receiver, myUsername, fname, path, true));
    }

    public void onFileReceived(String sender, String fname, String path) {
        SwingUtilities.invokeLater(() -> addFileMessage(sender, sender, fname, path, false));
    }

    public void onPeerError(String target, String err) {
        SwingUtilities.invokeLater(() -> addTextMessage(target, "System", "[!] " + err, true));
    }

    public void addTextMessage(String targetUser, String sender, String message, boolean isMe) {
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        boolean isSystem = sender.equalsIgnoreCase("System");
        ChatMessage item = new ChatMessage(sender, message, time, isMe, isSystem, false, null, null);

        histories.computeIfAbsent(targetUser, k -> new ArrayList<>()).add(item);
        if (sidebar != null) {
            sidebar.updateSnippet(targetUser, isSystem ? message.replaceAll("<[^>]*>", "") : message, time);
        }

        if (sidebar != null && targetUser.equals(sidebar.getSelectedUser()) && chatArea != null) {
            chatArea.appendBubble(item);
        }
    }

    public void addVoiceMessage(String targetUser, String sender, byte[] wavData, int durationSec, boolean isMe) {
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        ChatMessage item = new ChatMessage(sender, "[Tin nhắn thoại]", time, isMe, false, false, null, null);
        item.setAudioData(wavData);
        item.setAudioDurationSec(durationSec);

        histories.computeIfAbsent(targetUser, k -> new ArrayList<>()).add(item);
        if (sidebar != null) {
            sidebar.updateSnippet(targetUser, String.format("[Thoại] 00:%02d", durationSec), time);
        }

        if (sidebar != null && targetUser.equals(sidebar.getSelectedUser()) && chatArea != null) {
            chatArea.appendBubble(item);
        }
    }

    public void addFileMessage(String targetUser, String sender, String fileName, String filePath, boolean isMe) {
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        ChatMessage item = new ChatMessage(sender, fileName, time, isMe, false, true, fileName, filePath);

        histories.computeIfAbsent(targetUser, k -> new ArrayList<>()).add(item);
        if (sidebar != null) {
            sidebar.updateSnippet(targetUser, "[Tệp] " + fileName, time);
        }

        if (sidebar != null && targetUser.equals(sidebar.getSelectedUser()) && chatArea != null) {
            chatArea.appendBubble(item);
        }
    }
}