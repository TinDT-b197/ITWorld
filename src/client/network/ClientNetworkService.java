package client.network;

import model.*;

import javax.swing.*;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;

public class ClientNetworkService {
    public interface NetworkCallback {
        void onTextMessage(String sender, String content);
        default void onTextMessage(String sender, String content, String messageId) {
            onTextMessage(sender, content);
        }
        default void onVoiceMessage(String sender, byte[] wavData, int durationSec) {}
        default void onVoiceMessage(String sender, byte[] wavData, int durationSec, String messageId) {
            onVoiceMessage(sender, wavData, durationSec);
        }
        default void onChatHistoryReceived(String targetUser, List<StoredChatMessage> history) {}
        void onUserListUpdated(List<User> users);
        void onGetIpResponse(User targetUser);
        default void onChatError(String targetUser, String errorMsg) {}
        default void onCommentDeleted(String postId, String commentId) {}
        default void onMessageRecalled(String sender, String receiver, String messageId) {}
        default void onFeedReceived(List<Post> posts) {}
        default void onPostCreated(Post post) {}
        default void onLikeUpdated(String postId, boolean isLiked) {}
        default void onCommentAdded(Comment comment) {}
        default void onProfileReceived(UserProfile profile) {}
        default void onProfileUpdated(UserProfile profile) {}
        default void onFollowUpdated(String targetUser, boolean isFollowing) {}
        default void onDevListReceived(List<UserProfile> devs) {}
        default void onNotificationReceived(Notification notification) {}
        default void onNotificationsListReceived(List<Notification> notifications) {}
    }

    @SuppressWarnings("unchecked")
    public static void startListening(ObjectInputStream in, NetworkCallback callback) {
        Thread listenThread = new Thread(() -> {
            try {
                while (true) {
                    Message msg = (Message) in.readObject();
                    if (msg == null) break;

                    switch (msg.getType()) {
                        case TEXT_MESSAGE:
                            callback.onTextMessage(msg.getSender(), msg.getContent(), msg.getMessageId());
                            break;
                        case VOICE_MESSAGE:
                            int sec = 1;
                            try {
                                sec = Integer.parseInt(msg.getContent());
                            } catch (Exception ignored) {}
                            byte[] audioBytes = (msg.getPayload() instanceof byte[]) ? (byte[]) msg.getPayload() : null;
                            callback.onVoiceMessage(msg.getSender(), audioBytes, sec, msg.getMessageId());
                            break;
                        case GET_CHAT_HISTORY_RESPONSE:
                            callback.onChatHistoryReceived(msg.getContent(), (List<StoredChatMessage>) msg.getPayload());
                            break;
                        case CHAT_ERROR:
                            callback.onChatError(msg.getReceiver(), msg.getContent());
                            break;
                        case RECALL_MESSAGE_RESPONSE:
                            if (msg.isSuccess()) {
                                String msgId = msg.getContent();
                                if (msgId != null && !msgId.isEmpty()) {
                                    SwingUtilities.invokeLater(() -> callback.onMessageRecalled(msg.getSender(), msg.getReceiver(), msgId));
                                }
                            }
                            break;
                        case USER_LIST_RESPONSE:
                            callback.onUserListUpdated((List<User>) msg.getPayload());
                            break;
                        case GET_IP_RESPONSE:
                            callback.onGetIpResponse((User) msg.getPayload());
                            break;
                        case GET_FEED_RESPONSE:
                            callback.onFeedReceived((List<Post>) msg.getPayload());
                            break;
                        case CREATE_POST_RESPONSE:
                            callback.onPostCreated((Post) msg.getPayload());
                            break;
                        case LIKE_POST_RESPONSE:
                            callback.onLikeUpdated(msg.getContent(), (Boolean) msg.getPayload());
                            break;
                        case ADD_COMMENT_RESPONSE:
                            callback.onCommentAdded((Comment) msg.getPayload());
                            break;
                        case GET_PROFILE_RESPONSE:
                            callback.onProfileReceived((UserProfile) msg.getPayload());
                            break;
                        case UPDATE_PROFILE_RESPONSE:
                            callback.onProfileUpdated((UserProfile) msg.getPayload());
                            break;
                        case TOGGLE_FOLLOW_RESPONSE:
                            callback.onFollowUpdated(msg.getContent(), (Boolean) msg.getPayload());
                            break;
                        case GET_DEV_LIST_RESPONSE:
                            callback.onDevListReceived((List<UserProfile>) msg.getPayload());
                            break;
                        case NOTIFICATION:
                            if (msg.getPayload() instanceof Notification) {
                                Notification n = (Notification) msg.getPayload();
                                SwingUtilities.invokeLater(() -> callback.onNotificationReceived(n));
                            }
                            break;
                        case GET_NOTIFICATIONS_RESPONSE:
                            List<Notification> list = (List<Notification>) msg.getPayload();
                            SwingUtilities.invokeLater(() -> callback.onNotificationsListReceived(list));
                            break;
                        case DELETE_COMMENT_RESPONSE:
                            if (msg.isSuccess()) {
                                String postId = msg.getContent();
                                String cmtId = (String) msg.getPayload();
                                SwingUtilities.invokeLater(() -> callback.onCommentDeleted(postId, cmtId));
                            }
                            break;
                        default:
                            break;
                    }
                }
            } catch (Exception e) {
                System.out.println("Luồng nhận dữ liệu Client đã dừng: " + e.getMessage());
            }
        });
        listenThread.setDaemon(true);
        listenThread.start();
    }

