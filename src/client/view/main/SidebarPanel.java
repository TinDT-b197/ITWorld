package client.view.main;

import client.config.AppIcons;
import client.config.UITheme;
import client.config.UITheme.AvatarPanel;
import client.config.UITheme.ModernScrollBarUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class SidebarPanel extends JPanel {
    private DefaultListModel<String> listModel = new DefaultListModel<>();
    private List<String> allUsers = new ArrayList<>();
    private Set<String> onlineUsers = new HashSet<>();
    private JList<String> userList;
    private JTextField txtSearch;
    private Map<String, String> lastMessages = new HashMap<>();
    private Map<String, String> lastMessageTimes = new HashMap<>();

    public SidebarPanel(String myUsername, int myPeerPort, Consumer<String> onUserSelected) {
        setLayout(new BorderLayout());
        setBackground(UITheme.BG_SIDEBAR);
        setPreferredSize(new Dimension(310, 0));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UITheme.BORDER));

        // 1. Profile User
        JPanel profile = new JPanel(new BorderLayout(12, 0));
        profile.setBackground(UITheme.BG_SIDEBAR);
        profile.setBorder(new EmptyBorder(16, 16, 14, 16));
        profile.add(new AvatarPanel(myUsername, 44, true), BorderLayout.WEST);

        JPanel myInfo = new JPanel(new GridLayout(2, 1, 0, 2));
        myInfo.setOpaque(false);
        JLabel lblName = new JLabel(myUsername);
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel lblPort = new JLabel("● Online • Cổng: " + myPeerPort);
        lblPort.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblPort.setForeground(UITheme.ONLINE);
        myInfo.add(lblName);
        myInfo.add(lblPort);
        profile.add(myInfo, BorderLayout.CENTER);

        // 2. Search Field
        JPanel searchBox = new JPanel(new BorderLayout(8, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(241, 245, 249));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        searchBox.setOpaque(false);
        searchBox.setBorder(new EmptyBorder(6, 12, 6, 12));
        JComponent searchIcon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                AppIcons.drawInputIcon(g2, "search", 2, getHeight() / 2, new Color(148, 163, 184));
                g2.dispose();
            }
        };
        searchIcon.setPreferredSize(new Dimension(18, 18));
        searchBox.add(searchIcon, BorderLayout.WEST);

        txtSearch = new JTextField();
        txtSearch.setOpaque(false);
        txtSearch.setBorder(null);
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        searchBox.add(txtSearch, BorderLayout.CENTER);

        JPanel searchWrapper = new JPanel(new BorderLayout());
        searchWrapper.setBackground(UITheme.BG_SIDEBAR);
        searchWrapper.setBorder(new EmptyBorder(0, 16, 12, 16));
        searchWrapper.add(searchBox);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(profile, BorderLayout.NORTH);
        top.add(searchWrapper, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // 3. User List (hiển thị chấm xanh khi Online, chấm xám khi Offline)
        userList = new JList<>(listModel);
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setBackground(UITheme.BG_SIDEBAR);
        userList.setCellRenderer(new FriendStatusCellRenderer());
        userList.setFixedCellHeight(68);

        JScrollPane scroll = new JScrollPane(userList);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        add(scroll, BorderLayout.CENTER);

        // Events
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });

        userList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onUserSelected.accept(userList.getSelectedValue());
            }
        });
    }

    public void setOnlineUsers(Set<String> onlineUsers) {
        this.onlineUsers = (onlineUsers != null) ? onlineUsers : new HashSet<>();
        userList.repaint();
    }

    public void setUsers(List<String> users) {
        this.allUsers = new ArrayList<>(users);
        filter();
    }

    public void updateSnippet(String user, String snippet, String time) {
        lastMessages.put(user, snippet);
        lastMessageTimes.put(user, time);
        userList.repaint();
    }

    public void clearUserHistory(String user) {
        lastMessages.remove(user);
        lastMessageTimes.remove(user);
        userList.repaint();
    }

    private void filter() {
        String q = txtSearch.getText().trim().toLowerCase();
        String curr = userList.getSelectedValue();
        listModel.clear();
        for (String u : allUsers) {
            if (q.isEmpty() || u.toLowerCase().contains(q)) listModel.addElement(u);
        }
        if (curr != null && listModel.contains(curr)) userList.setSelectedValue(curr, true);
    }

    public boolean selectUser(String username) {
        if (username != null && allUsers.contains(username)) {
            if (!listModel.contains(username)) {
                txtSearch.setText("");
                filter();
            }
            userList.setSelectedValue(username, true);
            return true;
        }
        return false;
    }

    public String getSelectedUser() { return userList.getSelectedValue(); }

    /**
     * Renderer vẽ từng item bạn bè với chấm trạng thái:
     * - Xanh lá (UITheme.ONLINE) khi đang online
     * - Xám (#9CA3AF) khi chưa online
     */
    private class FriendStatusCellRenderer implements ListCellRenderer<String> {
        private final JPanel cell;
        private final AvatarPanel avatar;
        private final JLabel lblUser;
        private final JLabel lblTime;
        private final JLabel lblSnippet;
        private boolean selected;
        private boolean online;

        FriendStatusCellRenderer() {
            cell = new JPanel(new BorderLayout(12, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    if (selected) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(239, 246, 255));
                        g2.fillRoundRect(8, 3, getWidth() - 16, getHeight() - 6, 12, 12);
                        g2.dispose();
                    }
                }
            };
            cell.setOpaque(false);
            cell.setBorder(new EmptyBorder(10, 16, 10, 16));

            JPanel avatarWrapper = new JPanel(null) {
                @Override
                protected void paintChildren(Graphics g) {
                    super.paintChildren(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int dotSize = 11;
                    int x = getWidth() - dotSize - 1;
                    int y = getHeight() - dotSize - 1;

                    g2.setColor(selected ? new Color(239, 246, 255) : UITheme.BG_SIDEBAR);
                    g2.fillOval(x - 2, y - 2, dotSize + 4, dotSize + 4);

                    g2.setColor(online ? UITheme.ONLINE : new Color(156, 163, 175));
                    g2.fillOval(x, y, dotSize, dotSize);
                    g2.dispose();
                }
            };
            avatarWrapper.setOpaque(false);
            avatarWrapper.setPreferredSize(new Dimension(44, 44));

            avatar = new AvatarPanel("", 44, false);
            avatar.setBounds(0, 0, 44, 44);
            avatarWrapper.add(avatar);

            JPanel center = new JPanel(new GridLayout(2, 1, 0, 3));
            center.setOpaque(false);

            JPanel topRow = new JPanel(new BorderLayout());
            topRow.setOpaque(false);

            lblUser = new JLabel();
            lblUser.setFont(new Font("Segoe UI", Font.BOLD, 14));
            lblUser.setForeground(UITheme.TEXT_MAIN);

            lblTime = new JLabel();
            lblTime.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblTime.setForeground(UITheme.TEXT_MUTED);

            topRow.add(lblUser, BorderLayout.WEST);
            topRow.add(lblTime, BorderLayout.EAST);

            lblSnippet = new JLabel();
            lblSnippet.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lblSnippet.setForeground(UITheme.TEXT_MUTED);

            center.add(topRow);
            center.add(lblSnippet);

            cell.add(avatarWrapper, BorderLayout.WEST);
            cell.add(center, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String username,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            this.selected = isSelected;
            this.online = onlineUsers.contains(username);

            avatar.setUserName(username);
            lblUser.setText(username);
            lblTime.setText(lastMessageTimes.getOrDefault(username, ""));

            String snippet = lastMessages.get(username);
            if (snippet == null || snippet.isEmpty()) {
                snippet = this.online ? "Đang trực tuyến" : "Ngoại tuyến";
            }
            lblSnippet.setText(snippet);

            return cell;
        }
    }
}