package server;

import model.Comment;
import model.Notification;
import model.Post;
import model.StoredChatMessage;
import model.User;
import model.UserProfile;

import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý kết nối và thao tác Cơ sở dữ liệu XAMPP MySQL (it_world)
 * Hỗ trợ tự động tạo Database, Bảng, Dữ liệu mẫu và cơ chế Fallback an toàn.
 */
public class DatabaseManager {
    private static final String DB_NAME = "it_world";
    private static boolean isConnected = false;

    private static String dbUrl = "jdbc:mysql://localhost:3306/" + DB_NAME + "?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
    private static String dbUser = "root";
    private static String dbPass = "";

    // Bộ nhớ đệm InMemory Fallback (sử dụng khi MySQL chưa được bật trên máy)
    private static final Map<String, UserProfile> memoryProfiles = new ConcurrentHashMap<>();
    private static final List<Post> memoryPosts = Collections.synchronizedList(new ArrayList<>());
    private static final Set<String> memoryLikes = Collections.synchronizedSet(new HashSet<>());
    private static final Set<String> memoryFollows = Collections.synchronizedSet(new HashSet<>());
    private static final List<Notification> memoryNotifications = Collections.synchronizedList(new ArrayList<>());
    private static final List<StoredChatMessage> memoryChatMessages = Collections.synchronizedList(new ArrayList<>());

    public static synchronized void initDatabase() {
        System.out.println("-> [DatabaseManager] Đang kiểm tra kết nối XAMPP MySQL...");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("⚠️ Chưa tìm thấy MySQL JDBC Driver. Sẽ sử dụng bộ nhớ đệm Memory Fallback.");
            initMemoryFallback();
            return;
        }

        String[] possibleUrls = {
                "jdbc:mysql://localhost:3306/?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
                "jdbc:mysql://localhost:3307/?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
                "jdbc:mysql://127.0.0.1:3306/?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true"
        };
        String[] possiblePass = {"", "root", "root"};

        Connection conn = null;
        for (String url : possibleUrls) {
            for (String pass : possiblePass) {
                try {
                    conn = DriverManager.getConnection(url, dbUser, pass);
                    if (conn != null) {
                        dbPass = pass;
                        int port = url.contains("3307") ? 3307 : 3306;
                        dbUrl = "jdbc:mysql://localhost:" + port + "/" + DB_NAME + "?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
                        break;
                    }
                } catch (Exception ignored) {}
            }
            if (conn != null) break;
        }

        if (conn == null) {
            System.out.println("⚠️ Không thể kết nối tới XAMPP MySQL (Port 3306).");
            System.out.println("👉 Vui lòng mở XAMPP Control Panel và ấn [Start] ở mục MySQL.");
            System.out.println("⚡ Hệ thống tự động chuyển sang chế độ Memory Cache (Bộ nhớ tạm thời) để tiếp tục hoạt động!");
            initMemoryFallback();
            return;
        }

        try {
            Statement stmt = conn.createStatement();
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + DB_NAME + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            stmt.close();
            conn.close();

            Connection dbConn = getConnection();
            if (dbConn != null) {
                createTablesIfNotExist(dbConn);
                seedSampleData(dbConn);
                dbConn.close();
                isConnected = true;
                System.out.println("✅ [DatabaseManager] Kết nối XAMPP MySQL thành công (Database: " + DB_NAME + ")!");
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Lỗi thiết lập cấu trúc database: " + e.getMessage());
            initMemoryFallback();
        }
    }

    private static Connection getConnection() {
        try {
            return DriverManager.getConnection(dbUrl, dbUser, dbPass);
        } catch (Exception e) {
            return null;
        }
    }

