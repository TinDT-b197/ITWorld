package server;

import model.*;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class ClientHandler extends Thread {
    private final Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private User currentUser;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            while (true) {
                Message message = (Message) in.readObject();
                if (message == null) break;

                switch (message.getType()) {
                    case REGISTER_REQUEST:
                        handleRegister(message);
                        break;
                    case LOGIN:
                        handleLogin(message);
                        break;
                    case TEXT_MESSAGE:
                    case VOICE_MESSAGE:
                        handleTextMessage(message);
                        break;
                    case GET_CHAT_HISTORY_REQUEST:
                        handleGetChatHistory(message);
                        break;
                    case CLEAR_CHAT_HISTORY_REQUEST:
                        handleClearChatHistory(message);
                        break;
                    case RECALL_MESSAGE_REQUEST: {
                        if (currentUser == null) break;
                        String receiver = message.getReceiver();
                        String msgId = (message.getPayload() != null)
                                ? message.getPayload().toString()
                                : message.getContent();
                        boolean ok = DatabaseManager.recallChatMessage(msgId, currentUser.getUsername());
                        if (ok) {
                            Message resp = new Message(MessageType.RECALL_MESSAGE_RESPONSE, currentUser.getUsername(), receiver);
                            resp.setContent(msgId);
                            resp.setSuccess(true);
                            sendMessage(resp);

                            ClientHandler target = Server.onlineClients.get(receiver);
                            if (target != null) {
                                target.sendMessage(resp);
                            }
                        }
                        break;
                    }
                    case GET_IP_REQUEST:
                        handleGetIpRequest(message);
                        break;
                    case GET_USER_LIST:
                        Server.broadcastUserList();
                        break;
                    case GET_FEED_REQUEST:
                        handleGetFeed(message);
                        break;
                    case CREATE_POST_REQUEST:
                        handleCreatePost(message);
                        break;
                    case LIKE_POST_REQUEST:
                        handleLikePost(message);
                        break;
                    case ADD_COMMENT_REQUEST:
                        handleAddComment(message);
                        break;
                    case GET_PROFILE_REQUEST:
                        handleGetProfile(message);
                        break;
                    case UPDATE_PROFILE_REQUEST:
                        handleUpdateProfile(message);
                        break;
                    case TOGGLE_FOLLOW_REQUEST:
                        handleToggleFollow(message);
                        break;
                    case GET_DEV_LIST_REQUEST:
                        handleGetDevList();
                        break;
                    case GET_NOTIFICATIONS_REQUEST:
                        handleGetNotifications();
                        break;
                    case MARK_NOTIFICATIONS_READ_REQUEST:
                        handleMarkNotificationsRead();
                        break;
                    case CLEAR_NOTIFICATIONS_REQUEST:
                        handleClearNotifications();
                        break;
                    case DELETE_COMMENT_REQUEST:
                        handleDeleteComment(message);
                        break;
                    default:
                        break;
                }
            }
        } catch (Exception e) {
            System.out.println("- Client ngắt kết nối: " + (currentUser != null ? currentUser.getUsername() : "Chưa đăng nhập"));
        } finally {
            if (currentUser != null) {
                Server.onlineClients.remove(currentUser.getUsername());
                System.out.println("❌ User đã rời mạng: " + currentUser.getUsername());
                Server.broadcastUserList();
            }
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    public void sendMessage(Message msg) {
        try {
            synchronized (out) {
                out.reset();
                out.writeObject(msg);
                out.flush();
            }
        } catch (IOException e) {
            System.err.println("Lỗi gửi tin tới " + (currentUser != null ? currentUser.getUsername() : "Client") + ": " + e.getMessage());
        }
    }

    private void handleRegister(Message message) {
        String username = message.getSender();
        String password = message.getPassword();
        UserProfile profile = (UserProfile) message.getPayload();
        String fullName = profile != null ? profile.getFullName() : username;
        String itLevel = profile != null ? profile.getItLevel() : "Junior Developer";
        String techStack = profile != null ? profile.getTechStack() : "Java, MySQL, Git";

        String error = DatabaseManager.registerUser(username, password, fullName, itLevel, techStack, "127.0.0.1", 9000);
        Message resp = new Message(MessageType.REGISTER_RESPONSE, "server", username);
        if (error == null) {
            resp.setSuccess(true);
            resp.setContent("Đăng ký thành công tài khoản @" + username + "! Hãy đăng nhập ngay.");
        } else {
            resp.setSuccess(false);
            resp.setContent(error);
        }
        sendMessage(resp);
    }

    private void handleLogin(Message message) {
        User user = (User) message.getPayload();
        String username = (user != null) ? user.getUsername() : message.getSender();
        String password = message.getPassword();

        String authError = DatabaseManager.authenticateUser(username, password);
        Message resp = new Message(MessageType.LOGIN_RESPONSE, "server", username);

        if (authError != null) {
            resp.setSuccess(false);
            resp.setContent(authError);
            sendMessage(resp);
            return;
        }

        this.currentUser = user;
        Server.onlineClients.put(currentUser.getUsername(), this);
        DatabaseManager.upsertUser(currentUser.getUsername(), currentUser.getIpAddress(), currentUser.getPeerPort());

        UserProfile myProfile = DatabaseManager.getUserProfile(currentUser.getUsername(), currentUser.getUsername());
        resp.setSuccess(true);
        resp.setContent("Đăng nhập thành công!");
        resp.setPayload(myProfile);
        sendMessage(resp);

        Server.broadcastUserList();
    }

    private void handleTextMessage(Message message) {
        String senderName = currentUser != null ? currentUser.getUsername() : message.getSender();
        String receiverName = message.getReceiver();

        if (!DatabaseManager.isMutualFriend(senderName, receiverName)) {
            Message err = new Message(MessageType.CHAT_ERROR, "server", senderName);
            err.setContent(receiverName);
            err.setPayload("Bạn chỉ có thể nhắn tin khi cả hai cùng theo dõi nhau.");
            sendMessage(err);
            return;
        }

        String timeStr = new SimpleDateFormat("HH:mm").format(new Date());
        long nowMs = System.currentTimeMillis();
        String msgId = (message.getMessageId() != null && !message.getMessageId().trim().isEmpty())
                ? message.getMessageId()
                : UUID.randomUUID().toString();
        message.setMessageId(msgId);

        if (message.getType() == MessageType.VOICE_MESSAGE) {
            int dur = 1;
            try { dur = Integer.parseInt(message.getContent()); } catch (Exception ignored) {}
            byte[] wav = (message.getPayload() instanceof byte[]) ? (byte[]) message.getPayload() : null;
            DatabaseManager.saveChatMessage(
                    msgId, senderName, receiverName,
                    "VOICE", "[Tin nhắn thoại]", wav, dur, timeStr, nowMs
            );
        } else {
            DatabaseManager.saveChatMessage(
                    msgId, senderName, receiverName,
                    "TEXT", message.getContent(), null, 0, timeStr, nowMs
            );
        }

        // Nếu người nhận đang online thì đẩy tin nhắn tới ngay; nếu offline thì tin nhắn đã nằm sẵn trong DB
        if (Server.onlineClients.containsKey(receiverName)) {
            Server.onlineClients.get(receiverName).sendMessage(message);
        }
    }

    private void handleGetChatHistory(Message message) {
        String viewer = currentUser != null ? currentUser.getUsername() : message.getSender();
        String targetUser = message.getContent();
        List<StoredChatMessage> history = DatabaseManager.getChatHistory(viewer, targetUser);

        Message resp = new Message(MessageType.GET_CHAT_HISTORY_RESPONSE, "server", viewer);
        resp.setContent(targetUser);
        resp.setPayload(history);
        sendMessage(resp);
    }

    private void handleClearChatHistory(Message message) {
        String viewer = currentUser != null ? currentUser.getUsername() : message.getSender();
        String targetUser = message.getContent();
        DatabaseManager.deleteChatHistory(viewer, targetUser);
    }

    private void handleGetIpRequest(Message message) {
        String senderName = currentUser != null ? currentUser.getUsername() : message.getSender();
        String targetUsername = message.getReceiver();

        if (!DatabaseManager.isMutualFriend(senderName, targetUsername)) {
            Message err = new Message(MessageType.CHAT_ERROR, "server", senderName);
            err.setContent(targetUsername);
            err.setPayload("Hai bạn không còn là bạn bè nên không thể truyền tệp P2P.");
            sendMessage(err);
            return;
        }

        if (Server.onlineClients.containsKey(targetUsername)) {
            User targetUser = Server.onlineClients.get(targetUsername).currentUser;
            Message response = new Message(MessageType.GET_IP_RESPONSE, "server", senderName);
            response.setPayload(targetUser);
            this.sendMessage(response);
            System.out.println("-> Cấp thông tin P2P của @" + targetUsername + " cho @" + senderName);
        } else {
            Message err = new Message(MessageType.CHAT_ERROR, "server", senderName);
            err.setContent(targetUsername);
            err.setPayload("@" + targetUsername + " hiện đang ngoại tuyến nên không thể truyền tệp P2P trực tiếp.");
            sendMessage(err);
        }
    }

    private void handleGetFeed(Message message) {
        boolean followingOnly = message.getPayload() instanceof Boolean && (Boolean) message.getPayload();
        String viewer = currentUser != null ? currentUser.getUsername() : message.getSender();
        List<Post> feed = DatabaseManager.getFeed(viewer, followingOnly);

        Message resp = new Message(MessageType.GET_FEED_RESPONSE, "server", viewer);
        resp.setPayload(feed);
        sendMessage(resp);
    }

    private void handleCreatePost(Message message) {
        try {
            Post post = (Post) message.getPayload();
            if (post != null) {
                DatabaseManager.createPost(post);
                Message resp = new Message(MessageType.CREATE_POST_RESPONSE, "server", post.getAuthor());
                resp.setPayload(post);
                sendMessage(resp);

                for (ClientHandler client : Server.onlineClients.values()) {
                    if (client != null && client.currentUser != null) {
                        List<Post> clientFeed = DatabaseManager.getFeed(client.currentUser.getUsername(), false);
                        Message feedMsg = new Message(MessageType.GET_FEED_RESPONSE, "server", client.currentUser.getUsername());
                        feedMsg.setPayload(clientFeed);
                        client.sendMessage(feedMsg);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleLikePost(Message message) {
        String postId = (String) message.getPayload();
        String username = currentUser != null ? currentUser.getUsername() : message.getSender();
        boolean liked = DatabaseManager.toggleLikePost(postId, username);

        Message resp = new Message(MessageType.LIKE_POST_RESPONSE, "server", username);
        resp.setContent(postId);
        resp.setPayload(liked);
        sendMessage(resp);

        if (liked) {
            String postAuthor = findPostAuthor(postId, username);
            pushNotificationToUser(postAuthor, username, "@" + username + " đã thích bài viết của bạn.", "POST:" + postId);
        }
    }

    private void handleAddComment(Message message) {
        try {
            Comment comment = (Comment) message.getPayload();
            if (comment != null) {
                DatabaseManager.addComment(comment);

                String actor = comment.getAuthor();
                Message resp = new Message(MessageType.ADD_COMMENT_RESPONSE, "server", actor);
                resp.setPayload(comment);
                sendMessage(resp);

                String rawContent = comment.getContent() != null ? comment.getContent() : "";
                String cleanContent = stripReplyTag(rawContent);
                String targetAction = "POST:" + comment.getPostId();

                java.util.Set<String> notifiedUsers = new java.util.HashSet<>();
                notifiedUsers.add(actor.toLowerCase());

                Post targetPost = findPostById(comment.getPostId(), actor);
                String postAuthor = (targetPost != null) ? targetPost.getAuthor() : null;

                String parentCommentId = extractReplyParentId(rawContent);
                if (parentCommentId != null && targetPost != null && targetPost.getComments() != null) {
                    for (Comment c : targetPost.getComments()) {
                        if (parentCommentId.equals(c.getId())) {
                            String parentAuthor = c.getAuthor();
                            if (parentAuthor != null && !notifiedUsers.contains(parentAuthor.toLowerCase())) {
                                notifiedUsers.add(parentAuthor.toLowerCase());
                                pushNotificationToUser(
                                        parentAuthor,
                                        actor,
                                        "@" + actor + " đã trả lời bình luận của bạn: \"" + cleanContent + "\"",
                                        targetAction
                                );
                            }
                            break;
                        }
                    }
                }

                if (postAuthor != null && !notifiedUsers.contains(postAuthor.toLowerCase())) {
                    notifiedUsers.add(postAuthor.toLowerCase());
                    pushNotificationToUser(
                            postAuthor,
                            actor,
                            "@" + actor + " đã bình luận bài viết của bạn: \"" + cleanContent + "\"",
                            targetAction
                    );
                }

                if (targetPost != null && targetPost.getComments() != null) {
                    for (Comment existingCmt : targetPost.getComments()) {
                        String participant = existingCmt.getAuthor();
                        if (participant != null && !notifiedUsers.contains(participant.toLowerCase())) {
                            notifiedUsers.add(participant.toLowerCase());
                            String ownerLabel = (postAuthor != null) ? "bài viết của @" + postAuthor : "bài viết bạn đã bình luận";
                            pushNotificationToUser(
                                    participant,
                                    actor,
                                    "@" + actor + " cũng đã bình luận về " + ownerLabel + ": \"" + cleanContent + "\"",
                                    targetAction
                            );
                        }
                    }
                }

                for (ClientHandler client : Server.onlineClients.values()) {
                    if (client != null && client.currentUser != null
                            && !client.currentUser.getUsername().equalsIgnoreCase(actor)) {
                        Message syncCmt = new Message(MessageType.ADD_COMMENT_RESPONSE, "server", client.currentUser.getUsername());
                        syncCmt.setPayload(comment);
                        client.sendMessage(syncCmt);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Post findPostById(String postId, String viewer) {
        if (postId == null) return null;
        List<Post> posts = DatabaseManager.getFeed(viewer, false);
        for (Post p : posts) {
            if (postId.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private String extractReplyParentId(String raw) {
        if (raw != null && raw.startsWith("[reply:")) {
            int endIdx = raw.indexOf("]");
            if (endIdx > 7) {
                return raw.substring(7, endIdx).trim();
            }
        }
        return null;
    }

    private String stripReplyTag(String raw) {
        if (raw == null) return "";
        if (raw.startsWith("[reply:")) {
            int endIdx = raw.indexOf("]");
            if (endIdx > 0 && endIdx + 1 < raw.length()) {
                return raw.substring(endIdx + 1).trim();
            }
        }
        return raw;
    }

    private void handleGetProfile(Message message) {
        String targetUser = message.getContent();
        if (targetUser == null || targetUser.trim().isEmpty()) {
            targetUser = currentUser != null ? currentUser.getUsername() : message.getSender();
        }
        String viewer = currentUser != null ? currentUser.getUsername() : message.getSender();
        UserProfile profile = DatabaseManager.getUserProfile(targetUser, viewer);

        Message resp = new Message(MessageType.GET_PROFILE_RESPONSE, "server", viewer);
        resp.setPayload(profile);
        sendMessage(resp);
    }

    private void handleUpdateProfile(Message message) {
        UserProfile profile = (UserProfile) message.getPayload();
        if (profile != null) {
            DatabaseManager.updateUserProfile(profile);
            Message resp = new Message(MessageType.UPDATE_PROFILE_RESPONSE, "server", profile.getUsername());
            resp.setPayload(profile);
            sendMessage(resp);
        }
    }

    private void handleToggleFollow(Message message) {
        String targetUser = message.getContent();
        String follower = currentUser != null ? currentUser.getUsername() : message.getSender();
        boolean isNowFollowing = DatabaseManager.toggleFollow(follower, targetUser);

        Message resp = new Message(MessageType.TOGGLE_FOLLOW_RESPONSE, "server", follower);
        resp.setContent(targetUser);
        resp.setPayload(isNowFollowing);
        sendMessage(resp);

        ClientHandler targetHandler = Server.onlineClients.get(targetUser);
        if (targetHandler != null) {
            UserProfile followerFromTargetView = DatabaseManager.getUserProfile(follower, targetUser);
            boolean targetFollowsBack = followerFromTargetView != null && followerFromTargetView.isFollowing();

            Message syncTarget = new Message(MessageType.TOGGLE_FOLLOW_RESPONSE, "server", targetUser);
            syncTarget.setContent(follower);
            syncTarget.setPayload(targetFollowsBack);
            targetHandler.sendMessage(syncTarget);
        }

        Server.broadcastUserList();

        if (isNowFollowing) {
            pushNotificationToUser(targetUser, follower, "@" + follower + " đã bắt đầu theo dõi bạn.", "PROFILE:" + follower);
        }
    }

    private void handleGetNotifications() {
        String username = currentUser != null ? currentUser.getUsername() : "";
        List<Notification> list = DatabaseManager.getNotifications(username);
        Message resp = new Message(MessageType.GET_NOTIFICATIONS_RESPONSE, "server", username);
        resp.setPayload(list);
        sendMessage(resp);
    }

    private void handleMarkNotificationsRead() {
        String username = currentUser != null ? currentUser.getUsername() : "";
        DatabaseManager.markAllNotificationsRead(username);
    }

    private void handleClearNotifications() {
        String username = currentUser != null ? currentUser.getUsername() : "";
        DatabaseManager.clearNotifications(username);
    }

    private String findPostAuthor(String postId, String viewer) {
        if (postId == null) return null;
        List<Post> posts = DatabaseManager.getFeed(viewer, false);
        for (Post p : posts) {
            if (postId.equals(p.getId())) {
                return p.getAuthor();
            }
        }
        return null;
    }

    private void pushNotificationToUser(String targetUsername, String actorUsername, String messageText, String targetAction) {
        if (targetUsername == null || targetUsername.equalsIgnoreCase(actorUsername)) {
            return;
        }
        Notification notifObj = new Notification(
                UUID.randomUUID().toString(),
                targetUsername,
                actorUsername,
                messageText,
                targetAction,
                false,
                System.currentTimeMillis()
        );
        DatabaseManager.saveNotification(notifObj);

        ClientHandler targetHandler = Server.onlineClients.get(targetUsername);
        if (targetHandler != null) {
            Message msg = new Message(MessageType.NOTIFICATION, actorUsername, targetUsername);
            msg.setContent(messageText);
            msg.setPayload(notifObj);
            targetHandler.sendMessage(msg);
        }
    }

    private void handleDeleteComment(Message message) {
        String postId = message.getContent();
        String commentId = (String) message.getPayload();
        String requester = currentUser != null ? currentUser.getUsername() : message.getSender();

        boolean deleted = DatabaseManager.deleteCommentAndReplies(postId, commentId, requester);
        if (deleted) {
            Message resp = new Message(MessageType.DELETE_COMMENT_RESPONSE, "server", requester);
            resp.setContent(postId);
            resp.setPayload(commentId);
            resp.setSuccess(true);

            for (ClientHandler client : Server.onlineClients.values()) {
                if (client != null && client.currentUser != null) {
                    client.sendMessage(resp);
                }
            }
        }
    }

    private void handleGetDevList() {
        String viewer = currentUser != null ? currentUser.getUsername() : "";
        List<UserProfile> devs = DatabaseManager.getDevList(viewer);

        Message resp = new Message(MessageType.GET_DEV_LIST_RESPONSE, "server", viewer);
        resp.setPayload(devs);
        sendMessage(resp);
    }
}