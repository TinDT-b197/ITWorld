package client.view.main;

import client.config.AppIcons;
import client.config.UITheme.AvatarPanel;
import client.network.ClientNetworkService;
import client.network.PeerService;
import client.presenter.ChatPresenter;
import client.presenter.FeedPresenter;
import client.presenter.LoginPresenter;
import client.presenter.ProfilePresenter;
import client.view.auth.LoginGUI;
import client.view.chat.ChatAreaPanel;
import client.view.feed.FeedPanel;
import client.view.network_ui.DevNetworkPanel;
import client.view.profile.ProfilePanel;
import model.*;

import javax.swing.*;
import java.awt.*;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;

public class ITWorldMainFrame extends JFrame {
    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;
    private final String myUsername;
    private final int myPeerPort;

    // Giao diện
    private NavigationRail navRail;
    private CardLayout cardLayout;
    private JPanel cardsPanel;
    private boolean isSwitchingTab = false;
    private String viewingProfileUsername;

    // Các phân hệ Views
    private FeedPanel feedPanel;
    private DevNetworkPanel devNetworkPanel;
    private NotificationPanel notificationPanel;
    private ProfilePanel profilePanel;
    private SidebarPanel sidebar;
    private ChatAreaPanel chatArea;

    // Các Presenters
    private FeedPresenter feedPresenter;
    private ChatPresenter chatPresenter;
    private ProfilePresenter profilePresenter;

    public ITWorldMainFrame(Socket socket, ObjectOutputStream out, ObjectInputStream in, String username, int peerPort) {
        this.socket = socket;
        this.out = out;
        this.in = in;
        this.myUsername = username;
        this.myPeerPort = peerPort;
        this.viewingProfileUsername = username;

        setTitle("IT World • Cộng đồng Lập trình viên (@" + username + ")");
        setIconImage(AppIcons.getAppLogoImage(64));
        setSize(1100, 720);
        setMinimumSize(new Dimension(950, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initPresenters();
        initUI();
        initP2PFileService();
        initNetworkService();

        // Tải dữ liệu ban đầu
        loadInitialData();
    }

    private void initPresenters() {
        feedPresenter = new FeedPresenter(myUsername, out);
        chatPresenter = new ChatPresenter(myUsername, myPeerPort, out);
        profilePresenter = new ProfilePresenter(myUsername, out);
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());

        // 1. Card Layout Panel (Trung tâm)
        cardLayout = new CardLayout();
        cardsPanel = new JPanel(cardLayout);

        // Tab 1: FEED
        feedPanel = new FeedPanel(
                myUsername,
                feedPresenter::loadFeed,
                feedPresenter::createPost,
                feedPresenter::toggleLike,
                feedPresenter::addComment,
                feedPresenter::deleteComment,
                this::viewUserProfile
        );
        feedPresenter.setView(feedPanel);
        cardsPanel.add(feedPanel, "FEED");

        // Tab 2: CHAT & P2P
        JPanel chatPanel = createChatPanel();
        cardsPanel.add(chatPanel, "CHAT");

        // Tab 3: DEV NETWORK
        devNetworkPanel = new DevNetworkPanel(
                myUsername,
                profilePresenter::loadDevList,
                profilePresenter::toggleFollow,
                this::startDirectChatWith,
                this::viewUserProfile
        );
        cardsPanel.add(devNetworkPanel, "NETWORK");

        // Tab 4: NOTIFICATION
        notificationPanel = new NotificationPanel(
                this::handleNotificationClick,
                () -> {
                    try {
                        ClientNetworkService.clearNotifications(out, myUsername);
                    } catch (Exception ignored) {}
                }
        );
        cardsPanel.add(notificationPanel, "NOTIFICATION");

        // Tab 5: PROFILE
        profilePanel = new ProfilePanel(
                myUsername,
                profilePresenter::updateProfile,
                profilePresenter::toggleFollow,
                username -> {
                    this.viewingProfileUsername = username;
                    profilePresenter.loadProfile(username);
                },
                this::handleLogout
        );
        profilePanel.setPostCallbacks(
                feedPresenter::toggleLike,
                feedPresenter::addComment,
                feedPresenter::deleteComment,
                this::viewUserProfile
        );
        profilePresenter.setViews(profilePanel, devNetworkPanel);
        cardsPanel.add(profilePanel, "PROFILE");

        // 2. Navigation Rail (Bên trái)
        navRail = new NavigationRail(myUsername, this::switchTab);
        root.add(navRail, BorderLayout.WEST);
        root.add(cardsPanel, BorderLayout.CENTER);

        setContentPane(root);
    }

    private JPanel createChatPanel() {
        sidebar = new SidebarPanel(myUsername, myPeerPort, chatPresenter::selectUser);
        chatArea = new ChatAreaPanel(chatPresenter::sendTextMessage, this::onAttachFile, chatPresenter::clearChat);
        chatPresenter.setViews(sidebar, chatArea);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sidebar, chatArea);
        splitPane.setDividerLocation(300);
        splitPane.setDividerSize(1);
        splitPane.setBorder(null);

        JPanel p = new JPanel(new BorderLayout());
        p.add(splitPane, BorderLayout.CENTER);
        return p;
    }