    public static void sendText(ObjectOutputStream out, String sender, String receiver, String text) throws IOException {
        sendText(out, sender, receiver, text, null);
    }

    public static void sendText(ObjectOutputStream out, String sender, String receiver, String text, String messageId) throws IOException {
        Message msg = new Message(MessageType.TEXT_MESSAGE, sender, receiver);
        msg.setContent(text);
        msg.setMessageId(messageId);
        sendMessage(out, msg);
    }

    public static void sendVoiceMessage(ObjectOutputStream out, String sender, String receiver, byte[] wavData, int durationSec) throws IOException {
        sendVoiceMessage(out, sender, receiver, wavData, durationSec, null);
    }

    public static void sendVoiceMessage(ObjectOutputStream out, String sender, String receiver, byte[] wavData, int durationSec, String messageId) throws IOException {
        Message msg = new Message(MessageType.VOICE_MESSAGE, sender, receiver);
        msg.setContent(String.valueOf(durationSec));
        msg.setMessageId(messageId);
        msg.setPayload(wavData);
        sendMessage(out, msg);
    }

    public static void requestChatHistory(ObjectOutputStream out, String sender, String targetUser) throws IOException {
        Message msg = new Message(MessageType.GET_CHAT_HISTORY_REQUEST, sender, "server");
        msg.setContent(targetUser);
        sendMessage(out, msg);
    }

    public static void clearChatHistory(ObjectOutputStream out, String sender, String targetUser) throws IOException {
        Message msg = new Message(MessageType.CLEAR_CHAT_HISTORY_REQUEST, sender, "server");
        msg.setContent(targetUser);
        sendMessage(out, msg);
    }

    public static void recallMessage(ObjectOutputStream out, String sender, String receiver, String messageId) throws IOException {
        Message msg = new Message(MessageType.RECALL_MESSAGE_REQUEST, sender, receiver);
        msg.setPayload(messageId);
        sendMessage(out, msg);
    }

    public static void requestIp(ObjectOutputStream out, String sender, String receiver) throws IOException {
        sendMessage(out, new Message(MessageType.GET_IP_REQUEST, sender, receiver));
    }

    public static void requestFeed(ObjectOutputStream out, String sender, boolean followingOnly) throws IOException {
        Message msg = new Message(MessageType.GET_FEED_REQUEST, sender, "server");
        msg.setPayload(followingOnly);
        sendMessage(out, msg);
    }

    public static void createPost(ObjectOutputStream out, String sender, Post post) throws IOException {
        Message msg = new Message(MessageType.CREATE_POST_REQUEST, sender, "server");
        msg.setPayload(post);
        sendMessage(out, msg);
    }

    public static void toggleLike(ObjectOutputStream out, String sender, String postId) throws IOException {
        Message msg = new Message(MessageType.LIKE_POST_REQUEST, sender, "server");
        msg.setPayload(postId);
        sendMessage(out, msg);
    }

    public static void addComment(ObjectOutputStream out, String sender, Comment comment) throws IOException {
        Message msg = new Message(MessageType.ADD_COMMENT_REQUEST, sender, "server");
        msg.setPayload(comment);
        sendMessage(out, msg);
    }

    public static void requestProfile(ObjectOutputStream out, String sender, String targetUsername) throws IOException {
        Message msg = new Message(MessageType.GET_PROFILE_REQUEST, sender, "server");
        msg.setContent(targetUsername);
        sendMessage(out, msg);
    }

    public static void updateProfile(ObjectOutputStream out, String sender, UserProfile profile) throws IOException {
        Message msg = new Message(MessageType.UPDATE_PROFILE_REQUEST, sender, "server");
        msg.setPayload(profile);
        sendMessage(out, msg);
    }

    public static void toggleFollow(ObjectOutputStream out, String sender, String targetUsername) throws IOException {
        Message msg = new Message(MessageType.TOGGLE_FOLLOW_REQUEST, sender, "server");
        msg.setContent(targetUsername);
        sendMessage(out, msg);
    }

    public static void requestDevList(ObjectOutputStream out, String sender) throws IOException {
        sendMessage(out, new Message(MessageType.GET_DEV_LIST_REQUEST, sender, "server"));
    }

    public static void requestNotifications(ObjectOutputStream out, String sender) throws IOException {
        sendMessage(out, new Message(MessageType.GET_NOTIFICATIONS_REQUEST, sender, "server"));
    }

    public static void markNotificationsRead(ObjectOutputStream out, String sender) throws IOException {
        sendMessage(out, new Message(MessageType.MARK_NOTIFICATIONS_READ_REQUEST, sender, "server"));
    }

    public static void clearNotifications(ObjectOutputStream out, String sender) throws IOException {
        sendMessage(out, new Message(MessageType.CLEAR_NOTIFICATIONS_REQUEST, sender, "server"));
    }

    public static synchronized void sendMessage(ObjectOutputStream out, Message msg) throws IOException {
        if (out == null) return;
        synchronized (out) {
            out.reset();
            out.writeObject(msg);
            out.flush();
        }
    }

    public static void deleteComment(ObjectOutputStream out, String sender, String postId, String commentId) throws IOException {
        Message msg = new Message(MessageType.DELETE_COMMENT_REQUEST, sender, "server");
        msg.setContent(postId);
        msg.setPayload(commentId);
        sendMessage(out, msg);
    }

    public static void disconnect(Socket socket, ObjectInputStream in, ObjectOutputStream out) {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }
}