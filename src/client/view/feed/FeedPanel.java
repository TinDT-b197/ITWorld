package client.view.feed;

import client.config.AppIcons;
import model.Comment;
import model.Post;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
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
    private boolean isFollowingFilter = false;
    private final Map<String, PostCardComponent> postCardMap = new HashMap<>();
    private final Set<String> expandedCommentPostIds = new HashSet<>();
    private String pendingScrollPostId = null;
    private boolean shouldResetScroll = true;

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

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsPanel.setOpaque(false);

        btnFilterAll = createFilterButton("Tất cả bài viết", true);
        btnFilterFollowing = createFilterButton("Đang theo dõi", false);

        btnFilterAll.addActionListener(e -> setFilter(false));
        btnFilterFollowing.addActionListener(e -> setFilter(true));

        actionsPanel.add(btnFilterAll);
        actionsPanel.add(btnFilterFollowing);

        JButton btnRefresh = new JButton("Làm mới");
        btnRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRefresh.setForeground(new Color(71, 85, 105));
        btnRefresh.setBackground(new Color(241, 245, 249));
        btnRefresh.setBorder(new EmptyBorder(7, 12, 7, 12));
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.addActionListener(e -> {
            shouldResetScroll = true;
            if (onRefreshFeed != null) onRefreshFeed.accept(isFollowingFilter);
        });
        actionsPanel.add(btnRefresh);

        JButton btnCreate = new JButton("+ Đăng bài viết");
        btnCreate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCreate.setForeground(Color.WHITE);
        btnCreate.setBackground(new Color(37, 99, 235));
        btnCreate.setBorder(new EmptyBorder(8, 16, 8, 16));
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
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JButton createFilterButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 12));
        btn.setForeground(active ? new Color(37, 99, 235) : new Color(100, 116, 139));
        btn.setBackground(active ? new Color(239, 246, 255) : Color.WHITE);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(active ? new Color(191, 219, 254) : new Color(226, 232, 240), 1),
                new EmptyBorder(6, 14, 6, 14)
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
        final int savedScrollValue = (scrollPane != null) ? scrollPane.getVerticalScrollBar().getValue() : 0;

        postsListPanel.removeAll();
        postCardMap.clear();

        if (posts == null || posts.isEmpty()) {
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

            JLabel lblEmpty = new JLabel("Chưa có bài viết nào phù hợp.");
            lblEmpty.setFont(new Font("Segoe UI", Font.BOLD, 16));
            lblEmpty.setForeground(new Color(100, 116, 139));
            lblEmpty.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel lblSub = new JLabel("Hãy trở thành người đầu tiên chia sẻ mã nguồn hoặc theo dõi thêm các lập trình viên khác!");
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
            for (Post p : posts) {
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