    private void switchTab(String tabId) {
        if (isSwitchingTab) return;
        isSwitchingTab = true;
        try {
            if (cardLayout != null && cardsPanel != null) {
                cardLayout.show(cardsPanel, tabId);
            }
            if ("FEED".equals(tabId)) {
                feedPresenter.loadFeed(false);
            } else if ("CHAT".equals(tabId)) {
                requestFreshUserList();
            } else if ("NETWORK".equals(tabId)) {
                profilePresenter.loadDevList();
            } else if ("NOTIFICATION".equals(tabId)) {
                navRail.clearUnreadNotifications();
                notificationPanel.markAllAsReadLocally();
                try {
                    ClientNetworkService.markNotificationsRead(out, myUsername);
                } catch (Exception ignored) {}
            } else if ("PROFILE".equals(tabId)) {
                this.viewingProfileUsername = myUsername;
                profilePresenter.loadProfile(myUsername);
            }
        } finally {
            isSwitchingTab = false;
        }
    }

    private void requestFreshUserList() {
        try {
            synchronized (out) {
                out.reset();
                out.writeObject(new Message(MessageType.GET_USER_LIST, myUsername, "server"));
                out.flush();
            }
        } catch (Exception ignored) {}
    }

    private void onAttachFile() {
        String receiver = sidebar.getSelectedUser();
        if (receiver == null) return;
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            String filePath = fc.getSelectedFile().getAbsolutePath();
            chatPresenter.attachFile(filePath);
        }
    }

    // =========================================================
    // DỊCH VỤ MẠNG & P2P FILE TRANSFER
    // =========================================================

    private void initP2PFileService() {
        PeerService.startPeerServer(myPeerPort, new PeerService.FileCallback() {
            public void onFileSent(String receiver, String fname, String path) {
                chatPresenter.onFileSentSuccess(receiver, fname, path);
            }

            public void onFileReceived(String sender, String fname, String path) {
                chatPresenter.onFileReceived(sender, fname, path);
            }

            public void onError(String target, String err) {
                chatPresenter.onPeerError(target, err);
            }
        });
    }

    private void initNetworkService() {
        ClientNetworkService.startListening(in, new ClientNetworkService.NetworkCallback() {
            @Override
            public void onTextMessage(String sender, String content) {
                chatPresenter.onTextMessageReceived(sender, content, null);
            }

            @Override
            public void onTextMessage(String sender, String content, String messageId) {
                chatPresenter.onTextMessageReceived(sender, content, messageId);
            }

            @Override
            public void onVoiceMessage(String sender, byte[] wavData, int durationSec) {
                chatPresenter.onVoiceMessageReceived(sender, wavData, durationSec, null);
            }

            @Override
            public void onVoiceMessage(String sender, byte[] wavData, int durationSec, String messageId) {
                chatPresenter.onVoiceMessageReceived(sender, wavData, durationSec, messageId);
            }

            @Override
            public void onChatHistoryReceived(String targetUser, List<StoredChatMessage> history) {
                chatPresenter.onChatHistoryReceived(targetUser, history);
            }

            @Override
            public void onMessageRecalled(String sender, String receiver, String messageId) {
                chatPresenter.onMessageRecalled(sender, receiver, messageId);
            }

            @Override
            public void onUserListUpdated(List<User> users) {
                chatPresenter.onUserListUpdated(users);
            }

            @Override
            public void onGetIpResponse(User target) {
                chatPresenter.onGetIpResponse(target);
            }

            @Override
            public void onChatError(String targetUser, String errorMsg) {
                SwingUtilities.invokeLater(() -> {
                    if (sidebar != null && targetUser != null && targetUser.equals(sidebar.getSelectedUser())) {
                        chatPresenter.onPeerError(targetUser, errorMsg);
                    } else {
                        JOptionPane.showMessageDialog(ITWorldMainFrame.this, errorMsg, "Thông báo", JOptionPane.WARNING_MESSAGE);
                    }
                });
            }

            @Override
            public void onFeedReceived(List<Post> posts) {
                feedPresenter.onFeedReceived(posts);
            }

            @Override
            public void onPostCreated(Post post) {
                feedPresenter.onPostCreated(post);
                if (myUsername.equalsIgnoreCase(viewingProfileUsername)) {
                    profilePresenter.loadProfile(myUsername);
                }
            }

            @Override
            public void onLikeUpdated(String postId, boolean isLiked) {
                feedPresenter.onLikeUpdated(postId, isLiked);
            }

            @Override
            public void onCommentAdded(Comment comment) {
                feedPresenter.onCommentAdded(comment);
            }

            @Override
            public void onProfileReceived(UserProfile profile) {
                if (profile != null) {
                    AvatarPanel.cacheAvatar(profile.getUsername(), profile.getAvatarBytes());
                }
                profilePresenter.onProfileReceived(profile);
                SwingUtilities.invokeLater(() -> {
                    if (navRail != null) navRail.repaint();
                    if (sidebar != null) sidebar.repaint();
                });
            }

            @Override
            public void onProfileUpdated(UserProfile profile) {
                if (profile != null) {
                    AvatarPanel.cacheAvatar(profile.getUsername(), profile.getAvatarBytes());
                }
                profilePresenter.onProfileUpdated(profile);
                profilePresenter.loadProfile(myUsername);
                profilePresenter.loadDevList();
                feedPresenter.loadFeed(false);
                SwingUtilities.invokeLater(() -> {
                    if (navRail != null) navRail.repaint();
                    if (sidebar != null) sidebar.repaint();
                });
            }

            @Override
            public void onFollowUpdated(String targetUser, boolean isFollowing) {
                profilePresenter.loadDevList();
                if (viewingProfileUsername != null) {
                    profilePresenter.loadProfile(viewingProfileUsername);
                }
                requestFreshUserList();
            }

            @Override
            public void onDevListReceived(List<UserProfile> devs) {
                if (devs != null) {
                    for (UserProfile d : devs) {
                        AvatarPanel.cacheAvatar(d.getUsername(), d.getAvatarBytes());
                    }
                }
                profilePresenter.onDevListReceived(devs);
                SwingUtilities.invokeLater(() -> {
                    if (sidebar != null) sidebar.repaint();
                });
            }

            @Override
            public void onNotificationReceived(model.Notification notif) {
                ToastNotification.showToast(
                        ITWorldMainFrame.this,
                        "Thông báo mới từ IT World",
                        notif.getContent(),
                        () -> handleNotificationClick(notif.getTargetAction())
                );
                notificationPanel.addNotification(notif);
                navRail.incrementUnreadNotifications();
                feedPresenter.loadFeed(false);
                if (viewingProfileUsername != null) {
                    profilePresenter.loadProfile(viewingProfileUsername);
                }
            }

            @Override
            public void onNotificationsListReceived(List<model.Notification> notifications) {
                notificationPanel.setNotifications(notifications);
                int unread = 0;
                if (notifications != null) {
                    for (model.Notification n : notifications) {
                        if (!n.isRead()) unread++;
                    }
                }
                navRail.setUnreadNotifications(unread);
            }

            @Override
            public void onCommentDeleted(String postId, String commentId) {
                feedPresenter.onCommentDeleted(postId, commentId);
            }
        });
    }

    private void loadInitialData() {
        feedPresenter.loadFeed(false);
        profilePresenter.loadProfile(myUsername);
        profilePresenter.loadDevList();
        requestFreshUserList();
        try {
            ClientNetworkService.requestNotifications(out, myUsername);
        } catch (Exception ignored) {}
    }

    public void viewUserProfile(String username) {
        this.viewingProfileUsername = username;
        profilePresenter.loadProfile(username);
        isSwitchingTab = true;
        try {
            navRail.selectTab("PROFILE");
            cardLayout.show(cardsPanel, "PROFILE");
        } finally {
            isSwitchingTab = false;
        }
    }

    public void startDirectChatWith(String username) {
        if (!sidebar.selectUser(username)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Bạn chỉ có thể nhắn tin với bạn bè (cả hai theo dõi nhau) đang trực tuyến.\n" +
                            "Hãy kiểm tra trạng thái kết bạn hoặc đợi @" + username + " trực tuyến.",
                    "Không thể mở cuộc trò chuyện",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        isSwitchingTab = true;
        try {
            navRail.selectTab("CHAT");
            cardLayout.show(cardsPanel, "CHAT");
        } finally {
            isSwitchingTab = false;
        }
        chatPresenter.selectUser(username);
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn đăng xuất khỏi tài khoản @" + myUsername + "?",
                "Xác nhận đăng xuất",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            PeerService.stopPeerServer();
            ClientNetworkService.disconnect(socket, in, out);
            this.dispose();

            SwingUtilities.invokeLater(() -> {
                LoginGUI loginGUI = new LoginGUI();
                new LoginPresenter(loginGUI);
                loginGUI.setVisible(true);
            });
        }
    }

    private void handleNotificationClick(String targetAction) {
        if (targetAction == null || targetAction.isEmpty()) return;

        if (targetAction.startsWith("POST:")) {
            String postId = targetAction.substring("POST:".length());
            isSwitchingTab = true;
            try {
                navRail.selectTab("FEED");
                cardLayout.show(cardsPanel, "FEED");
            } finally {
                isSwitchingTab = false;
            }
            feedPanel.scrollToPost(postId);
        } else if (targetAction.startsWith("PROFILE:")) {
            String username = targetAction.substring("PROFILE:".length());
            viewUserProfile(username);
        }
    }
}