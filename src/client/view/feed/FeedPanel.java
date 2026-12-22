package client.view.feed;

import client.config.AppIcons;
import client.config.UITheme;
import model.Comment;
import model.Post;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class FeedPanel extends JPanel {
    private final String currentUsername;
    private final Consumer<Boolean> onRefreshFeed;
    private final Consumer<Post> onCreatePost;
    private final Consumer<String> onLikeClicked;
    private final BiConsumer<String, String> onAddComment;
    private final BiConsumer<String, String> onDeleteComment;
    private final Consumer<String> onAuthorClicked;

    private JPanel postsListPanel;
    private JScrollPane scrollPane;
    private JButton btnFilterAll;
    private JButton btnFilterFollowing;
    private JTextField txtSearch;
    private JButton btnClearSearch;

    private boolean isFollowingFilter = false;
    private List<Post> allLoadedPosts = new ArrayList<>();
    private final Map<String, PostCardComponent> postCardMap = new HashMap<>();
    private final Set<String> expandedCommentPostIds = new HashSet<>();
    private String pendingScrollPostId = null;
    private boolean shouldResetScroll = true;
    private Timer searchDebounceTimer;

    public FeedPanel(String currentUsername,
                     Consumer<Boolean> onRefreshFeed,
                     Consumer<Post> onCreatePost,
                     Consumer<String> onLikeClicked,
                     BiConsumer<String, String> onAddComment,
                     BiConsumer<String, String> onDeleteComment,
                     Consumer<String> onAuthorClicked) {
        this.currentUsername = currentUsername;
        this.onRefreshFeed = onRefreshFeed;
        this.onCreatePost = onCreatePost;
        this.onLikeClicked = onLikeClicked;
        this.onAddComment = onAddComment;
        this.onDeleteComment = onDeleteComment;
        this.onAuthorClicked = onAuthorClicked;

        setLayout(new BorderLayout());
        setBackground(new Color(241, 245, 249));

        initUI();
    }

    private void initUI() {
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel lblTitle = new JLabel("Bảng tin Công nghệ");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(new Color(15, 23, 42));

        JLabel lblSub = new JLabel("Khám phá các chia sẻ kỹ thuật, kiến trúc và mã nguồn mới nhất");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(100, 116, 139));

        titlePanel.add(lblTitle);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(lblSub);
        topBar.add(titlePanel, BorderLayout.WEST);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setOpaque(false);

        // Ô tìm kiếm bài viết bo góc
        actionsPanel.add(createSearchBox());

        btnFilterAll = createFilterButton("Tất cả", true);
        btnFilterFollowing = createFilterButton("Đang theo dõi", false);

        btnFilterAll.addActionListener(e -> setFilter(false));
        btnFilterFollowing.addActionListener(e -> setFilter(true));

        actionsPanel.add(btnFilterAll);
        actionsPanel.add(btnFilterFollowing);

        JButton btnRefresh = new JButton("Làm mới");
        btnRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRefresh.setForeground(new Color(71, 85, 105));
        btnRefresh.setBackground(new Color(241, 245, 249));
        btnRefresh.setBorder(new EmptyBorder(7, 11, 7, 11));
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.addActionListener(e -> {
            shouldResetScroll = true;
            if (onRefreshFeed != null) onRefreshFeed.accept(isFollowingFilter);
        });
        actionsPanel.add(btnRefresh);

        JButton btnCreate = new JButton("+ Đăng bài");
        btnCreate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCreate.setForeground(Color.WHITE);
        btnCreate.setBackground(new Color(37, 99, 235));
        btnCreate.setBorder(new EmptyBorder(7, 14, 7, 14));
        btnCreate.setFocusPainted(false);
        btnCreate.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCreate.addActionListener(e -> openCreatePostDialog());
        actionsPanel.add(btnCreate);

        topBar.add(actionsPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        postsListPanel = new JPanel();
        postsListPanel.setLayout(new BoxLayout(postsListPanel, BoxLayout.Y_AXIS));
        postsListPanel.setOpaque(false);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.setBorder(new EmptyBorder(20, 24, 20, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.weighty = 1.0;
        centerWrapper.add(postsListPanel, gbc);

        scrollPane = new JScrollPane(centerWrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        UITheme.configureSmoothScroll(scrollPane);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createSearchBox() {
        JPanel searchWrap = new JPanel(new BorderLayout(4, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(new Color(203, 213, 225));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        searchWrap.setOpaque(false);
        searchWrap.setPreferredSize(new Dimension(210, 32));
        searchWrap.setBorder(new EmptyBorder(2, 8, 2, 6));

        // Icon kính lúp vẽ vector
        JComponent searchIcon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(148, 163, 184));
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(3, 5, 10, 10);
                g2.drawLine(12, 14, 16, 18);
                g2.dispose();
            }
        };
        searchIcon.setPreferredSize(new Dimension(18, 24));
        searchWrap.add(searchIcon, BorderLayout.WEST);

        txtSearch = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(new Color(148, 163, 184));
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString("Tìm bài viết, #tag...", getInsets().left, y);
                    g2.dispose();
                }
            }
        };
        txtSearch.setOpaque(false);
        txtSearch.setBorder(new EmptyBorder(2, 2, 2, 2));
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtSearch.setForeground(new Color(15, 23, 42));

        btnClearSearch = new JButton("×");
        btnClearSearch.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnClearSearch.setForeground(new Color(148, 163, 184));
        btnClearSearch.setContentAreaFilled(false);
        btnClearSearch.setBorderPainted(false);
        btnClearSearch.setFocusPainted(false);
        btnClearSearch.setMargin(new Insets(0, 2, 0, 2));
        btnClearSearch.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClearSearch.setVisible(false);
        btnClearSearch.addActionListener(e -> {
            txtSearch.setText("");
            txtSearch.requestFocus();
        });

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override
            public void removeUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override
            public void changedUpdate(DocumentEvent e) { onSearchChanged(); }
        });

        searchWrap.add(txtSearch, BorderLayout.CENTER);
        searchWrap.add(btnClearSearch, BorderLayout.EAST);
        return searchWrap;
    }

    private void onSearchChanged() {
        String query = txtSearch.getText().trim();
        btnClearSearch.setVisible(!query.isEmpty());
        shouldResetScroll = true;
        if (searchDebounceTimer == null) {
            searchDebounceTimer = new Timer(220, e -> renderFilteredPosts());
            searchDebounceTimer.setRepeats(false);
        }
        searchDebounceTimer.restart();
    }

    private JButton createFilterButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 12));
        btn.setForeground(active ? new Color(37, 99, 235) : new Color(100, 116, 139));
        btn.setBackground(active ? new Color(239, 246, 255) : Color.WHITE);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(active ? new Color(191, 219, 254) : new Color(226, 232, 240), 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void setFilter(boolean followingOnly) {
        this.isFollowingFilter = followingOnly;
        this.shouldResetScroll = true;

        btnFilterAll.setFont(new Font("Segoe UI", !followingOnly ? Font.BOLD : Font.PLAIN, 12));
        btnFilterAll.setForeground(!followingOnly ? new Color(37, 99, 235) : new Color(100, 116, 139));
        btnFilterAll.setBackground(!followingOnly ? new Color(239, 246, 255) : Color.WHITE);

        btnFilterFollowing.setFont(new Font("Segoe UI", followingOnly ? Font.BOLD : Font.PLAIN, 12));
        btnFilterFollowing.setForeground(followingOnly ? new Color(37, 99, 235) : new Color(100, 116, 139));
        btnFilterFollowing.setBackground(followingOnly ? new Color(239, 246, 255) : Color.WHITE);

        if (onRefreshFeed != null) {
            onRefreshFeed.accept(isFollowingFilter);
        }
    }

    public void setPosts(List<Post> posts) {
        this.allLoadedPosts = (posts != null) ? new ArrayList<>(posts) : new ArrayList<>();
        renderFilteredPosts();
    }

    private void renderFilteredPosts() {
        final int savedScrollValue = (scrollPane != null) ? scrollPane.getVerticalScrollBar().getValue() : 0;
        String keyword = (txtSearch != null) ? txtSearch.getText().trim().toLowerCase() : "";

        List<Post> filtered = new ArrayList<>();
        for (Post p : allLoadedPosts) {
            if (keyword.isEmpty() || matchesSearch(p, keyword)) {
                filtered.add(p);
            }
        }

        postsListPanel.removeAll();
        postCardMap.clear();

        if (filtered.isEmpty()) {
            JPanel emptyState = new JPanel();
            emptyState.setLayout(new BoxLayout(emptyState, BoxLayout.Y_AXIS));
            emptyState.setOpaque(false);
            emptyState.setBorder(new EmptyBorder(60, 0, 0, 0));

            JComponent lblEmptyIcon = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    AppIcons.drawNavIcon(g2, "FEED", getWidth() / 2, getHeight() / 2, new Color(148, 163, 184));
                    g2.dispose();
                }
            };
            lblEmptyIcon.setPreferredSize(new Dimension(54, 54));
            lblEmptyIcon.setMaximumSize(new Dimension(54, 54));
            lblEmptyIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

            String emptyTitle = keyword.isEmpty()
                    ? "Chưa có bài viết nào phù hợp."
                    : "Không tìm thấy bài viết nào khớp với \"" + txtSearch.getText().trim() + "\"";
            String emptyDesc = keyword.isEmpty()
                    ? "Hãy trở thành người đầu tiên chia sẻ mã nguồn hoặc theo dõi thêm các lập trình viên khác!"
                    : "Thử tìm kiếm với từ khóa khác, tên tác giả (@username) hoặc thẻ #tag.";

            JLabel lblEmpty = new JLabel(emptyTitle);
            lblEmpty.setFont(new Font("Segoe UI", Font.BOLD, 16));
            lblEmpty.setForeground(new Color(100, 116, 139));
            lblEmpty.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblSub = new JLabel(emptyDesc);
            lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lblSub.setForeground(new Color(148, 163, 184));
            lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);

            emptyState.add(lblEmptyIcon);
            emptyState.add(Box.createVerticalStrut(12));
            emptyState.add(lblEmpty);
            emptyState.add(Box.createVerticalStrut(6));
            emptyState.add(lblSub);

            postsListPanel.add(emptyState);
        } else {
            for (Post p : filtered) {
                boolean isExpanded = p.getId() != null && expandedCommentPostIds.contains(p.getId());
                PostCardComponent card = new PostCardComponent(
                        p,
                        currentUsername,
                        onLikeClicked,
                        onAddComment,
                        onDeleteComment,
                        onAuthorClicked,
                        isExpanded,
                        (postId, expanded) -> {
                            if (expanded) expandedCommentPostIds.add(postId);
                            else expandedCommentPostIds.remove(postId);
                        }
                );
                card.setAlignmentX(Component.CENTER_ALIGNMENT);
                postsListPanel.add(card);
                postsListPanel.add(Box.createVerticalStrut(16));
                if (p.getId() != null) {
                    postCardMap.put(p.getId(), card);
                }
            }
        }

        postsListPanel.revalidate();
        postsListPanel.repaint();

        if (pendingScrollPostId != null) {
            String targetId = pendingScrollPostId;
            pendingScrollPostId = null;
            shouldResetScroll = false;
            SwingUtilities.invokeLater(() -> scrollToPost(targetId));
        } else if (scrollPane != null) {
            final boolean resetTop = shouldResetScroll;
            shouldResetScroll = false;
            SwingUtilities.invokeLater(() -> {
                if (resetTop) {
                    scrollPane.getVerticalScrollBar().setValue(0);
                } else {
                    scrollPane.getVerticalScrollBar().setValue(savedScrollValue);
                }
            });
        }
    }

    private boolean matchesSearch(Post p, String keyword) {
        if (p == null) return false;
        String cleanKey = keyword.startsWith("@") ? keyword.substring(1) : keyword;
        if (cleanKey.isEmpty()) return true;

        if (p.getTitle() != null && p.getTitle().toLowerCase().contains(cleanKey)) return true;
        if (p.getContent() != null && p.getContent().toLowerCase().contains(cleanKey)) return true;
        if (p.getAuthor() != null && p.getAuthor().toLowerCase().contains(cleanKey)) return true;
        if (p.getTags() != null && p.getTags().toLowerCase().contains(cleanKey)) return true;
        if (p.getCodeLanguage() != null && p.getCodeLanguage().toLowerCase().contains(cleanKey)) return true;
        if (p.getCodeSnippet() != null && p.getCodeSnippet().toLowerCase().contains(cleanKey)) return true;
        return false;
    }

    public void updatePostLike(String postId, boolean isLiked) {
        PostCardComponent card = postCardMap.get(postId);
        if (card != null) {
            card.syncLikeFromServer(isLiked);
        }
    }

    public void updatePostComment(Comment comment) {
        if (comment == null || comment.getPostId() == null) return;
        expandedCommentPostIds.add(comment.getPostId());
        PostCardComponent card = postCardMap.get(comment.getPostId());
        if (card != null) {
            card.appendCommentLocally(comment);
        }
    }

    public void removePostComment(String postId, String commentId) {
        PostCardComponent card = postCardMap.get(postId);
        if (card != null) {
            card.removeCommentLocally(commentId);
        }
    }

    public void scrollToPost(String postId) {
        if (postId == null) return;
        // Nếu bài viết đang bị ẩn bởi từ khóa tìm kiếm, xóa bộ lọc tìm kiếm để hiển thị bài đó
        if (!postCardMap.containsKey(postId) && txtSearch != null && !txtSearch.getText().trim().isEmpty()) {
            txtSearch.setText("");
        }

        PostCardComponent targetCard = postCardMap.get(postId);
        if (targetCard == null) {
            this.pendingScrollPostId = postId;
            setFilter(false);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            Rectangle bounds = targetCard.getBounds();
            postsListPanel.scrollRectToVisible(bounds);

            javax.swing.border.Border originalBorder = targetCard.getBorder();
            targetCard.setBorder(BorderFactory.createLineBorder(new Color(37, 99, 235), 2, true));

            Timer timer = new Timer(2000, e -> {
                targetCard.setBorder(originalBorder);
                targetCard.repaint();
            });
            timer.setRepeats(false);
            timer.start();
        });
    }

    public void resetFilterAndRefresh() {
        if (txtSearch != null) txtSearch.setText("");
        setFilter(false);
    }

    private void openCreatePostDialog() {
        Frame topFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        CreatePostDialog dlg = new CreatePostDialog(topFrame, currentUsername, post -> {
            if (onCreatePost != null) {
                shouldResetScroll = true;
                onCreatePost.accept(post);
            }
        });
        dlg.setVisible(true);
    }
}