package server;

import model.*;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;

/**
 * Lớp xử lý luồng kết nối riêng cho từng Client kết nối đến Server
 */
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
            // Khởi tạo Stream
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            while (true) {
                Message message = (Message) in.readObject();
                if (message == null) break;

                switch (message.getType()) {
                    // 1. Phân hệ Định danh & Xác thực (Authentication & Registration)
                    case REGISTER_REQUEST:
                        handleRegister(message);
                        break;

                    case LOGIN:
                        handleLogin(message);
                        break;

                    case TEXT_MESSAGE:
                        handleTextMessage(message);
                        break;

                    case GET_IP_REQUEST:
                        handleGetIpRequest(message);
                        break;

                    case GET_USER_LIST:
                        Server.broadcastUserList();
                        break;

                    // 2. Phân hệ Bảng tin công nghệ (Newsfeed & Code Snippets)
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

                    // 3. Phân hệ Hồ sơ lập trình viên (Developer Profile)
                    case GET_PROFILE_REQUEST:
                        handleGetProfile(message);
                        break;

                    case UPDATE_PROFILE_REQUEST:
                        handleUpdateProfile(message);
                        break;

                    // 4. Phân hệ Cộng đồng & Theo dõi (Follow System)
                    case TOGGLE_FOLLOW_REQUEST:
                        handleToggleFollow(message);
                        break;

                    case GET_DEV_LIST_REQUEST:
                        handleGetDevList();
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

    // =========================================================
    // XỬ LÝ CHI TIẾT TỪNG LOẠI GÓI TIN
    // =========================================================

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
            System.out.println("✨ Đăng ký thành công: @" + username + " (" + itLevel + ")");
        } else {
            resp.setSuccess(false);
            resp.setContent(error);
            System.out.println("⚠️ Đăng ký thất bại cho @" + username + ": " + error);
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
            System.out.println("❌ Đăng nhập thất bại: @" + username + " - " + authError);
            return;
        }

        this.currentUser = user;
        Server.onlineClients.put(currentUser.getUsername(), this);
        System.out.println("✅ Đăng nhập: @" + currentUser.getUsername() + " (IP: " + currentUser.getIpAddress() + " | Port P2P: " + currentUser.getPeerPort() + ")");

        DatabaseManager.upsertUser(currentUser.getUsername(), currentUser.getIpAddress(), currentUser.getPeerPort());

        UserProfile myProfile = DatabaseManager.getUserProfile(currentUser.getUsername(), currentUser.getUsername());
        resp.setSuccess(true);
        resp.setContent("Đăng nhập thành công!");
        resp.setPayload(myProfile);
        sendMessage(resp);

        Server.broadcastUserList();
    }

    private void handleTextMessage(Message message) {
        String sender = currentUser != null ? currentUser.getUsername() : message.getSender();
        String receiverName = message.getReceiver();

        if (!DatabaseManager.isMutualFriend(sender, receiverName)) {
            System.out.println("🚫 Chặn tin nhắn từ @" + sender + " tới @" + receiverName + " (chưa là bạn bè)");
            Message err = new Message(MessageType.CHAT_ERROR, "server", receiverName);
            err.setContent("Chỉ bạn bè (theo dõi nhau) mới có thể nhắn tin cho nhau!");
            sendMessage(err);
            return;
        }

        if (Server.onlineClients.containsKey(receiverName)) {
            Server.onlineClients.get(receiverName).sendMessage(message);
        } else {
            System.out.println("⚠️ Không tìm thấy người nhận chat: " + receiverName);
            Message err = new Message(MessageType.CHAT_ERROR, "server", receiverName);
            err.setContent("@" + receiverName + " hiện đang ngoại tuyến.");
            sendMessage(err);
        }
    }

    private void handleGetIpRequest(Message message) {
        String sender = currentUser != null ? currentUser.getUsername() : message.getSender();
        String targetUsername = message.getReceiver();

        if (!DatabaseManager.isMutualFriend(sender, targetUsername)) {
            System.out.println("🚫 Chặn truyền file P2P từ @" + sender + " tới @" + targetUsername + " (chưa là bạn bè)");
            Message err = new Message(MessageType.CHAT_ERROR, "server", targetUsername);
            err.setContent("Chỉ bạn bè (theo dõi nhau) mới có thể gửi tệp P2P cho nhau!");
            sendMessage(err);
            return;
        }

        if (Server.onlineClients.containsKey(targetUsername)) {
            User targetUser = Server.onlineClients.get(targetUsername).currentUser;
            Message response = new Message(MessageType.GET_IP_RESPONSE, "server", sender);
            response.setPayload(targetUser);
            this.sendMessage(response);
            System.out.println("-> Cấp thông tin P2P của @" + targetUsername + " cho @" + sender);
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
                System.out.println("📝 Bài viết mới từ @" + post.getAuthor() + ": " + post.getTitle());

                Message resp = new Message(MessageType.CREATE_POST_RESPONSE, "server", post.getAuthor());
                resp.setPayload(post);
                sendMessage(resp);

                for (ClientHandler client : Server.onlineClients.values()) {
                    if (client != null && client.currentUser != null) {
                        try {
                            List<Post> clientFeed = DatabaseManager.getFeed(client.currentUser.getUsername(), false);
                            Message feedMsg = new Message(MessageType.GET_FEED_RESPONSE, "server", client.currentUser.getUsername());
                            feedMsg.setPayload(clientFeed);
                            client.sendMessage(feedMsg);
                        } catch (Exception ex) {
                            System.err.println("Lỗi gửi feed tới " + client.currentUser.getUsername() + ": " + ex.getMessage());
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Lỗi xử lý CREATE_POST_REQUEST: " + e.getMessage());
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

        // Gửi thông báo real-time cho tác giả bài viết khi có lượt thích mới
        if (liked) {
            String postAuthor = findPostAuthor(postId, username);
            pushNotificationToUser(postAuthor, username, "@" + username + " đã thích bài viết của bạn.");
        }
    }

    private void handleAddComment(Message message) {
        try {
            Comment comment = (Comment) message.getPayload();
            if (comment != null) {
                DatabaseManager.addComment(comment);

                Message resp = new Message(MessageType.ADD_COMMENT_RESPONSE, "server", comment.getAuthor());
                resp.setPayload(comment);
                sendMessage(resp);

                // Gửi thông báo real-time cho tác giả bài viết
                String postAuthor = findPostAuthor(comment.getPostId(), comment.getAuthor());
                pushNotificationToUser(
                        postAuthor,
                        comment.getAuthor(),
                        "@" + comment.getAuthor() + " đã bình luận bài viết của bạn: \"" + comment.getContent() + "\""
                );

                // Thông báo cập nhật feed cho mọi người
                for (ClientHandler client : Server.onlineClients.values()) {
                    if (client != null && client.currentUser != null) {
                        try {
                            List<Post> clientFeed = DatabaseManager.getFeed(client.currentUser.getUsername(), false);
                            Message feedMsg = new Message(MessageType.GET_FEED_RESPONSE, "server", client.currentUser.getUsername());
                            feedMsg.setPayload(clientFeed);
                            client.sendMessage(feedMsg);
                        } catch (Exception ex) {
                            System.err.println("Lỗi gửi comment feed: " + ex.getMessage());
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Lỗi xử lý ADD_COMMENT_REQUEST: " + e.getMessage());
            e.printStackTrace();
        }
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
            System.out.println("👤 Cập nhật hồ sơ thành công: @" + profile.getUsername());

            Message resp = new Message(MessageType.UPDATE_PROFILE_RESPONSE, "server", profile.getUsername());
            resp.setPayload(profile);
            sendMessage(resp);
        }
    }

    private void handleToggleFollow(Message message) {
        String targetUser = message.getContent();
        String follower = currentUser != null ? currentUser.getUsername() : message.getSender();
        if (targetUser == null || targetUser.equals(follower)) return;

        boolean isNowFollowing = DatabaseManager.toggleFollow(follower, targetUser);

        Message resp = new Message(MessageType.TOGGLE_FOLLOW_RESPONSE, "server", follower);
        resp.setContent(targetUser);
        resp.setPayload(isNowFollowing);
        sendMessage(resp);

        // Gửi thông báo real-time khi có người theo dõi mới
        if (isNowFollowing) {
            pushNotificationToUser(targetUser, follower, "@" + follower + " đã bắt đầu theo dõi bạn.");
        }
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

    private void pushNotificationToUser(String targetUsername, String actorUsername, String messageText) {
        if (targetUsername == null || targetUsername.equalsIgnoreCase(actorUsername)) {
            return; // Không gửi thông báo cho chính mình
        }
        ClientHandler targetHandler = Server.onlineClients.get(targetUsername);
        if (targetHandler != null) {
            Message notif = new Message(MessageType.NOTIFICATION, actorUsername, targetUsername);
            notif.setContent(messageText);
            targetHandler.sendMessage(notif);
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