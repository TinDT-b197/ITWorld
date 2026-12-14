package client.view.profile;

import client.config.AppIcons;
import client.config.UITheme;
import client.config.UITheme.AvatarPanel;
import client.view.feed.PostCardComponent;
import model.Post;
import model.UserProfile;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Giao diện Trang cá nhân Lập trình viên (Developer Profile)
 * Hiển thị: Avatar thật, Tech Stack, Thống kê & Danh sách Followers/Following, Danh sách Bài viết đã đăng.
 */
public class ProfilePanel extends JPanel {
    private final String loggedInUsername;
    private final Consumer<UserProfile> onUpdateProfile;
    private final Consumer<String> onToggleFollow;
    private final Consumer<String> onRefreshProfile;
    private final Runnable onLogout;

    private Consumer<String> onLikePost;
    private BiConsumer<String, String> onAddComment;
    private BiConsumer<String, String> onDeleteComment;
    private Consumer<String> onOpenUserProfile;

    private UserProfile currentProfile;
    private JScrollPane mainScroll;
    private JPanel contentPanel;
    private JPanel postsSectionPanel;
    private String lastProfileSignature = "";

    public ProfilePanel(String loggedInUsername,
                        Consumer<UserProfile> onUpdateProfile,
                        Consumer<String> onToggleFollow,
                        Consumer<String> onRefreshProfile,
                        Runnable onLogout) {
        this.loggedInUsername = loggedInUsername;
        this.onUpdateProfile = onUpdateProfile;
        this.onToggleFollow = onToggleFollow;
        this.onRefreshProfile = onRefreshProfile;
        this.onLogout = onLogout;
        setLayout(new BorderLayout());
        setBackground(new Color(241, 245, 249));

        initUI();
    }

    public void setPostCallbacks(Consumer<String> onLikePost,
                                 BiConsumer<String, String> onAddComment,
                                 BiConsumer<String, String> onDeleteComment,
                                 Consumer<String> onOpenUserProfile) {
        this.onLikePost = onLikePost;
        this.onAddComment = onAddComment;
        this.onDeleteComment = onDeleteComment;
        this.onOpenUserProfile = onOpenUserProfile;
    }

    private void initUI() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JLabel lblTitle = new JLabel("Trang cá nhân Lập trình viên");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(new Color(15, 23, 42));
        topBar.add(lblTitle, BorderLayout.WEST);

        JButton btnRefresh = new JButton("Tải lại");
        btnRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRefresh.setForeground(new Color(71, 85, 105));
        btnRefresh.setBackground(new Color(241, 245, 249));
        btnRefresh.setBorder(new EmptyBorder(7, 12, 7, 12));
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.addActionListener(e -> {
            if (currentProfile != null && onRefreshProfile != null) {
                lastProfileSignature = ""; // Ép vẽ lại khi người dùng chủ động bấm Tải lại
                onRefreshProfile.accept(currentProfile.getUsername());
            }
        });
        topBar.add(btnRefresh, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);
        contentPanel.setBorder(new EmptyBorder(24, 24, 24, 24));

