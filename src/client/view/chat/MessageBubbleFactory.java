package client.view.chat;

import client.config.UITheme;
import client.config.UITheme.AvatarPanel;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class MessageBubbleFactory {

    private static final Map<String, ImageIcon> IMAGE_THUMB_CACHE = new ConcurrentHashMap<>();

    private static final Set<String> VIDEO_EXTS = new HashSet<>(Arrays.asList(
            "mp4", "mov", "avi", "mkv", "webm", "m4v", "flv", "wmv"
    ));

    private static final Set<String> IMAGE_EXTS = new HashSet<>(Arrays.asList(
            "png", "jpg", "jpeg", "gif", "bmp", "webp"
    ));

    public static JPanel createBubble(ChatMessage msg, Component parent) {
        return createBubble(msg, parent, null);
    }

    public static JPanel createBubble(ChatMessage msg, Component parent, Consumer<ChatMessage> onRecall) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(3, 16, 3, 16));

        // 1. Tin nhắn hệ thống (Pill xám ở giữa)
        if (msg.isSystem() && !msg.isFile()) {
            JPanel pill = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(226, 232, 240, 210));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            pill.setOpaque(false);
            JLabel lbl = new JLabel(msg.getText().replaceAll("<[^>]*>", ""));
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lbl.setForeground(UITheme.TEXT_MUTED);
            pill.add(lbl);

            JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
            center.setOpaque(false);
            center.add(pill);
            row.add(center, BorderLayout.CENTER);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            return row;
        }

        // 1b. Tin nhắn đã bị thu hồi
        if (msg.isRecalled()) {
            JPanel recalledBubble = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(241, 245, 249));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                    g2.setColor(UITheme.BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            recalledBubble.setOpaque(false);
            recalledBubble.setBorder(new EmptyBorder(8, 14, 8, 14));

            JLabel lblRecalled = new JLabel("Tin nhắn đã được thu hồi");
            lblRecalled.setFont(new Font("Segoe UI", Font.ITALIC, 13));
            lblRecalled.setForeground(UITheme.TEXT_MUTED);
            recalledBubble.add(lblRecalled);

            if (msg.isMe()) {
                JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                rightBox.setOpaque(false);
                rightBox.add(recalledBubble);
                rightBox.add(new AvatarPanel(msg.getSender(), 32, false));
                row.add(rightBox, BorderLayout.EAST);
            } else {
                JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
                leftBox.setOpaque(false);
                leftBox.add(new AvatarPanel(msg.getSender(), 32, false));
                leftBox.add(recalledBubble);
                row.add(leftBox, BorderLayout.WEST);
            }
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            return row;
        }

        // 2. Thẻ gửi/nhận File (Video phát trực tiếp, Ảnh xem trước, hoặc Thẻ tài liệu)
        if (msg.isFile()) {
            JComponent mediaOrFileCard = createMediaOrFileComponent(msg, parent);
            if (msg.isMe()) {
                JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                rightBox.setOpaque(false);
                rightBox.add(mediaOrFileCard);
                rightBox.add(new AvatarPanel(msg.getSender(), 32, false));
                row.add(rightBox, BorderLayout.EAST);
            } else {
                JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
                leftBox.setOpaque(false);
                leftBox.add(new AvatarPanel(msg.getSender(), 32, false));
                leftBox.add(mediaOrFileCard);
                row.add(leftBox, BorderLayout.WEST);
            }
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            return row;
        }

        // 3. Bong bóng tin nhắn văn bản thông thường
        JPanel bubble = new JPanel(new BorderLayout(8, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int arc = 18;
                if (msg.isMe()) {
                    g2.setColor(UITheme.BUBBLE_ME);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                } else {
                    g2.setColor(UITheme.BUBBLE_OTHER);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                    g2.setColor(UITheme.BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        bubble.setOpaque(false);
        bubble.setBorder(new EmptyBorder(8, 14, 8, 14));

        JLabel lblText = new JLabel();
        lblText.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblText.setForeground(msg.isMe() ? Color.WHITE : UITheme.TEXT_MAIN);

        if (msg.getText().length() > 36 || msg.getText().contains("\n")) {
            String safeText = msg.getText().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br/>");
            lblText.setText("<html><body style='width: 320px;'>" + safeText + "</body></html>");
        } else {
            lblText.setText(msg.getText());
        }
        bubble.add(lblText, BorderLayout.CENTER);

        // Menu chuột phải để Thu hồi tin nhắn của chính mình
        if (msg.isMe() && onRecall != null && msg.getId() != null && !msg.getId().isEmpty()) {
            JPopupMenu popup = new JPopupMenu();
            JMenuItem itemRecall = new JMenuItem("Thu hồi tin nhắn");
            itemRecall.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            itemRecall.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(
                        parent,
                        "Thu hồi tin nhắn này đối với cả hai phía?",
                        "Xác nhận thu hồi",
                        JOptionPane.YES_NO_OPTION
                );
                if (confirm == JOptionPane.YES_OPTION) {
                    onRecall.accept(msg);
                }
            });
            popup.add(itemRecall);

            MouseAdapter popupListener = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (e.isPopupTrigger()) popup.show(e.getComponent(), e.getX(), e.getY());
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (e.isPopupTrigger()) popup.show(e.getComponent(), e.getX(), e.getY());
                }
            };
            bubble.addMouseListener(popupListener);
            lblText.addMouseListener(popupListener);
        }

        JPanel metaPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        metaPanel.setOpaque(false);

        JLabel lblTime = new JLabel(msg.getTime());
        lblTime.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblTime.setForeground(msg.isMe() ? new Color(219, 234, 254) : UITheme.TEXT_MUTED);
        metaPanel.add(lblTime);

        if (msg.isMe()) {
            JComponent checkMarks = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(191, 219, 254));
                    g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(1, 6, 4, 9);
                    g2.drawLine(4, 9, 8, 3);
                    g2.drawLine(5, 6, 8, 9);
                    g2.drawLine(8, 9, 12, 3);
                    g2.dispose();
                }
            };
            checkMarks.setPreferredSize(new Dimension(14, 12));
            metaPanel.add(checkMarks);
        }
        bubble.add(metaPanel, BorderLayout.SOUTH);

        if (msg.isMe()) {
            JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            rightBox.setOpaque(false);
            rightBox.add(bubble);
            rightBox.add(new AvatarPanel(msg.getSender(), 32, false));
            row.add(rightBox, BorderLayout.EAST);
        } else {
            JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            leftBox.setOpaque(false);
            leftBox.add(new AvatarPanel(msg.getSender(), 32, false));
            leftBox.add(bubble);
            row.add(leftBox, BorderLayout.WEST);
        }

        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private static JComponent createMediaOrFileComponent(ChatMessage msg, Component parent) {
        String fname = msg.getFileName() != null ? msg.getFileName() : "";
        String ext = getFileExtension(fname);
        File file = (msg.getFilePath() != null) ? new File(msg.getFilePath()) : null;

        if (VIDEO_EXTS.contains(ext) && file != null && file.exists()) {
            return new InlineVideoPlayerPanel(file, fname, msg.getTime(), msg.isMe(), parent);
        }
        if (IMAGE_EXTS.contains(ext) && file != null && file.exists()) {
            return createInlineImageCard(file, msg, parent);
        }
        return createGenericFileCard(msg, parent);
    }

    private static JPanel createInlineImageCard(File imgFile, ChatMessage msg, Component parent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(msg.isMe() ? UITheme.PRIMARY : UITheme.BORDER, 1, true),
                new EmptyBorder(6, 6, 6, 6)
        ));

        String cacheKey = imgFile.getAbsolutePath() + "_" + imgFile.lastModified();
        JLabel lblImg = new JLabel();
        lblImg.setHorizontalAlignment(SwingConstants.CENTER);
        lblImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblImg.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                try {
                    Desktop.getDesktop().open(imgFile);
                } catch (Exception ignored) {}
            }
        });

        ImageIcon cached = IMAGE_THUMB_CACHE.get(cacheKey);
        if (cached != null) {
            lblImg.setIcon(cached);
        } else {
            lblImg.setText("Đang tải ảnh...");
            lblImg.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            lblImg.setForeground(UITheme.TEXT_MUTED);
            lblImg.setPreferredSize(new Dimension(220, 140));

            new SwingWorker<ImageIcon, Void>() {
                @Override
                protected ImageIcon doInBackground() {
                    try {
                        BufferedImage src = ImageIO.read(imgFile);
                        if (src == null) return null;
                        int w = src.getWidth();
                        int h = src.getHeight();
                        int maxW = 280;
                        int maxH = 210;
                        if (w <= 0 || h <= 0) return null;
                        double scale = Math.min((double) maxW / w, (double) maxH / h);
                        if (scale < 1.0) {
                            w = Math.max(1, (int) (w * scale));
                            h = Math.max(1, (int) (h * scale));
                            BufferedImage resized = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                            Graphics2D g2 = resized.createGraphics();
                            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                            g2.drawImage(src, 0, 0, w, h, null);
                            g2.dispose();
                            return new ImageIcon(resized);
                        }
                        return new ImageIcon(src);
                    } catch (Exception e) {
                        return null;
                    }
                }

                @Override
                protected void done() {
                    try {
                        ImageIcon icon = get();
                        if (icon != null) {
                            IMAGE_THUMB_CACHE.put(cacheKey, icon);
                            lblImg.setText(null);
                            lblImg.setPreferredSize(null);
                            lblImg.setIcon(icon);
                            card.revalidate();
                            card.repaint();
                        } else {
                            lblImg.setText("Không thể hiển thị ảnh");
                        }
                    } catch (Exception ignored) {
                        lblImg.setText("Không thể hiển thị ảnh");
                    }
                }
            }.execute();
        }
        card.add(lblImg, BorderLayout.CENTER);

        JLabel lblMeta = new JLabel("🖼 " + msg.getFileName() + " • " + msg.getTime());
        lblMeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblMeta.setForeground(UITheme.TEXT_MUTED);
        card.add(lblMeta, BorderLayout.SOUTH);

        return card;
    }

    private static JPanel createGenericFileCard(ChatMessage msg, Component parent) {
        JPanel card = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(msg.isMe() ? UITheme.PRIMARY : UITheme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(8, 12, 8, 12));
        card.setPreferredSize(new Dimension(260, 60));

        JComponent fileIcon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.PRIMARY_LIGHT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(UITheme.PRIMARY);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(8, 6, 16, 22, 2, 2);
                g2.drawLine(12, 12, 20, 12);
                g2.drawLine(12, 16, 20, 16);
                g2.drawLine(12, 20, 17, 20);
                g2.dispose();
            }
        };
        fileIcon.setPreferredSize(new Dimension(36, 36));
        card.add(fileIcon, BorderLayout.WEST);

        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        infoPanel.setOpaque(false);

        JLabel lblFileName = new JLabel(msg.getFileName() != null ? msg.getFileName() : "Tệp tin");
        lblFileName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblFileName.setForeground(UITheme.TEXT_MAIN);

        String statusText = (msg.isMe() ? "Đã gửi P2P" : "Đã nhận") + " • " + msg.getTime() + " (Click mở)";
        JLabel lblStatus = new JLabel(statusText);
        lblStatus.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblStatus.setForeground(UITheme.PRIMARY);

        infoPanel.add(lblFileName);
        infoPanel.add(lblStatus);
        card.add(infoPanel, BorderLayout.CENTER);

        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                try {
                    File f = (msg.getFilePath() != null) ? new File(msg.getFilePath()) : new File(".");
                    Desktop.getDesktop().open(f.exists() && f.getParentFile() != null ? f.getParentFile() : new File("."));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(parent, "Đường dẫn file: " + new File(".").getAbsolutePath());
                }
            }
        });
        return card;
    }

    private static String getFileExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            return fileName.substring(dot + 1).toLowerCase();
        }
        return "";
    }
}