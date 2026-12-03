package server;

import model.Message;
import model.MessageType;
import model.User;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Máy chủ trung tâm IT World
 * Quản lý kết nối Socket, luồng Client, Chat thời gian thực, điều phối P2P và các dịch vụ cộng đồng IT.
 */
public class Server {
    private static final int PORT = 8000;

    // Quản lý danh sách Client đang kết nối: username -> ClientHandler
    public static final ConcurrentHashMap<String, ClientHandler> onlineClients = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("🚀  IT WORLD SERVER ĐANG KHỞI ĐỘNG TẠI PORT " + PORT);
        System.out.println("=================================================");

        // Khởi tạo Database XAMPP MySQL
        DatabaseManager.initDatabase();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("-> Máy chủ đã sẵn sàng ...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("-> [Kết nối mới] Client IP: " + clientSocket.getInetAddress().getHostAddress());

                ClientHandler handler = new ClientHandler(clientSocket);
                handler.start();
            }
        } catch (IOException e) {
            System.err.println("Lỗi Server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void broadcastUserList() {
        for (ClientHandler receiver : onlineClients.values()) {
            if (receiver.getCurrentUser() == null) continue;
            String myUsername = receiver.getCurrentUser().getUsername();

            List<User> friendUsers = new ArrayList<>();
            for (ClientHandler other : onlineClients.values()) {
                if (other.getCurrentUser() == null) continue;
                String otherName = other.getCurrentUser().getUsername();
                if (!otherName.equals(myUsername) && DatabaseManager.isMutualFriend(myUsername, otherName)) {
                    friendUsers.add(other.getCurrentUser());
                }
            }

            Message msg = new Message(MessageType.USER_LIST_RESPONSE, "server", myUsername);
            msg.setPayload(friendUsers);
            receiver.sendMessage(msg);
        }
    }
}
