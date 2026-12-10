package client.view.feed;

import client.config.AppIcons;
import client.config.UITheme.AvatarPanel;
import model.Comment;
import model.Post;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class PostCardComponent extends JPanel {
    private static final int CARD_WIDTH = 820;

    private final Post post;
    private final String currentUsername;
    private final Consumer<String> onLikeClicked;
    private final BiConsumer<String, String> onAddComment;
    private final BiConsumer<String, String> onDeleteComment;
    private final Consumer<String> onAuthorClicked;
    private final BiConsumer<String, Boolean> onCommentsToggleChanged;

    private JButton btnLike;
    private JButton btnCommentToggle;
    private JPanel commentsContainer;
    private boolean commentsVisible = false;

    private String replyingToCommentId = null;
    private String replyingToUsername = null;

    public PostCardComponent(Post post, String currentUsername,
                             Consumer<String> onLikeClicked,
                             BiConsumer<String, String> onAddComment,
                             BiConsumer<String, String> onDeleteComment,
                             Consumer<String> onAuthorClicked,
                             boolean initialCommentsVisible,
                             BiConsumer<String, Boolean> onCommentsToggleChanged) {
        this.post = post;
        this.currentUsername = currentUsername;
        this.onLikeClicked = onLikeClicked;
        this.onAddComment = onAddComment;
        this.onDeleteComment = onDeleteComment;
        this.onAuthorClicked = onAuthorClicked;
        this.commentsVisible = initialCommentsVisible;
        this.onCommentsToggleChanged = onCommentsToggleChanged;

        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(18, 20, 18, 20)
        ));

        initUI();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(CARD_WIDTH, d.height);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(CARD_WIDTH, getPreferredSize().height);
    }

    private void initUI() {
        JPanel mainContent = new JPanel();
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.setOpaque(false);

        // 1. Header
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        AvatarPanel avatar = new AvatarPanel(post.getAuthor(), 42, false);
        avatar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        avatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onAuthorClicked != null) onAuthorClicked.accept(post.getAuthor());
            }
        });
        header.add(avatar, BorderLayout.WEST);

        JPanel authorMeta = new JPanel();
        authorMeta.setLayout(new BoxLayout(authorMeta, BoxLayout.Y_AXIS));
        authorMeta.setOpaque(false);

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nameRow.setOpaque(false);

        JLabel lblAuthor = new JLabel(post.getAuthor());
        lblAuthor.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblAuthor.setForeground(new Color(15, 23, 42));
        lblAuthor.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblAuthor.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onAuthorClicked != null) onAuthorClicked.accept(post.getAuthor());
            }
        });
        nameRow.add(lblAuthor);

        JLabel lblLevel = new JLabel(post.getAuthorLevel()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(239, 246, 255));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(191, 219, 254));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblLevel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblLevel.setForeground(new Color(37, 99, 235));
        lblLevel.setBorder(new EmptyBorder(2, 8, 2, 8));
        nameRow.add(lblLevel);

        JLabel lblTime = new JLabel("• " + post.getCreatedAt());
        lblTime.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTime.setForeground(new Color(100, 116, 139));
        nameRow.add(lblTime);

        authorMeta.add(nameRow);
        header.add(authorMeta, BorderLayout.CENTER);

        mainContent.add(header);
        mainContent.add(Box.createVerticalStrut(12));

        // 2. Tiêu đề
        if (post.getTitle() != null && !post.getTitle().isEmpty()) {
            JLabel lblTitle = new JLabel("<html><b>" + post.getTitle() + "</b></html>");
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
            lblTitle.setForeground(new Color(15, 23, 42));
            lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            mainContent.add(lblTitle);
            mainContent.add(Box.createVerticalStrut(8));
        }

        // 3. Nội dung
        JTextArea txtContent = new JTextArea(post.getContent());
        txtContent.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtContent.setForeground(new Color(51, 65, 85));
        txtContent.setLineWrap(true);
        txtContent.setWrapStyleWord(true);
        txtContent.setEditable(false);
        txtContent.setOpaque(false);
        txtContent.setBorder(null);
        txtContent.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainContent.add(txtContent);
        mainContent.add(Box.createVerticalStrut(12));

        // 4. Code Snippet
        if (post.getCodeSnippet() != null && !post.getCodeSnippet().trim().isEmpty()) {
            JPanel codeBox = createCodeSnippetBox(post.getCodeSnippet(), post.getCodeLanguage());
            codeBox.setAlignmentX(Component.LEFT_ALIGNMENT);
            mainContent.add(codeBox);
            mainContent.add(Box.createVerticalStrut(12));
        }

        // 5. Tags
        if (!post.getTagList().isEmpty()) {
            JPanel tagPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            tagPanel.setOpaque(false);
            tagPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (String tag : post.getTagList()) {
                JLabel lblTag = new JLabel(tag);
                lblTag.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lblTag.setForeground(new Color(79, 70, 229));
                lblTag.setBackground(new Color(238, 242, 255));
                lblTag.setOpaque(true);
                lblTag.setBorder(new EmptyBorder(3, 8, 3, 8));
                tagPanel.add(lblTag);
            }
            mainContent.add(tagPanel);
            mainContent.add(Box.createVerticalStrut(14));
        }

        // 6. Action Bar
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        actionBar.setOpaque(false);
        actionBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnLike = new JButton((post.isLikedByMe() ? "Đã thích (" : "Thích (") + post.getLikesCount() + ")") {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                AppIcons.drawHeart(g2, 10, (getHeight() - 13) / 2, 13, post.isLikedByMe(),
                        post.isLikedByMe() ? new Color(225, 29, 72) : new Color(148, 163, 184));
                g2.dispose();
            }
        };
        btnLike.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnLike.setForeground(post.isLikedByMe() ? new Color(225, 29, 72) : new Color(71, 85, 105));
        btnLike.setBackground(post.isLikedByMe() ? new Color(255, 241, 242) : new Color(241, 245, 249));
        btnLike.setBorder(new EmptyBorder(6, 28, 6, 14));
        btnLike.setFocusPainted(false);
        btnLike.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLike.addActionListener(e -> {
            boolean nextLiked = !post.isLikedByMe();
            int nextCount = nextLiked ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1);
            updateLikeStatus(nextLiked, nextCount);
            if (onLikeClicked != null) onLikeClicked.accept(post.getId());
        });
        actionBar.add(btnLike);

        btnCommentToggle = new JButton("Bình luận (" + post.getComments().size() + ")");
        btnCommentToggle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCommentToggle.setForeground(new Color(71, 85, 105));
        btnCommentToggle.setBackground(new Color(241, 245, 249));
        btnCommentToggle.setBorder(new EmptyBorder(6, 14, 6, 14));
        btnCommentToggle.setFocusPainted(false);
        btnCommentToggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCommentToggle.addActionListener(e -> toggleComments());
        actionBar.add(btnCommentToggle);

        mainContent.add(actionBar);

        // 7. Khu vực bình luận
        commentsContainer = new JPanel();
        commentsContainer.setLayout(new BoxLayout(commentsContainer, BoxLayout.Y_AXIS));
        commentsContainer.setOpaque(false);
        commentsContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        commentsContainer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(241, 245, 249)),
                new EmptyBorder(12, 0, 0, 0)
        ));
        commentsContainer.setVisible(commentsVisible);

        buildCommentsUI();
        mainContent.add(Box.createVerticalStrut(10));
        mainContent.add(commentsContainer);

        add(mainContent, BorderLayout.CENTER);
    }

    private JPanel createCodeSnippetBox(String code, String language) {
        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(new Color(15, 23, 42));
        box.setBorder(BorderFactory.createLineBorder(new Color(51, 65, 85), 1));

        JPanel codeHeader = new JPanel(new BorderLayout());
        codeHeader.setBackground(new Color(30, 41, 59));
        codeHeader.setBorder(new EmptyBorder(6, 12, 6, 12));

        JLabel lblLang = new JLabel("</> " + (language != null ? language.toUpperCase() : "CODE"));
        lblLang.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblLang.setForeground(new Color(148, 163, 184));
        codeHeader.add(lblLang, BorderLayout.WEST);

        JButton btnCopy = new JButton("Sao chép");
        btnCopy.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnCopy.setForeground(new Color(203, 213, 225));
        btnCopy.setBackground(new Color(51, 65, 85));
        btnCopy.setBorder(new EmptyBorder(3, 8, 3, 8));
        btnCopy.setFocusPainted(false);
        btnCopy.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCopy.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(code), null);
            btnCopy.setText("Đã sao chép!");
            Timer timer = new Timer(2000, evt -> btnCopy.setText("Sao chép"));
            timer.setRepeats(false);
            timer.start();
        });
        codeHeader.add(btnCopy, BorderLayout.EAST);

        box.add(codeHeader, BorderLayout.NORTH);

        JTextArea txtCode = new JTextArea(code);
        txtCode.setFont(new Font("Consolas", Font.PLAIN, 13));
        txtCode.setForeground(new Color(241, 245, 249));
        txtCode.setBackground(new Color(15, 23, 42));
        txtCode.setCaretColor(Color.WHITE);
        txtCode.setEditable(false);
        txtCode.setBorder(new EmptyBorder(10, 12, 10, 12));
        txtCode.setTabSize(4);
        box.add(txtCode, BorderLayout.CENTER);

        return box;
    }

    private void toggleComments() {
        commentsVisible = !commentsVisible;
        commentsContainer.setVisible(commentsVisible);
        if (onCommentsToggleChanged != null && post.getId() != null) {
            onCommentsToggleChanged.accept(post.getId(), commentsVisible);
        }
        revalidate();
        repaint();
    }

    public void appendCommentLocally(Comment cmt) {
        if (cmt == null) return;
        for (Comment existing : post.getComments()) {
            if (existing.getId() != null && existing.getId().equals(cmt.getId())) {
                return;
            }
        }
        post.getComments().add(cmt);
        btnCommentToggle.setText("Bình luận (" + post.getComments().size() + ")");
        commentsVisible = true;
        commentsContainer.setVisible(true);
        if (onCommentsToggleChanged != null && post.getId() != null) {
            onCommentsToggleChanged.accept(post.getId(), true);
        }
        buildCommentsUI();
    }

    public void removeCommentLocally(String commentId) {
        if (commentId == null) return;
        String replyPrefix = "[reply:" + commentId + "]";
        boolean removed = post.getComments().removeIf(c ->
                commentId.equals(c.getId()) ||
                        (c.getContent() != null && c.getContent().startsWith(replyPrefix))
        );
        if (removed) {
            if (commentId.equals(replyingToCommentId)) {
                replyingToCommentId = null;
                replyingToUsername = null;
            }
            btnCommentToggle.setText("Bình luận (" + post.getComments().size() + ")");
            buildCommentsUI();
        }
    }

    private void buildCommentsUI() {
        commentsContainer.removeAll();

        List<Comment> topLevelComments = new ArrayList<>();
        Map<String, List<Comment>> repliesByParentId = new LinkedHashMap<>();
        Set<String> allCommentIds = new HashSet<>();

        for (Comment c : post.getComments()) {
            if (c.getId() != null) allCommentIds.add(c.getId());
        }

        for (Comment c : post.getComments()) {
            String parentId = extractReplyParentId(c.getContent());
            if (parentId != null && allCommentIds.contains(parentId)) {
                repliesByParentId.computeIfAbsent(parentId, k -> new ArrayList<>()).add(c);
            } else {
                topLevelComments.add(c);
            }
        }

        for (Comment parentCmt : topLevelComments) {
            commentsContainer.add(createSingleCommentRow(parentCmt, false, parentCmt.getId()));

            List<Comment> childReplies = repliesByParentId.get(parentCmt.getId());
            if (childReplies != null) {
                for (Comment reply : childReplies) {
                    commentsContainer.add(createSingleCommentRow(reply, true, parentCmt.getId()));
                }
            }

            if (parentCmt.getId() != null && parentCmt.getId().equals(replyingToCommentId)) {
                commentsContainer.add(createReplyInputRow(parentCmt.getId(), replyingToUsername));
            }
        }

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);
        inputRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        inputRow.setBorder(new EmptyBorder(8, 0, 2, 0));

        JTextField txtInput = new JTextField();
        txtInput.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
                new EmptyBorder(7, 12, 7, 12)
        ));

        JButton btnSubmit = new JButton("Gửi");
        btnSubmit.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSubmit.setForeground(Color.WHITE);
        btnSubmit.setBackground(new Color(37, 99, 235));
        btnSubmit.setBorder(new EmptyBorder(7, 18, 7, 18));
        btnSubmit.setFocusPainted(false);
        btnSubmit.setCursor(new Cursor(Cursor.HAND_CURSOR));

        Runnable submitAction = () -> {
            String text = txtInput.getText().trim();
            if (!text.isEmpty()) {
                submitNewComment(text);
                txtInput.setText("");
            }
        };

        btnSubmit.addActionListener(e -> submitAction.run());
        txtInput.addActionListener(e -> submitAction.run());

        inputRow.add(txtInput, BorderLayout.CENTER);
        inputRow.add(btnSubmit, BorderLayout.EAST);
        commentsContainer.add(inputRow);

        commentsContainer.revalidate();
        commentsContainer.repaint();
        revalidate();
        repaint();
    }

    private JPanel createSingleCommentRow(Comment cmt, boolean isNestedReply, String threadParentId) {
        String cleanText = stripReplyTag(cmt.getContent());

        JPanel cmtRow = new JPanel(new BorderLayout(10, 0));
        cmtRow.setOpaque(false);
        cmtRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmtRow.setBorder(new EmptyBorder(4, isNestedReply ? 38 : 0, 5, 0));

        AvatarPanel cmtAvatar = new AvatarPanel(cmt.getAuthor(), isNestedReply ? 26 : 30, false);
        cmtAvatar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cmtAvatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onAuthorClicked != null) onAuthorClicked.accept(cmt.getAuthor());
            }
        });

        JPanel avatarWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        avatarWrap.setOpaque(false);
        avatarWrap.add(cmtAvatar);
        cmtRow.add(avatarWrap, BorderLayout.WEST);

        JPanel cmtBubble = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isNestedReply ? new Color(241, 245, 249) : new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(new Color(226, 232, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        cmtBubble.setOpaque(false);
        cmtBubble.setBorder(new EmptyBorder(8, 12, 8, 12));

        JPanel cmtHeader = new JPanel(new BorderLayout());
        cmtHeader.setOpaque(false);

        JPanel leftMeta = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftMeta.setOpaque(false);

        JLabel lblCmtAuthor = new JLabel(cmt.getAuthor());
        lblCmtAuthor.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCmtAuthor.setForeground(new Color(15, 23, 42));
        lblCmtAuthor.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblCmtAuthor.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onAuthorClicked != null) onAuthorClicked.accept(cmt.getAuthor());
            }
        });
        leftMeta.add(lblCmtAuthor);

        JLabel lblCmtTime = new JLabel("• " + (cmt.getCreatedAt() != null ? cmt.getCreatedAt() : "Vừa xong"));
        lblCmtTime.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCmtTime.setForeground(new Color(148, 163, 184));
        leftMeta.add(lblCmtTime);

        // Nhóm nút thao tác bên phải: Trả lời | Xóa
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        JLabel lblReplyBtn = new JLabel("Trả lời");
        lblReplyBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblReplyBtn.setForeground(new Color(37, 99, 235));
        lblReplyBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblReplyBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { lblReplyBtn.setText("<html><u>Trả lời</u></html>"); }
            @Override
            public void mouseExited(MouseEvent e) { lblReplyBtn.setText("Trả lời"); }
            @Override
            public void mouseClicked(MouseEvent e) {
                replyingToCommentId = threadParentId;
                replyingToUsername = cmt.getAuthor();
                buildCommentsUI();
            }
        });
        rightActions.add(lblReplyBtn);

        // Chỉ hiện nút Xóa nếu là người viết bình luận hoặc chủ bài viết
        boolean canDelete = currentUsername != null &&
                (currentUsername.equalsIgnoreCase(cmt.getAuthor()) || currentUsername.equalsIgnoreCase(post.getAuthor()));

        if (canDelete && cmt.getId() != null) {
            JLabel lblDeleteBtn = new JLabel("Xóa");
            lblDeleteBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblDeleteBtn.setForeground(new Color(225, 29, 72));
            lblDeleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            lblDeleteBtn.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { lblDeleteBtn.setText("<html><u>Xóa</u></html>"); }
                @Override
                public void mouseExited(MouseEvent e) { lblDeleteBtn.setText("Xóa"); }
                @Override
                public void mouseClicked(MouseEvent e) {
                    String confirmMsg = isNestedReply
                            ? "Bạn có chắc muốn xóa phản hồi này?"
                            : "Xóa bình luận này sẽ xóa luôn tất cả phản hồi bên dưới. Tiếp tục?";
                    int choice = JOptionPane.showConfirmDialog(
                            PostCardComponent.this,
                            confirmMsg,
                            "Xác nhận xóa bình luận",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE
                    );
                    if (choice == JOptionPane.YES_OPTION) {
                        removeCommentLocally(cmt.getId());
                        if (onDeleteComment != null) {
                            onDeleteComment.accept(post.getId(), cmt.getId());
                        }
                    }
                }
            });
            rightActions.add(lblDeleteBtn);
        }

        cmtHeader.add(leftMeta, BorderLayout.WEST);
        cmtHeader.add(rightActions, BorderLayout.EAST);
        cmtBubble.add(cmtHeader, BorderLayout.NORTH);

        JLabel lblCmtContent = new JLabel(formatCommentHtml(cleanText, isNestedReply ? 610 : 650));
        lblCmtContent.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblCmtContent.setForeground(new Color(30, 41, 59));
        lblCmtContent.setHorizontalAlignment(SwingConstants.LEFT);
        lblCmtContent.setBorder(new EmptyBorder(0, 6, 0, 0));
        cmtBubble.add(lblCmtContent, BorderLayout.CENTER);

        cmtRow.add(cmtBubble, BorderLayout.CENTER);
        return cmtRow;
    }

    private JPanel createReplyInputRow(String parentCommentId, String targetUser) {
        JPanel replyRow = new JPanel(new BorderLayout(8, 0));
        replyRow.setOpaque(false);
        replyRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        replyRow.setBorder(new EmptyBorder(2, 38, 8, 0));

        JTextField txtReply = new JTextField("@" + targetUser + " ");
        txtReply.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtReply.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(59, 130, 246), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        btnGroup.setOpaque(false);

        JButton btnSendReply = new JButton("Trả lời");
        btnSendReply.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnSendReply.setForeground(Color.WHITE);
        btnSendReply.setBackground(new Color(37, 99, 235));
        btnSendReply.setBorder(new EmptyBorder(6, 12, 6, 12));
        btnSendReply.setFocusPainted(false);
        btnSendReply.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnCancel = new JButton("Hủy");
        btnCancel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnCancel.setForeground(new Color(71, 85, 105));
        btnCancel.setBackground(new Color(241, 245, 249));
        btnCancel.setBorder(new EmptyBorder(6, 10, 6, 10));
        btnCancel.setFocusPainted(false);
        btnCancel.setCursor(new Cursor(Cursor.HAND_CURSOR));

        Runnable doReply = () -> {
            String raw = txtReply.getText().trim();
            if (!raw.isEmpty()) {
                String payloadContent = "[reply:" + parentCommentId + "] " + raw;
                replyingToCommentId = null;
                replyingToUsername = null;
                submitNewComment(payloadContent);
            }
        };

        btnSendReply.addActionListener(e -> doReply.run());
        txtReply.addActionListener(e -> doReply.run());
        btnCancel.addActionListener(e -> {
            replyingToCommentId = null;
            replyingToUsername = null;
            buildCommentsUI();
        });

        btnGroup.add(btnSendReply);
        btnGroup.add(btnCancel);

        replyRow.add(txtReply, BorderLayout.CENTER);
        replyRow.add(btnGroup, BorderLayout.EAST);

        SwingUtilities.invokeLater(() -> {
            txtReply.requestFocusInWindow();
            txtReply.setCaretPosition(txtReply.getText().length());
        });

        return replyRow;
    }

    private void submitNewComment(String content) {
        String cmtId = "cmt_" + UUID.randomUUID().toString().substring(0, 8);
        Comment newCmt = new Comment(cmtId, post.getId(), currentUsername, content);
        newCmt.setCreatedAt(new SimpleDateFormat("HH:mm dd/MM").format(new Date()));

        post.getComments().add(newCmt);
        btnCommentToggle.setText("Bình luận (" + post.getComments().size() + ")");
        commentsVisible = true;
        commentsContainer.setVisible(true);
        if (onCommentsToggleChanged != null && post.getId() != null) {
            onCommentsToggleChanged.accept(post.getId(), true);
        }

        buildCommentsUI();

        if (onAddComment != null) {
            onAddComment.accept(post.getId(), content);
        }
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

    private String formatCommentHtml(String text, int widthPx) {
        String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        if (safe.startsWith("@") && safe.contains(" ")) {
            int spaceIdx = safe.indexOf(" ");
            String mention = safe.substring(0, spaceIdx);
            String rest = safe.substring(spaceIdx);
            return "<html><body style='width: " + widthPx + "px;'><span style='color:#2563EB; font-weight:bold;'>" + mention + "</span>" + rest + "</body></html>";
        }
        return "<html><body style='width: " + widthPx + "px;'>" + safe + "</body></html>";
    }

    public void updateLikeStatus(boolean isLiked, int newCount) {
        post.setLikedByMe(isLiked);
        post.setLikesCount(newCount);
        btnLike.setText((isLiked ? "Đã thích (" : "Thích (") + newCount + ")");
        btnLike.setForeground(isLiked ? new Color(225, 29, 72) : new Color(71, 85, 105));
        btnLike.setBackground(isLiked ? new Color(255, 241, 242) : new Color(241, 245, 249));
        btnLike.repaint();
    }

    public void syncLikeFromServer(boolean isLiked) {
        if (post.isLikedByMe() != isLiked) {
            int correctedCount = isLiked ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1);
            updateLikeStatus(isLiked, correctedCount);
        }
    }
}