        mainScroll = new JScrollPane(contentPanel);
        UITheme.configureSmoothScroll(mainScroll);
        mainScroll.setBorder(null);
        mainScroll.setOpaque(false);
        mainScroll.getViewport().setOpaque(false);
        add(mainScroll, BorderLayout.CENTER);
    }

    public void setProfile(UserProfile profile) {
        this.currentProfile = profile;

        if (profile == null) {
            lastProfileSignature = "";
            contentPanel.removeAll();
            contentPanel.revalidate();
            contentPanel.repaint();
            return;
        }

        // Kiểm tra trước khi xóa UI cũ: nếu dữ liệu y hệt đang hiển thị thì giữ nguyên, tránh nháy/giật
        String newSignature = buildProfileSignature(profile);
        if (newSignature.equals(lastProfileSignature)) {
            return;
        }
        lastProfileSignature = newSignature;

        contentPanel.removeAll();
        AvatarPanel.cacheAvatar(profile.getUsername(), profile.getAvatarBytes());
        boolean isMe = profile.getUsername().equalsIgnoreCase(loggedInUsername);

        // 1. Profile Hero Card
        JPanel heroCard = new JPanel(new BorderLayout(24, 0));
        heroCard.setBackground(Color.WHITE);
        heroCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(24, 24, 24, 24)
        ));
        heroCard.setMaximumSize(new Dimension(860, 235));
        heroCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        AvatarPanel avatar = new AvatarPanel(profile.getUsername(), 84, true);
        avatar.setAvatarBytes(profile.getAvatarBytes());
        if (isMe) {
            avatar.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatar.setToolTipText("Nhấn để đổi ảnh đại diện");
            avatar.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openEditDialog();
                }
            });
        }
        heroCard.add(avatar, BorderLayout.WEST);

        JPanel centerInfo = new JPanel();
        centerInfo.setLayout(new BoxLayout(centerInfo, BoxLayout.Y_AXIS));
        centerInfo.setOpaque(false);

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        nameRow.setOpaque(false);

        JLabel lblName = new JLabel(profile.getFullName());
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblName.setForeground(new Color(15, 23, 42));
        nameRow.add(lblName);

        JLabel lblUserTag = new JLabel("@" + profile.getUsername());
        lblUserTag.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblUserTag.setForeground(new Color(100, 116, 139));
        nameRow.add(lblUserTag);

        JLabel lblLevel = new JLabel(" " + profile.getItLevel() + " ") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(238, 242, 255));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(199, 210, 254));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblLevel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblLevel.setForeground(new Color(79, 70, 229));
        lblLevel.setBorder(new EmptyBorder(3, 8, 3, 8));
        nameRow.add(lblLevel);

        centerInfo.add(nameRow);
        centerInfo.add(Box.createVerticalStrut(8));

        JLabel lblBio = new JLabel("<html>" + (profile.getBio().isEmpty() ? "<i>Chưa có phần giới thiệu</i>" : profile.getBio()) + "</html>");
        lblBio.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblBio.setForeground(new Color(71, 85, 105));
        centerInfo.add(lblBio);
        centerInfo.add(Box.createVerticalStrut(12));

        JPanel statsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        statsRow.setOpaque(false);

        statsRow.add(createClickableStatItem(
                String.valueOf(profile.getPostsCount()),
                "Bài viết",
                () -> {
                    if (postsSectionPanel != null) {
                        contentPanel.scrollRectToVisible(postsSectionPanel.getBounds());
                    }
                }
        ));

        statsRow.add(createClickableStatItem(
                String.valueOf(profile.getFollowersCount()),
                "Người theo dõi",
                () -> showFollowListDialog("Người theo dõi @" + profile.getUsername(), profile.getFollowersList())
        ));

        statsRow.add(createClickableStatItem(
                String.valueOf(profile.getFollowingCount()),
                "Đang theo dõi",
                () -> showFollowListDialog("@" + profile.getUsername() + " đang theo dõi", profile.getFollowingList())
        ));

        centerInfo.add(statsRow);
        heroCard.add(centerInfo, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);

        if (isMe) {
            JButton btnEdit = new JButton("Chỉnh sửa hồ sơ");
            btnEdit.setFont(new Font("Segoe UI", Font.BOLD, 13));
            btnEdit.setForeground(Color.WHITE);
            btnEdit.setBackground(new Color(37, 99, 235));
            btnEdit.setBorder(new EmptyBorder(8, 16, 8, 16));
            btnEdit.setFocusPainted(false);
            btnEdit.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnEdit.addActionListener(e -> openEditDialog());

            actionPanel.add(btnEdit);
            actionPanel.add(createStyledLogoutButton());
        } else {
            if (profile.isFriend()) {
                JLabel lblFriend = new JLabel("Bạn bè", AppIcons.getCheckIcon(13, new Color(22, 163, 74)), SwingConstants.LEFT);
                lblFriend.setIconTextGap(5);
                lblFriend.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lblFriend.setForeground(new Color(22, 163, 74));
                lblFriend.setBackground(new Color(240, 253, 244));
                lblFriend.setOpaque(true);
                lblFriend.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(187, 247, 208), 1),
                        new EmptyBorder(6, 10, 6, 10)
                ));
                actionPanel.add(lblFriend);
            } else if (profile.isFollowedBy()) {
                JLabel lblFollowedBy = new JLabel("Đang theo dõi bạn");
                lblFollowedBy.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                lblFollowedBy.setForeground(new Color(100, 116, 139));
                actionPanel.add(lblFollowedBy);
            }

            String followLabel = profile.isFollowing() ? "Đang theo dõi"
                    : (profile.isFollowedBy() ? "+ Follow lại (Kết bạn)" : "+ Theo dõi");
            JButton btnFollow = new JButton(followLabel);
            btnFollow.setFont(new Font("Segoe UI", Font.BOLD, 13));
            btnFollow.setForeground(profile.isFollowing() ? new Color(71, 85, 105) : Color.WHITE);
            btnFollow.setBackground(profile.isFollowing() ? new Color(241, 245, 249)
                    : (profile.isFollowedBy() ? new Color(22, 163, 74) : new Color(37, 99, 235)));
            btnFollow.setBorder(new EmptyBorder(8, 18, 8, 18));
            btnFollow.setFocusPainted(false);
            btnFollow.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnFollow.addActionListener(e -> {
                if (onToggleFollow != null) onToggleFollow.accept(profile.getUsername());
            });
            actionPanel.add(btnFollow);
        }
        heroCard.add(actionPanel, BorderLayout.EAST);

        contentPanel.add(heroCard);
        contentPanel.add(Box.createVerticalStrut(18));

        // 2. Tech Stack & GitHub Section
        JPanel techCard = new JPanel();
        techCard.setLayout(new BoxLayout(techCard, BoxLayout.Y_AXIS));
        techCard.setBackground(Color.WHITE);
        techCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(20, 24, 20, 24)
        ));
        techCard.setMaximumSize(new Dimension(860, 180));
        techCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTechTitle = new JLabel("NĂNG LỰC CÔNG NGHỆ & TECH STACK");
        lblTechTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTechTitle.setForeground(new Color(100, 116, 139));
        techCard.add(lblTechTitle);
        techCard.add(Box.createVerticalStrut(10));

        JPanel tagsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        tagsPanel.setOpaque(false);

        for (String tech : profile.getTechStackList()) {
            JLabel lblTech = new JLabel(tech);
            lblTech.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblTech.setForeground(new Color(30, 41, 59));
            lblTech.setBackground(new Color(241, 245, 249));
            lblTech.setOpaque(true);
            lblTech.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(203, 213, 225), 1),
                    new EmptyBorder(4, 10, 4, 10)
            ));
            tagsPanel.add(lblTech);
        }
        techCard.add(tagsPanel);
        techCard.add(Box.createVerticalStrut(14));

        if (profile.getGithubUrl() != null && !profile.getGithubUrl().isEmpty()) {
            JPanel gitRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            gitRow.setOpaque(false);

            JLabel lblGit = new JLabel("GitHub: " + profile.getGithubUrl());
            lblGit.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lblGit.setForeground(new Color(37, 99, 235));
            gitRow.add(lblGit);

            JButton btnCopyGit = new JButton("Sao chép link");
            btnCopyGit.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            btnCopyGit.setForeground(new Color(100, 116, 139));
            btnCopyGit.setBackground(new Color(241, 245, 249));
            btnCopyGit.setBorder(new EmptyBorder(2, 8, 2, 8));
            btnCopyGit.setFocusPainted(false);
            btnCopyGit.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnCopyGit.addActionListener(e -> {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(profile.getGithubUrl()), null);
                btnCopyGit.setText("Đã chép!");
                Timer t = new Timer(2000, evt -> btnCopyGit.setText("Sao chép link"));
                t.setRepeats(false);
                t.start();
            });
            gitRow.add(btnCopyGit);

            techCard.add(gitRow);
        }

        contentPanel.add(techCard);
        contentPanel.add(Box.createVerticalStrut(22));

        // 3. Khu vực Bài viết đã đăng
        postsSectionPanel = new JPanel();
        postsSectionPanel.setLayout(new BoxLayout(postsSectionPanel, BoxLayout.Y_AXIS));
        postsSectionPanel.setOpaque(false);
        postsSectionPanel.setMaximumSize(new Dimension(860, Integer.MAX_VALUE));
        postsSectionPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel postsHeader = new JPanel(new BorderLayout());
        postsHeader.setOpaque(false);
        postsHeader.setMaximumSize(new Dimension(820, 32));
        postsHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblPostsTitle = new JLabel("BÀI VIẾT ĐÃ ĐĂNG (" + profile.getUserPosts().size() + ")");
        lblPostsTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPostsTitle.setForeground(new Color(71, 85, 105));
        postsHeader.add(lblPostsTitle, BorderLayout.WEST);

        postsSectionPanel.add(postsHeader);
        postsSectionPanel.add(Box.createVerticalStrut(10));

        List<Post> userPosts = profile.getUserPosts();
        if (userPosts == null || userPosts.isEmpty()) {
            JPanel emptyPosts = new JPanel(new FlowLayout(FlowLayout.CENTER));
            emptyPosts.setBackground(Color.WHITE);
            emptyPosts.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                    new EmptyBorder(28, 24, 28, 24)
            ));
            emptyPosts.setMaximumSize(new Dimension(820, 90));
            emptyPosts.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblNone = new JLabel(isMe ? "Bạn chưa đăng bài viết nào. Hãy chia sẻ kiến thức trên Bảng tin!"
                    : "@" + profile.getUsername() + " chưa đăng bài viết nào.");
            lblNone.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lblNone.setForeground(new Color(148, 163, 184));
            emptyPosts.add(lblNone);

            postsSectionPanel.add(emptyPosts);
        } else {
            for (Post post : userPosts) {
                PostCardComponent card = new PostCardComponent(
                        post,
                        loggedInUsername,
                        onLikePost,
                        onAddComment,
                        onDeleteComment,
                        onOpenUserProfile,
                        false,
                        null
                );
                card.setAlignmentX(Component.CENTER_ALIGNMENT);
                postsSectionPanel.add(card);
                postsSectionPanel.add(Box.createVerticalStrut(14));
            }
        }

        contentPanel.add(postsSectionPanel);
        contentPanel.revalidate();
        contentPanel.repaint();

        SwingUtilities.invokeLater(() -> {
            if (mainScroll != null) {
                mainScroll.getVerticalScrollBar().setValue(0);
            }
        });
    }

    private String buildProfileSignature(UserProfile p) {
        int avatarLen = (p.getAvatarBytes() != null) ? p.getAvatarBytes().length : 0;
        int firstAvatarByte = (avatarLen > 0) ? p.getAvatarBytes()[0] : 0;
        StringBuilder postSig = new StringBuilder();
        if (p.getUserPosts() != null) {
            for (Post post : p.getUserPosts()) {
                postSig.append(post.getId())
                        .append(':').append(post.getLikesCount())
                        .append(':').append(post.isLikedByMe())
                        .append(':').append(post.getComments() != null ? post.getComments().size() : 0)
                        .append(';');
            }
        }
        return p.getUsername() + "|" + p.getFullName() + "|" + p.getItLevel() + "|"
                + p.getBio() + "|" + p.getTechStack() + "|" + p.getGithubUrl() + "|"
                + avatarLen + ":" + firstAvatarByte + "|"
                + p.getFollowersCount() + "|" + p.getFollowingCount() + "|"
                + p.isFollowing() + "|" + p.isFollowedBy() + "|" + postSig;
    }

    private JPanel createClickableStatItem(String count, String label, Runnable onClick) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(new Color(248, 250, 252));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(6, 14, 6, 14)
        ));
        p.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblCount = new JLabel(count);
        lblCount.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblCount.setForeground(new Color(37, 99, 235));

        JLabel lblText = new JLabel(label);
        lblText.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblText.setForeground(new Color(71, 85, 105));

        p.add(lblCount);
        p.add(lblText);

        p.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                p.setBackground(new Color(239, 246, 255));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                p.setBackground(new Color(248, 250, 252));
            }
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) onClick.run();
            }
        });
        return p;
    }

    private void showFollowListDialog(String title, List<UserProfile> users) {
        Frame topFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(topFrame, title, true);
        dlg.setSize(440, 480);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(new Color(248, 250, 252));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel lblHeader = new JLabel(title + " (" + (users != null ? users.size() : 0) + ")");
        lblHeader.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblHeader.setForeground(new Color(15, 23, 42));
        root.add(lblHeader, BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);

        if (users == null || users.isEmpty()) {
            JLabel lblEmpty = new JLabel("Danh sách trống.");
            lblEmpty.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lblEmpty.setForeground(new Color(148, 163, 184));
            lblEmpty.setBorder(new EmptyBorder(30, 10, 10, 10));
            listPanel.add(lblEmpty);
        } else {
            for (UserProfile u : users) {
                AvatarPanel.cacheAvatar(u.getUsername(), u.getAvatarBytes());

                JPanel itemRow = new JPanel(new BorderLayout(12, 0));
                itemRow.setBackground(Color.WHITE);
                itemRow.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                        new EmptyBorder(10, 12, 10, 12)
                ));
                itemRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

                AvatarPanel av = new AvatarPanel(u.getUsername(), 40, false);
                av.setAvatarBytes(u.getAvatarBytes());
                itemRow.add(av, BorderLayout.WEST);

                JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
                info.setOpaque(false);
                JLabel lblName = new JLabel(u.getFullName() + " (@" + u.getUsername() + ")");
                lblName.setFont(new Font("Segoe UI", Font.BOLD, 13));
                lblName.setForeground(new Color(15, 23, 42));

                JLabel lblLvl = new JLabel(u.getItLevel());
                lblLvl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                lblLvl.setForeground(new Color(100, 116, 139));

                info.add(lblName);
                info.add(lblLvl);
                itemRow.add(info, BorderLayout.CENTER);

                JButton btnView = new JButton("Xem hồ sơ");
                btnView.setFont(new Font("Segoe UI", Font.BOLD, 11));
                btnView.setForeground(new Color(37, 99, 235));
                btnView.setBackground(new Color(239, 246, 255));
                btnView.setBorder(new EmptyBorder(6, 10, 6, 10));
                btnView.setFocusPainted(false);
                btnView.setCursor(new Cursor(Cursor.HAND_CURSOR));
                btnView.addActionListener(e -> {
                    dlg.dispose();
                    if (onOpenUserProfile != null) {
                        onOpenUserProfile.accept(u.getUsername());
                    } else if (onRefreshProfile != null) {
                        onRefreshProfile.accept(u.getUsername());
                    }
                });
                itemRow.add(btnView, BorderLayout.EAST);

                listPanel.add(itemRow);
                listPanel.add(Box.createVerticalStrut(8));
            }
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        UITheme.configureSmoothScroll(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        root.add(scroll, BorderLayout.CENTER);

        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private void openEditDialog() {
        if (currentProfile == null) return;
        Frame topFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        EditProfileDialog dlg = new EditProfileDialog(topFrame, currentProfile, updated -> {
            if (onUpdateProfile != null) {
                onUpdateProfile.accept(updated);
            }
            lastProfileSignature = ""; // Cập nhật ngay giao diện sau khi lưu chỉnh sửa
            setProfile(updated);
        });
        dlg.setVisible(true);
    }

    private JButton createStyledLogoutButton() {
        JButton btnLogout = new JButton("Đăng xuất") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bgColor = getModel().isPressed() ? new Color(254, 202, 202)
                        : getModel().isRollover() ? new Color(254, 226, 226)
                        : new Color(255, 241, 242);
                Color borderColor = new Color(252, 165, 165);

                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

                AppIcons.drawLogoutIcon(g2, 14, (getHeight() - 18) / 2, 18, new Color(220, 38, 38));
                g2.dispose();

                super.paintComponent(g);
            }
        };

        btnLogout.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnLogout.setForeground(new Color(220, 38, 38));
        btnLogout.setBorder(BorderFactory.createEmptyBorder(8, 36, 8, 16));
        btnLogout.setContentAreaFilled(false);
        btnLogout.setFocusPainted(false);
        btnLogout.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnLogout.addActionListener(e -> {
            if (onLogout != null) onLogout.run();
        });

        return btnLogout;
    }
}