    private static void createTablesIfNotExist(Connection conn) throws SQLException {
        Statement stmt = conn.createStatement();

        // 1. Users
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `users` (" +
                "`username` VARCHAR(50) NOT NULL PRIMARY KEY, " +
                "`password` VARCHAR(100) DEFAULT '123456', " +
                "`ip_address` VARCHAR(50) DEFAULT '127.0.0.1', " +
                "`peer_port` INT DEFAULT 9000, " +
                "`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        // 2. Profiles
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `user_profiles` (" +
                "`username` VARCHAR(50) NOT NULL PRIMARY KEY, " +
                "`full_name` VARCHAR(100) DEFAULT '', " +
                "`it_level` VARCHAR(50) DEFAULT 'Junior Developer', " +
                "`bio` TEXT, " +
                "`tech_stack` VARCHAR(255) DEFAULT 'Java, Spring Boot, MySQL', " +
                "`github_url` VARCHAR(255) DEFAULT 'https://github.com', " +
                "`avatar_color` INT DEFAULT 0, " +
                "`updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (`username`) REFERENCES `users`(`username`) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        try {
            stmt.executeUpdate("ALTER TABLE `user_profiles` ADD COLUMN `avatar_data` LONGBLOB NULL");
        } catch (SQLException ignored) {}

        // 3. Posts
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `posts` (" +
                "`id` VARCHAR(50) NOT NULL PRIMARY KEY, " +
                "`author` VARCHAR(50) NOT NULL, " +
                "`title` VARCHAR(255) NOT NULL, " +
                "`content` TEXT NOT NULL, " +
                "`code_snippet` TEXT, " +
                "`code_language` VARCHAR(50) DEFAULT 'Java', " +
                "`tags` VARCHAR(255) DEFAULT '#java', " +
                "`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (`author`) REFERENCES `users`(`username`) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        // 4. Post Likes
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `post_likes` (" +
                "`post_id` VARCHAR(50) NOT NULL, " +
                "`username` VARCHAR(50) NOT NULL, " +
                "`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "PRIMARY KEY (`post_id`, `username`), " +
                "FOREIGN KEY (`post_id`) REFERENCES `posts`(`id`) ON DELETE CASCADE, " +
                "FOREIGN KEY (`username`) REFERENCES `users`(`username`) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        // 5. Comments
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `comments` (" +
                "`id` VARCHAR(50) NOT NULL PRIMARY KEY, " +
                "`post_id` VARCHAR(50) NOT NULL, " +
                "`author` VARCHAR(50) NOT NULL, " +
                "`content` TEXT NOT NULL, " +
                "`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (`post_id`) REFERENCES `posts`(`id`) ON DELETE CASCADE, " +
                "FOREIGN KEY (`author`) REFERENCES `users`(`username`) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        // 6. Follows
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `follows` (" +
                "`follower` VARCHAR(50) NOT NULL, " +
                "`following` VARCHAR(50) NOT NULL, " +
                "`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "PRIMARY KEY (`follower`, `following`), " +
                "FOREIGN KEY (`follower`) REFERENCES `users`(`username`) ON DELETE CASCADE, " +
                "FOREIGN KEY (`following`) REFERENCES `users`(`username`) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        // 7. Notifications
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `notifications` (" +
                "`id` VARCHAR(50) NOT NULL PRIMARY KEY, " +
                "`recipient` VARCHAR(50) NOT NULL, " +
                "`actor` VARCHAR(50) NOT NULL, " +
                "`content` TEXT NOT NULL, " +
                "`target_action` VARCHAR(100), " +
                "`is_read` BOOLEAN DEFAULT FALSE, " +
                "`created_at_millis` BIGINT NOT NULL, " +
                "FOREIGN KEY (`recipient`) REFERENCES `users`(`username`) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        // 8. Chat Messages (Lưu lịch sử tin nhắn văn bản & tin nhắn thoại)
        stmt.executeUpdate("CREATE TABLE IF NOT EXISTS `chat_messages` (" +
                "`id` VARCHAR(64) NOT NULL PRIMARY KEY, " +
                "`sender` VARCHAR(50) NOT NULL, " +
                "`receiver` VARCHAR(50) NOT NULL, " +
                "`msg_type` VARCHAR(20) NOT NULL DEFAULT 'TEXT', " +
                "`content` TEXT, " +
                "`audio_data` LONGBLOB, " +
                "`audio_duration` INT DEFAULT 0, " +
                "`created_at` VARCHAR(20) NOT NULL, " +
                "`timestamp_ms` BIGINT NOT NULL, " +
                "`deleted_by_sender` BOOLEAN NOT NULL DEFAULT FALSE, " +
                "`deleted_by_receiver` BOOLEAN NOT NULL DEFAULT FALSE, " +
                "INDEX `idx_chat_pair` (`sender`, `receiver`, `timestamp_ms`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        try {
            stmt.executeUpdate("ALTER TABLE `chat_messages` ADD COLUMN `deleted_by_sender` BOOLEAN NOT NULL DEFAULT FALSE");
        } catch (SQLException ignored) {}
        try {
            stmt.executeUpdate("ALTER TABLE `chat_messages` ADD COLUMN `deleted_by_receiver` BOOLEAN NOT NULL DEFAULT FALSE");
        } catch (SQLException ignored) {}

        stmt.close();
    }

    private static void seedSampleData(Connection conn) {
        try {
            Statement checkStmt = conn.createStatement();
            ResultSet rs = checkStmt.executeQuery("SELECT COUNT(*) FROM `users`");
            if (rs.next() && rs.getInt(1) == 0) {
                System.out.println("-> Đang khởi tạo dữ liệu mẫu cho cộng đồng IT World...");
                Statement insertStmt = conn.createStatement();

                insertStmt.executeUpdate("INSERT IGNORE INTO `users` (`username`, `ip_address`, `peer_port`) VALUES " +
                        "('alex_dev', '127.0.0.1', 9001), " +
                        "('sarah_tech', '127.0.0.1', 9002), " +
                        "('david_cloud', '127.0.0.1', 9003)");

                insertStmt.executeUpdate("INSERT IGNORE INTO `user_profiles` (`username`, `full_name`, `it_level`, `bio`, `tech_stack`, `github_url`) VALUES " +
                        "('alex_dev', 'Alex Ferguson', 'Senior Backend Engineer', 'Đam mê High-Concurrency, Distributed Systems và Clean Architecture.', 'Java, Spring Boot, Redis, Kafka, Docker', 'https://github.com/alex-dev'), " +
                        "('sarah_tech', 'Sarah Connor', 'Solution Architect', '10 năm kinh nghiệm thiết kế hệ thống Microservices & Cloud-Native.', 'Java, Go, Kubernetes, AWS, PostgreSQL', 'https://github.com/sarah-tech'), " +
                        "('david_cloud', 'David Beckham', 'DevOps / Cloud Engineer', 'Chuyên gia CI/CD Pipeline, Terraform và bảo mật hạ tầng mạng.', 'Docker, K8s, Linux, Terraform, Python', 'https://github.com/david-cloud')");

                insertStmt.executeUpdate("INSERT IGNORE INTO `follows` (`follower`, `following`) VALUES " +
                        "('alex_dev', 'sarah_tech'), " +
                        "('david_cloud', 'sarah_tech'), " +
                        "('sarah_tech', 'alex_dev')");

                insertStmt.executeUpdate("INSERT IGNORE INTO `posts` (`id`, `author`, `title`, `content`, `code_snippet`, `code_language`, `tags`, `created_at`) VALUES " +
                        "('post_1', 'sarah_tech', 'Tối ưu Socket I/O trong Java với Virtual Threads (Java 21)', " +
                        "'Trước Java 21, mỗi kết nối Socket phải dùng 1 Platform Thread từ OS, dễ gây tràn bộ nhớ khi có hàng chục nghìn client. Giờ đây với Virtual Threads (Project Loom), việc xử lý hàng triệu connection trở nên cực kỳ nhẹ nhàng!', " +
                        "'// Tạo Executor chạy Virtual Thread cho mỗi Client kết nối\\nServerSocket serverSocket = new ServerSocket(8000);\\nExecutorService executor = Executors.newVirtualThreadPerTask();\\n\\nwhile (true) {\\n    Socket socket = serverSocket.accept();\\n    executor.submit(() -> handleClient(socket));\\n}', " +
                        "'Java', '#java #concurrency #socket #backend', NOW() - INTERVAL 2 HOUR), " +
                        "('post_2', 'alex_dev', 'Nguyên lý SOLID: Single Responsibility Principle trong Java Swing', " +
                        "'Một lỗi thường gặp khi code giao diện Java Swing là nhét tất cả code Socket, Vẽ giao diện, và Xử lý sự kiện vào chung 1 file JFrame. Hãy chia nhỏ thành View, Service và Model để code sạch và dễ bảo trì hơn rất nhiều!', " +
                        "'// Tách riêng Service mạng và UI View\\npublic class PeerService {\\n    public static void sendFile(String ip, int port, String path, FileCallback cb) {\\n        // Xử lý stream truyền file ở luồng ngầm\\n    }\\n}', " +
                        "'Java', '#architecture #clean-code #java', NOW() - INTERVAL 5 HOUR)");

                insertStmt.executeUpdate("INSERT IGNORE INTO `comments` (`id`, `post_id`, `author`, `content`, `created_at`) VALUES " +
                        "('cmt_1', 'post_1', 'alex_dev', 'Chia sẻ rất hay! Virtual Threads giúp giảm tải RAM đáng kinh ngạc.', NOW() - INTERVAL 1 HOUR), " +
                        "('cmt_2', 'post_1', 'david_cloud', 'Rất hữu ích cho các dự án Socket và Chat Server!', NOW() - INTERVAL 30 MINUTE)");

                insertStmt.close();
            }
            checkStmt.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized boolean recallChatMessage(String messageId, String sender) {
        if (messageId == null || messageId.trim().isEmpty() || sender == null) return false;
        Connection conn = getConnection();
        if (conn != null) {
            try {
                String sql = "UPDATE `chat_messages` SET `content` = 'Tin nhắn đã được thu hồi', `msg_type` = 'RECALLED', `audio_data` = NULL WHERE `id` = ? AND `sender` = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, messageId);
                ps.setString(2, sender);
                int affected = ps.executeUpdate();
                ps.close();
                conn.close();
                return affected > 0;
            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        }

        for (int i = 0; i < memoryChatMessages.size(); i++) {
            StoredChatMessage m = memoryChatMessages.get(i);
            if (messageId.equals(m.getId()) && sender.equalsIgnoreCase(m.getSender())) {
                StoredChatMessage recalled = new StoredChatMessage(
                        m.getSender(), m.getReceiver(), "RECALLED", "Tin nhắn đã được thu hồi",
                        null, 0, m.getCreatedAt()
                );
                recalled.setId(m.getId());
                recalled.setDeletedBySender(m.isDeletedBySender());
                recalled.setDeletedByReceiver(m.isDeletedByReceiver());
                memoryChatMessages.set(i, recalled);
                return true;
            }
        }
        return false;
    }

    private static void initMemoryFallback() {
        if (!memoryProfiles.isEmpty()) return;

        UserProfile u1 = new UserProfile("sarah_tech");
        u1.setFullName("Sarah Connor");
        u1.setItLevel("Solution Architect");
        u1.setBio("10 năm kinh nghiệm thiết kế hệ thống Microservices & Cloud-Native.");
        u1.setTechStack("Java, Go, Kubernetes, AWS, PostgreSQL");
        u1.setGithubUrl("https://github.com/sarah-tech");
        u1.setFollowersCount(2);
        u1.setFollowingCount(1);
        u1.setPostsCount(1);

        UserProfile u2 = new UserProfile("alex_dev");
        u2.setFullName("Alex Ferguson");
        u2.setItLevel("Senior Backend Engineer");
        u2.setBio("Đam mê High-Concurrency, Distributed Systems và Clean Architecture.");
        u2.setTechStack("Java, Spring Boot, Redis, Kafka, Docker");
        u2.setGithubUrl("https://github.com/alex-dev");
        u2.setFollowersCount(1);
        u2.setFollowingCount(1);
        u2.setPostsCount(1);

        UserProfile u3 = new UserProfile("david_cloud");
        u3.setFullName("David Beckham");
        u3.setItLevel("DevOps / Cloud Engineer");
        u3.setBio("Chuyên gia CI/CD Pipeline, Terraform và bảo mật hạ tầng mạng.");
        u3.setTechStack("Docker, K8s, Linux, Terraform, Python");
        u3.setGithubUrl("https://github.com/david-cloud");
        u3.setFollowersCount(0);
        u3.setFollowingCount(1);
        u3.setPostsCount(0);

        memoryProfiles.put(u1.getUsername(), u1);
        memoryProfiles.put(u2.getUsername(), u2);
        memoryProfiles.put(u3.getUsername(), u3);

        memoryFollows.add("alex_dev:sarah_tech");
        memoryFollows.add("david_cloud:sarah_tech");
        memoryFollows.add("sarah_tech:alex_dev");

        Post p1 = new Post("post_1", "sarah_tech", "Tối ưu Socket I/O trong Java với Virtual Threads (Java 21)",
                "Trước Java 21, mỗi kết nối Socket phải dùng 1 Platform Thread từ OS, dễ gây tràn bộ nhớ khi có hàng chục nghìn client. Giờ đây với Virtual Threads (Project Loom), việc xử lý hàng triệu connection trở nên cực kỳ nhẹ nhàng!",
                "// Tạo Executor chạy Virtual Thread cho mỗi Client kết nối\nServerSocket serverSocket = new ServerSocket(8000);\nExecutorService executor = Executors.newVirtualThreadPerTask();\n\nwhile (true) {\n    Socket socket = serverSocket.accept();\n    executor.submit(() -> handleClient(socket));\n}",
                "Java", "#java #concurrency #socket #backend");
        p1.setAuthorLevel("Solution Architect");
        p1.setLikesCount(2);
        p1.getComments().add(new Comment("cmt_1", "post_1", "alex_dev", "Chia sẻ rất hay! Virtual Threads giúp giảm tải RAM đáng kinh ngạc."));
        p1.getComments().add(new Comment("cmt_2", "post_1", "david_cloud", "Rất hữu ích cho các dự án Socket và Chat Server!"));

        Post p2 = new Post("post_2", "alex_dev", "Nguyên lý SOLID: Single Responsibility Principle trong Java Swing",
                "Một lỗi thường gặp khi code giao diện Java Swing là nhét tất cả code Socket, Vẽ giao diện, và Xử lý sự kiện vào chung 1 file JFrame. Hãy chia nhỏ thành View, Service và Model để code sạch và dễ bảo trì hơn rất nhiều!",
                "// Tách riêng Service mạng và UI View\npublic class PeerService {\n    public static void sendFile(String ip, int port, String path, FileCallback cb) {\n        // Xử lý stream truyền file ở luồng ngầm\n    }\n}",
                "Java", "#architecture #clean-code #java");
        p2.setAuthorLevel("Senior Backend Engineer");

        memoryPosts.add(p1);
        memoryPosts.add(p2);
    }

    // =========================================================
    // XÁC THỰC & ĐĂNG KÝ TÀI KHOẢN
    // =========================================================

    public static synchronized String registerUser(String username, String password, String fullName, String itLevel, String techStack, String ip, int peerPort) {
        if (username == null || username.trim().isEmpty()) {
            return "Tên đăng nhập không được để trống!";
        }
        if (password == null || password.trim().isEmpty()) {
            return "Mật khẩu không được để trống!";
        }

        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement checkPs = conn.prepareStatement("SELECT `username` FROM `users` WHERE `username` = ?");
                checkPs.setString(1, username);
                ResultSet rs = checkPs.executeQuery();
                if (rs.next()) {
                    rs.close();
                    checkPs.close();
                    conn.close();
                    return "Tên đăng nhập @" + username + " đã tồn tại! Vui lòng chọn tên khác.";
                }
                rs.close();
                checkPs.close();

                PreparedStatement ps = conn.prepareStatement("INSERT INTO `users` (`username`, `password`, `ip_address`, `peer_port`) VALUES (?, ?, ?, ?)");
                ps.setString(1, username);
                ps.setString(2, password);
                ps.setString(3, ip != null ? ip : "127.0.0.1");
                ps.setInt(4, peerPort);
                ps.executeUpdate();
                ps.close();

                PreparedStatement psProfile = conn.prepareStatement("INSERT INTO `user_profiles` (`username`, `full_name`, `it_level`, `bio`, `tech_stack`, `github_url`) VALUES (?, ?, ?, ?, ?, ?)");
                psProfile.setString(1, username);
                psProfile.setString(2, (fullName != null && !fullName.trim().isEmpty()) ? fullName : username);
                psProfile.setString(3, (itLevel != null && !itLevel.trim().isEmpty()) ? itLevel : "Junior Developer");
                psProfile.setString(4, "Lập trình viên đam mê công nghệ tại IT World.");
                psProfile.setString(5, (techStack != null && !techStack.trim().isEmpty()) ? techStack : "Java, MySQL, Git");
                psProfile.setString(6, "https://github.com/" + username);
                psProfile.executeUpdate();
                psProfile.close();

                conn.close();
                return null;
            } catch (SQLException e) {
                e.printStackTrace();
                return "Lỗi CSDL: " + e.getMessage();
            }
        }

        if (memoryProfiles.containsKey(username)) {
            return "Tên đăng nhập @" + username + " đã tồn tại!";
        }
        UserProfile p = new UserProfile(username);
        if (fullName != null && !fullName.trim().isEmpty()) p.setFullName(fullName);
        if (itLevel != null && !itLevel.trim().isEmpty()) p.setItLevel(itLevel);
        if (techStack != null && !techStack.trim().isEmpty()) p.setTechStack(techStack);
        memoryProfiles.put(username, p);
        return null;
    }

    public static synchronized String authenticateUser(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            return "Vui lòng nhập tên đăng nhập!";
        }
        if (password == null) password = "";

        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT `password` FROM `users` WHERE `username` = ?");
                ps.setString(1, username);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    rs.close();
                    ps.close();
                    conn.close();
                    return "Tài khoản @" + username + " không tồn tại! Vui lòng chuyển sang tab Đăng ký.";
                }

                String dbPass = rs.getString("password");
                rs.close();
                ps.close();
                conn.close();

                if (dbPass == null || dbPass.isEmpty() || dbPass.equals(password)) {
                    return null;
                } else {
                    return "Mật khẩu không chính xác! Vui lòng thử lại.";
                }
            } catch (SQLException e) {
                e.printStackTrace();
                return "Lỗi CSDL: " + e.getMessage();
            }
        }

        return null;
    }

    // =========================================================
    // LƯU & TẢI LỊCH SỬ TRÒ CHUYỆN + DANH SÁCH BẠN BÈ
    // =========================================================

    public static synchronized void saveChatMessage(String id, String sender, String receiver, String msgType,
                                                    String content, byte[] audioData, int audioDuration,
                                                    String createdAt, long timestampMs) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO `chat_messages` (`id`, `sender`, `receiver`, `msg_type`, `content`, `audio_data`, `audio_duration`, `created_at`, `timestamp_ms`) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
                ps.setString(1, id);
                ps.setString(2, sender);
                ps.setString(3, receiver);
                ps.setString(4, msgType);
                ps.setString(5, content);
                if (audioData != null) {
                    ps.setBytes(6, audioData);
                } else {
                    ps.setNull(6, Types.BLOB);
                }
                ps.setInt(7, audioDuration);
                ps.setString(8, createdAt);
                ps.setLong(9, timestampMs);
                ps.executeUpdate();
                ps.close();
                conn.close();
                return;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        StoredChatMessage memMsg = new StoredChatMessage(sender, receiver, msgType, content, audioData, audioDuration, createdAt);
        memMsg.setId(id);
        memoryChatMessages.add(memMsg);
    }

    public static synchronized List<StoredChatMessage> getChatHistory(String userA, String userB) {
        List<StoredChatMessage> list = new ArrayList<>();
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement(
                        "SELECT `id`, `sender`, `receiver`, `msg_type`, `content`, `audio_data`, `audio_duration`, `created_at` " +
                                "FROM `chat_messages` " +
                                "WHERE (`sender` = ? AND `receiver` = ? AND `deleted_by_sender` = FALSE) " +
                                "   OR (`sender` = ? AND `receiver` = ? AND `deleted_by_receiver` = FALSE) " +
                                "ORDER BY `timestamp_ms` ASC");
                ps.setString(1, userA);
                ps.setString(2, userB);
                ps.setString(3, userB);
                ps.setString(4, userA);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    StoredChatMessage scm = new StoredChatMessage(
                            rs.getString("sender"),
                            rs.getString("receiver"),
                            rs.getString("msg_type"),
                            rs.getString("content"),
                            rs.getBytes("audio_data"),
                            rs.getInt("audio_duration"),
                            rs.getString("created_at")
                    );
                    scm.setId(rs.getString("id"));
                    list.add(scm);
                }
                rs.close();
                ps.close();
                conn.close();
                return list;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (StoredChatMessage m : memoryChatMessages) {
            boolean sentByViewer = m.getSender().equalsIgnoreCase(userA) && m.getReceiver().equalsIgnoreCase(userB) && !m.isDeletedBySender();
            boolean receivedByViewer = m.getSender().equalsIgnoreCase(userB) && m.getReceiver().equalsIgnoreCase(userA) && !m.isDeletedByReceiver();
            if (sentByViewer || receivedByViewer) {
                list.add(m);
            }
        }
        return list;
    }

    public static synchronized void deleteChatHistory(String viewer, String targetUser) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps1 = conn.prepareStatement(
                        "UPDATE `chat_messages` SET `deleted_by_sender` = TRUE WHERE `sender` = ? AND `receiver` = ?");
                ps1.setString(1, viewer);
                ps1.setString(2, targetUser);
                ps1.executeUpdate();
                ps1.close();

                PreparedStatement ps2 = conn.prepareStatement(
                        "UPDATE `chat_messages` SET `deleted_by_receiver` = TRUE WHERE `sender` = ? AND `receiver` = ?");
                ps2.setString(1, targetUser);
                ps2.setString(2, viewer);
                ps2.executeUpdate();
                ps2.close();

                PreparedStatement psClean = conn.prepareStatement(
                        "DELETE FROM `chat_messages` WHERE `deleted_by_sender` = TRUE AND `deleted_by_receiver` = TRUE");
                psClean.executeUpdate();
                psClean.close();

                conn.close();
                return;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (StoredChatMessage m : memoryChatMessages) {
            if (m.getSender().equalsIgnoreCase(viewer) && m.getReceiver().equalsIgnoreCase(targetUser)) {
                m.setDeletedBySender(true);
            } else if (m.getSender().equalsIgnoreCase(targetUser) && m.getReceiver().equalsIgnoreCase(viewer)) {
                m.setDeletedByReceiver(true);
            }
        }
        memoryChatMessages.removeIf(m -> m.isDeletedBySender() && m.isDeletedByReceiver());
    }

