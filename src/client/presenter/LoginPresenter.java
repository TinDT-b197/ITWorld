package client.presenter;

import client.view.auth.LoginGUI;
import model.Message;
import model.MessageType;
import model.User;
import model.UserProfile;

import javax.swing.*;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.util.Enumeration;
import java.util.prefs.Preferences;

/**
 * Tầng Presenter xử lý logic Đăng nhập & Đăng ký tài khoản
 */
public class LoginPresenter {
    private static final int SERVER_PORT = 8000;
    private static final String PREF_SERVER_IP = "ITWORLD_SERVER_IP";

    private LoginGUI view;
    private String serverIp;

    public LoginPresenter() {
        this(null);
    }

    public LoginPresenter(LoginGUI view) {
        this.view = view;
        Preferences prefs = Preferences.userNodeForPackage(LoginPresenter.class);
        this.serverIp = prefs.get(PREF_SERVER_IP, "127.0.0.1");
    }

    public void setView(LoginGUI view) {
        this.view = view;
    }

    public String getServerIp() {
        return serverIp;
    }

    public void setServerIp(String newIp) {
        if (newIp != null && !newIp.trim().isEmpty()) {
            this.serverIp = newIp.trim();
            Preferences.userNodeForPackage(LoginPresenter.class).put(PREF_SERVER_IP, serverIp);
            if (view != null) {
                view.updateServerConfigLabel(serverIp);
            }
        }
    }

    public void handleLogin(String username, String password) {
        if (username.isEmpty()) {
            if (view != null) view.showError("Vui lòng nhập tên đăng nhập!");
            return;
        }

        if (view != null) {
            view.hideAlert();
            view.setLoading(true);
        }

        new Thread(() -> {
            try {
                int myPeerPort = 9000 + (int) (Math.random() * 1000);
                Socket socket = new Socket(serverIp, SERVER_PORT);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

                String myIp = findActualLanIp(socket);

                // Gửi gói tin đăng nhập
                User myUser = new User(username, myIp, myPeerPort);
                Message loginMsg = new Message(MessageType.LOGIN, username, "Server");
                loginMsg.setPassword(password);
                loginMsg.setPayload(myUser);
                out.writeObject(loginMsg);
                out.flush();

                // Đọc phản hồi xác thực từ Server
                Message resp = (Message) in.readObject();
                if (resp != null && resp.getType() == MessageType.LOGIN_RESPONSE) {
                    if (resp.isSuccess()) {
                        SwingUtilities.invokeLater(() -> {
                            if (view != null) {
                                view.onLoginSuccess(socket, out, in, username, myPeerPort);
                            }
                        });
                    } else {
                        try { socket.close(); } catch (Exception ignored) {}
                        SwingUtilities.invokeLater(() -> {
                            if (view != null) {
                                view.setLoading(false);
                                view.showError(resp.getContent());
                            }
                        });
                    }
                } else {
                    try { socket.close(); } catch (Exception ignored) {}
                    SwingUtilities.invokeLater(() -> {
                        if (view != null) {
                            view.setLoading(false);
                            view.showError("Phản hồi không xác định từ máy chủ!");
                        }
                    });
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (view != null) {
                        view.setLoading(false);
                        view.showError("Không thể kết nối đến máy chủ: " + serverIp + " (Hãy chắc chắn Server đã bật!)");
                    }
                });
            }
        }).start();
    }

    public void handleRegister(String username, String fullName, String itLevel, String password, String confirmPassword) {
        if (username.isEmpty()) {
            if (view != null) view.showError("Vui lòng nhập tên tài khoản!");
            return;
        }
        if (password.isEmpty()) {
            if (view != null) view.showError("Vui lòng nhập mật khẩu!");
            return;
        }
        if (!password.equals(confirmPassword)) {
            if (view != null) view.showError("Mật khẩu xác nhận không khớp!");
            return;
        }

        if (view != null) {
            view.hideAlert();
            view.setLoading(true);
        }

        new Thread(() -> {
            try {
                Socket socket = new Socket(serverIp, SERVER_PORT);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

                // Gửi gói tin đăng ký
                UserProfile profile = new UserProfile(username);
                profile.setFullName(fullName.isEmpty() ? username : fullName);
                profile.setItLevel(itLevel);
                profile.setTechStack("Java, MySQL, Git");

                Message regMsg = new Message(MessageType.REGISTER_REQUEST, username, "Server");
                regMsg.setPassword(password);
                regMsg.setPayload(profile);
                out.writeObject(regMsg);
                out.flush();

                // Đọc phản hồi đăng ký từ Server
                Message resp = (Message) in.readObject();
                socket.close();

                SwingUtilities.invokeLater(() -> {
                    if (view != null) {
                        view.setLoading(false);
                        if (resp.isSuccess()) {
                            view.onRegisterSuccess(username, password);
                        } else {
                            view.showError(resp.getContent());
                        }
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (view != null) {
                        view.setLoading(false);
                        view.showError("Không thể kết nối đến máy chủ: " + serverIp);
                    }
                });
            }
        }).start();
    }

    public String findActualLanIp(Socket socket) {
        String myIp = socket.getLocalAddress().getHostAddress();
        if (myIp.equals("127.0.0.1") || myIp.startsWith("127.")) {
            try {
                Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
                while (interfaces.hasMoreElements()) {
                    NetworkInterface iface = interfaces.nextElement();
                    if (iface.isLoopback() || !iface.isUp()) continue;
                    Enumeration<InetAddress> addrs = iface.getInetAddresses();
                    while (addrs.hasMoreElements()) {
                        InetAddress addr = addrs.nextElement();
                        if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                            return addr.getHostAddress();
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return myIp;
    }
}