    /**
     * Lấy tất cả bạn bè đã kết bạn (mutual follow), bao gồm cả người đang Online và Offline.
     */
    public static synchronized List<User> getMutualFriends(String username) {
        List<User> friends = new ArrayList<>();
        Connection conn = getConnection();
        if (conn != null) {
            try {
                String sql = "SELECT u.`username`, u.`ip_address`, u.`peer_port` " +
                        "FROM `users` u " +
                        "INNER JOIN `follows` f1 ON f1.`follower` = ? AND f1.`following` = u.`username` " +
                        "INNER JOIN `follows` f2 ON f2.`follower` = u.`username` AND f2.`following` = ? " +
                        "ORDER BY u.`username` ASC";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                ps.setString(2, username);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    String friendName = rs.getString("username");
                    ClientHandler onlineHandler = Server.onlineClients.get(friendName);
                    if (onlineHandler != null && onlineHandler.getCurrentUser() != null) {
                        friends.add(onlineHandler.getCurrentUser());
                    } else {
                        // Đánh dấu peerPort = -1 để Client nhận biết user này đang Offline
                        friends.add(new User(friendName, rs.getString("ip_address"), -1));
                    }
                }
                rs.close();
                ps.close();
                conn.close();
                return friends;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (String u : memoryProfiles.keySet()) {
            if (!u.equals(username) && isMutualFriend(username, u)) {
                ClientHandler onlineHandler = Server.onlineClients.get(u);
                if (onlineHandler != null && onlineHandler.getCurrentUser() != null) {
                    friends.add(onlineHandler.getCurrentUser());
                } else {
                    friends.add(new User(u, "127.0.0.1", -1));
                }
            }
        }
        return friends;
    }

    // =========================================================
    // CÁC THAO TÁC NGHIỆP VỤ KHÁC
    // =========================================================

    public static synchronized void upsertUser(String username, String ip, int peerPort) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("INSERT INTO `users` (`username`, `ip_address`, `peer_port`) " +
                        "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE `ip_address` = VALUES(`ip_address`), `peer_port` = VALUES(`peer_port`)");
                ps.setString(1, username);
                ps.setString(2, ip);
                ps.setInt(3, peerPort);
                ps.executeUpdate();
                ps.close();

                PreparedStatement psProfile = conn.prepareStatement("INSERT IGNORE INTO `user_profiles` (`username`, `full_name`, `it_level`, `bio`, `tech_stack`, `github_url`) " +
                        "VALUES (?, ?, 'Junior Developer', 'Lập trình viên đam mê công nghệ tại IT World.', 'Java, MySQL, Git', ?)");
                psProfile.setString(1, username);
                psProfile.setString(2, username);
                psProfile.setString(3, "https://github.com/" + username);
                psProfile.executeUpdate();
                psProfile.close();

                conn.close();
                return;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        memoryProfiles.computeIfAbsent(username, k -> new UserProfile(username));
    }

    public static synchronized UserProfile getUserProfile(String username, String viewerUsername) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT * FROM `user_profiles` WHERE `username` = ?");
                ps.setString(1, username);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    UserProfile p = new UserProfile(username);
                    p.setFullName(rs.getString("full_name"));
                    p.setItLevel(rs.getString("it_level"));
                    p.setBio(rs.getString("bio"));
                    p.setTechStack(rs.getString("tech_stack"));
                    p.setGithubUrl(rs.getString("github_url"));
                    try {
                        p.setAvatarBytes(rs.getBytes("avatar_data"));
                    } catch (SQLException ignored) {}

                    List<UserProfile> followers = fetchFollowUserList(conn,
                            "SELECT up.username, up.full_name, up.it_level, up.avatar_data FROM `follows` f " +
                                    "JOIN `user_profiles` up ON f.follower = up.username WHERE f.following = ?",
                            username, viewerUsername);
                    List<UserProfile> following = fetchFollowUserList(conn,
                            "SELECT up.username, up.full_name, up.it_level, up.avatar_data FROM `follows` f " +
                                    "JOIN `user_profiles` up ON f.following = up.username WHERE f.follower = ?",
                            username, viewerUsername);

                    p.setFollowersList(followers);
                    p.setFollowingList(following);
                    p.setFollowersCount(followers.size());
                    p.setFollowingCount(following.size());

                    boolean isFollowing = queryCount(conn, "SELECT COUNT(*) FROM `follows` WHERE `follower` = ? AND `following` = ?", viewerUsername, username) > 0;
                    boolean isFollowedBy = queryCount(conn, "SELECT COUNT(*) FROM `follows` WHERE `follower` = ? AND `following` = ?", username, viewerUsername) > 0;
                    p.setFollowing(isFollowing);
                    p.setFollowedBy(isFollowedBy);
                    p.setFriend(isFollowing && isFollowedBy);

                    rs.close();
                    ps.close();
                    conn.close();

                    List<Post> allFeed = getFeed(viewerUsername, false);
                    List<Post> ownPosts = new ArrayList<>();
                    for (Post post : allFeed) {
                        if (username.equalsIgnoreCase(post.getAuthor())) {
                            ownPosts.add(post);
                        }
                    }
                    p.setUserPosts(ownPosts);
                    p.setPostsCount(ownPosts.size());
                    return p;
                }
                rs.close();
                ps.close();
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        UserProfile p = memoryProfiles.getOrDefault(username, new UserProfile(username));
        List<UserProfile> followers = new ArrayList<>();
        List<UserProfile> following = new ArrayList<>();
        for (String f : memoryFollows) {
            String[] parts = f.split(":");
            if (parts.length == 2) {
                if (parts[1].equalsIgnoreCase(username)) {
                    UserProfile item = new UserProfile(parts[0]);
                    UserProfile src = memoryProfiles.get(parts[0]);
                    if (src != null) {
                        item.setFullName(src.getFullName());
                        item.setItLevel(src.getItLevel());
                        item.setAvatarBytes(src.getAvatarBytes());
                    }
                    item.setFollowing(memoryFollows.contains(viewerUsername + ":" + parts[0]));
                    followers.add(item);
                }
                if (parts[0].equalsIgnoreCase(username)) {
                    UserProfile item = new UserProfile(parts[1]);
                    UserProfile src = memoryProfiles.get(parts[1]);
                    if (src != null) {
                        item.setFullName(src.getFullName());
                        item.setItLevel(src.getItLevel());
                        item.setAvatarBytes(src.getAvatarBytes());
                    }
                    item.setFollowing(memoryFollows.contains(viewerUsername + ":" + parts[1]));
                    following.add(item);
                }
            }
        }
        p.setFollowersList(followers);
        p.setFollowingList(following);
        p.setFollowersCount(followers.size());
        p.setFollowingCount(following.size());

        List<Post> ownPosts = new ArrayList<>();
        for (Post post : memoryPosts) {
            if (post.getAuthor().equalsIgnoreCase(username)) {
                post.setLikedByMe(memoryLikes.contains(post.getId() + ":" + viewerUsername));
                ownPosts.add(post);
            }
        }
        p.setUserPosts(ownPosts);
        p.setPostsCount(ownPosts.size());

        boolean isViewerFollowing = memoryFollows.contains(viewerUsername + ":" + username);
        boolean isViewerFollowedBy = memoryFollows.contains(username + ":" + viewerUsername);
        p.setFollowing(isViewerFollowing);
        p.setFollowedBy(isViewerFollowedBy);
        p.setFriend(isViewerFollowing && isViewerFollowedBy);
        return p;
    }

    private static List<UserProfile> fetchFollowUserList(Connection conn, String sql, String targetUser, String viewerUsername) throws SQLException {
        List<UserProfile> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, targetUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String u = rs.getString("username");
                    UserProfile item = new UserProfile(u);
                    item.setFullName(rs.getString("full_name"));
                    item.setItLevel(rs.getString("it_level"));
                    try {
                        item.setAvatarBytes(rs.getBytes("avatar_data"));
                    } catch (SQLException ignored) {}
                    boolean isFollowing = queryCount(conn, "SELECT COUNT(*) FROM `follows` WHERE `follower` = ? AND `following` = ?", viewerUsername, u) > 0;
                    item.setFollowing(isFollowing);
                    list.add(item);
                }
            }
        }
        return list;
    }

    public static synchronized boolean updateUserProfile(UserProfile profile) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("UPDATE `user_profiles` SET " +
                        "`full_name` = ?, `it_level` = ?, `bio` = ?, `tech_stack` = ?, `github_url` = ?, `avatar_data` = ? WHERE `username` = ?");
                ps.setString(1, profile.getFullName());
                ps.setString(2, profile.getItLevel());
                ps.setString(3, profile.getBio());
                ps.setString(4, profile.getTechStack());
                ps.setString(5, profile.getGithubUrl());
                if (profile.getAvatarBytes() != null && profile.getAvatarBytes().length > 0) {
                    ps.setBytes(6, profile.getAvatarBytes());
                } else {
                    ps.setNull(6, Types.BLOB);
                }
                ps.setString(7, profile.getUsername());
                int rows = ps.executeUpdate();
                ps.close();
                conn.close();
                return rows > 0;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        memoryProfiles.put(profile.getUsername(), profile);
        return true;
    }

    public static synchronized List<Post> getFeed(String viewerUsername, boolean followingOnly) {
        List<Post> result = new ArrayList<>();
        Connection conn = getConnection();
        if (conn != null) {
            try {
                String sql = "SELECT p.*, up.it_level as author_level FROM `posts` p " +
                        "LEFT JOIN `user_profiles` up ON p.author = up.username ";
                if (followingOnly) {
                    sql += "JOIN `follows` f ON p.author = f.following AND f.follower = ? ";
                }
                sql += "ORDER BY p.created_at DESC";

                PreparedStatement ps = conn.prepareStatement(sql);
                if (followingOnly) {
                    ps.setString(1, viewerUsername);
                }
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    String postId = rs.getString("id");
                    Post p = new Post(
                            postId,
                            rs.getString("author"),
                            rs.getString("title"),
                            rs.getString("content"),
                            rs.getString("code_snippet"),
                            rs.getString("code_language"),
                            rs.getString("tags")
                    );
                    p.setAuthorLevel(rs.getString("author_level"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        p.setCreatedAt(new java.text.SimpleDateFormat("HH:mm dd/MM/yyyy").format(ts));
                    }

                    p.setLikesCount(queryCount(conn, "SELECT COUNT(*) FROM `post_likes` WHERE `post_id` = ?", postId));
                    p.setLikedByMe(queryCount(conn, "SELECT COUNT(*) FROM `post_likes` WHERE `post_id` = ? AND `username` = ?", postId, viewerUsername) > 0);

                    PreparedStatement psCmt = conn.prepareStatement("SELECT * FROM `comments` WHERE `post_id` = ? ORDER BY `created_at` ASC");
                    psCmt.setString(1, postId);
                    ResultSet rsCmt = psCmt.executeQuery();
                    while (rsCmt.next()) {
                        Comment c = new Comment(
                                rsCmt.getString("id"),
                                rsCmt.getString("post_id"),
                                rsCmt.getString("author"),
                                rsCmt.getString("content")
                        );
                        Timestamp cts = rsCmt.getTimestamp("created_at");
                        if (cts != null) {
                            c.setCreatedAt(new java.text.SimpleDateFormat("HH:mm dd/MM").format(cts));
                        }
                        p.getComments().add(c);
                    }
                    rsCmt.close();
                    psCmt.close();

                    result.add(p);
                }
                rs.close();
                ps.close();
                conn.close();
                return result;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (Post p : memoryPosts) {
            if (followingOnly && !memoryFollows.contains(viewerUsername + ":" + p.getAuthor())) {
                continue;
            }
            p.setLikedByMe(memoryLikes.contains(p.getId() + ":" + viewerUsername));
            result.add(p);
        }
        return result;
    }

    public static synchronized boolean createPost(Post post) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("INSERT INTO `posts` " +
                        "(`id`, `author`, `title`, `content`, `code_snippet`, `code_language`, `tags`, `created_at`) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)");
                ps.setString(1, post.getId());
                ps.setString(2, post.getAuthor());

                String title = (post.getTitle() != null && !post.getTitle().trim().isEmpty())
                        ? post.getTitle().trim()
                        : "Chia sẻ kỹ thuật " + (post.getCodeLanguage() != null ? post.getCodeLanguage() : "IT World");
                String content = (post.getContent() != null && !post.getContent().trim().isEmpty())
                        ? post.getContent().trim()
                        : "Xem đoạn mã chia sẻ đính kèm bên dưới.";

                ps.setString(3, title);
                ps.setString(4, content);
                ps.setString(5, post.getCodeSnippet());
                ps.setString(6, post.getCodeLanguage());
                ps.setString(7, post.getTags());
                int rows = ps.executeUpdate();
                ps.close();
                conn.close();
                return rows > 0;
            } catch (SQLException e) {
                System.err.println("⚠️ Lỗi chèn bài viết vào MySQL: " + e.getMessage());
                e.printStackTrace();
            }
        }

        memoryPosts.add(0, post);
        return true;
    }

    public static synchronized boolean toggleLikePost(String postId, String username) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                boolean currentlyLiked = queryCount(conn, "SELECT COUNT(*) FROM `post_likes` WHERE `post_id` = ? AND `username` = ?", postId, username) > 0;
                if (currentlyLiked) {
                    PreparedStatement del = conn.prepareStatement("DELETE FROM `post_likes` WHERE `post_id` = ? AND `username` = ?");
                    del.setString(1, postId);
                    del.setString(2, username);
                    del.executeUpdate();
                    del.close();
                    conn.close();
                    return false;
                } else {
                    PreparedStatement ins = conn.prepareStatement("INSERT INTO `post_likes` (`post_id`, `username`) VALUES (?, ?)");
                    ins.setString(1, postId);
                    ins.setString(2, username);
                    ins.executeUpdate();
                    ins.close();
                    conn.close();
                    return true;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        String key = postId + ":" + username;
        if (memoryLikes.contains(key)) {
            memoryLikes.remove(key);
            for (Post p : memoryPosts) {
                if (p.getId().equals(postId)) p.setLikesCount(Math.max(0, p.getLikesCount() - 1));
            }
            return false;
        } else {
            memoryLikes.add(key);
            for (Post p : memoryPosts) {
                if (p.getId().equals(postId)) p.setLikesCount(p.getLikesCount() + 1);
            }
            return true;
        }
    }

    public static synchronized boolean addComment(Comment comment) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("INSERT INTO `comments` (`id`, `post_id`, `author`, `content`, `created_at`) " +
                        "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)");
                ps.setString(1, comment.getId());
                ps.setString(2, comment.getPostId());
                ps.setString(3, comment.getAuthor());
                ps.setString(4, comment.getContent());
                int rows = ps.executeUpdate();
                ps.close();
                conn.close();
                return rows > 0;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (Post p : memoryPosts) {
            if (p.getId().equals(comment.getPostId())) {
                p.getComments().add(comment);
                break;
            }
        }
        return true;
    }

    public static synchronized boolean toggleFollow(String follower, String following) {
        Connection conn = getConnection();
        if (conn != null) {
            try {
                boolean currentlyFollowing = queryCount(conn, "SELECT COUNT(*) FROM `follows` WHERE `follower` = ? AND `following` = ?", follower, following) > 0;
                if (currentlyFollowing) {
                    PreparedStatement del = conn.prepareStatement("DELETE FROM `follows` WHERE `follower` = ? AND `following` = ?");
                    del.setString(1, follower);
                    del.setString(2, following);
                    del.executeUpdate();
                    del.close();
                    conn.close();
                    return false;
                } else {
                    PreparedStatement ins = conn.prepareStatement("INSERT INTO `follows` (`follower`, `following`) VALUES (?, ?)");
                    ins.setString(1, follower);
                    ins.setString(2, following);
                    ins.executeUpdate();
                    ins.close();
                    conn.close();
                    return true;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        String key = follower + ":" + following;
        if (memoryFollows.contains(key)) {
            memoryFollows.remove(key);
            return false;
        } else {
            memoryFollows.add(key);
            return true;
        }
    }

    public static synchronized boolean isMutualFriend(String userA, String userB) {
        if (userA == null || userB == null || userA.equals(userB)) {
            return false;
        }
        Connection conn = getConnection();
        if (conn != null) {
            try {
                int count = queryCount(conn,
                        "SELECT COUNT(*) FROM `follows` " +
                                "WHERE (`follower` = ? AND `following` = ?) " +
                                "   OR (`follower` = ? AND `following` = ?)",
                        userA, userB, userB, userA);
                conn.close();
                return count == 2;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return memoryFollows.contains(userA + ":" + userB)
                && memoryFollows.contains(userB + ":" + userA);
    }

    public static synchronized List<UserProfile> getDevList(String viewerUsername) {
        List<UserProfile> list = new ArrayList<>();
        Connection conn = getConnection();
        if (conn != null) {
            try {
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT `username` FROM `user_profiles` ORDER BY `full_name` ASC");
                List<String> usernames = new ArrayList<>();
                while (rs.next()) {
                    usernames.add(rs.getString("username"));
                }
                rs.close();
                stmt.close();
                conn.close();

                for (String u : usernames) {
                    list.add(getUserProfile(u, viewerUsername));
                }
                return list;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (String u : memoryProfiles.keySet()) {
            list.add(getUserProfile(u, viewerUsername));
        }
        return list;
    }

    public static synchronized void saveNotification(Notification notif) {
        if (notif == null) return;
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("INSERT INTO `notifications` " +
                        "(`id`, `recipient`, `actor`, `content`, `target_action`, `is_read`, `created_at_millis`) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)");
                ps.setString(1, notif.getId());
                ps.setString(2, notif.getRecipient());
                ps.setString(3, notif.getActor());
                ps.setString(4, notif.getContent());
                ps.setString(5, notif.getTargetAction());
                ps.setBoolean(6, notif.isRead());
                ps.setLong(7, notif.getCreatedAtMillis());
                ps.executeUpdate();
                ps.close();
                conn.close();
                return;
            } catch (SQLException e) {
                System.err.println("⚠️ Lỗi lưu thông báo vào MySQL: " + e.getMessage());
            }
        }

        memoryNotifications.add(0, notif);
    }

    public static synchronized List<Notification> getNotifications(String recipient) {
        List<Notification> list = new ArrayList<>();
        if (recipient == null || recipient.isEmpty()) return list;

        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT * FROM `notifications` WHERE `recipient` = ? ORDER BY `created_at_millis` DESC LIMIT 50");
                ps.setString(1, recipient);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    list.add(new Notification(
                            rs.getString("id"),
                            rs.getString("recipient"),
                            rs.getString("actor"),
                            rs.getString("content"),
                            rs.getString("target_action"),
                            rs.getBoolean("is_read"),
                            rs.getLong("created_at_millis")
                    ));
                }
                rs.close();
                ps.close();
                conn.close();
                return list;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (Notification n : memoryNotifications) {
            if (recipient.equalsIgnoreCase(n.getRecipient())) {
                list.add(n);
            }
        }
        return list;
    }

    public static synchronized void markAllNotificationsRead(String recipient) {
        if (recipient == null || recipient.isEmpty()) return;
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("UPDATE `notifications` SET `is_read` = TRUE WHERE `recipient` = ? AND `is_read` = FALSE");
                ps.setString(1, recipient);
                ps.executeUpdate();
                ps.close();
                conn.close();
                return;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (Notification n : memoryNotifications) {
            if (recipient.equalsIgnoreCase(n.getRecipient())) {
                n.setRead(true);
            }
        }
    }

    public static synchronized void clearNotifications(String recipient) {
        if (recipient == null || recipient.isEmpty()) return;
        Connection conn = getConnection();
        if (conn != null) {
            try {
                PreparedStatement ps = conn.prepareStatement("DELETE FROM `notifications` WHERE `recipient` = ?");
                ps.setString(1, recipient);
                ps.executeUpdate();
                ps.close();
                conn.close();
                return;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        memoryNotifications.removeIf(n -> recipient.equalsIgnoreCase(n.getRecipient()));
    }

    private static int queryCount(Connection conn, String sql, String... params) {
        try {
            PreparedStatement ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            ResultSet rs = ps.executeQuery();
            int count = 0;
            if (rs.next()) {
                count = rs.getInt(1);
            }
            rs.close();
            ps.close();
            return count;
        } catch (Exception e) {
            return 0;
        }
    }

    public static boolean deleteCommentAndReplies(String postId, String commentId, String requester) {
        if (commentId == null || requester == null) return false;
        try (Connection conn = getConnection()) {
            if (conn != null) {
                String checkSql = "SELECT c.author AS cmt_author, p.author AS post_author " +
                        "FROM comments c JOIN posts p ON c.post_id = p.id WHERE c.id = ?";
                try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                    psCheck.setString(1, commentId);
                    ResultSet rs = psCheck.executeQuery();
                    if (rs.next()) {
                        String cmtAuthor = rs.getString("cmt_author");
                        String postAuthor = rs.getString("post_author");
                        if (!requester.equalsIgnoreCase(cmtAuthor) && !requester.equalsIgnoreCase(postAuthor)) {
                            return false;
                        }
                    }
                }

                String deleteSql = "DELETE FROM comments WHERE id = ? OR (post_id = ? AND content LIKE ?)";
                try (PreparedStatement psDel = conn.prepareStatement(deleteSql)) {
                    psDel.setString(1, commentId);
                    psDel.setString(2, postId);
                    psDel.setString(3, "[reply:" + commentId + "]%");
                    psDel.executeUpdate();
                    return true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }
}