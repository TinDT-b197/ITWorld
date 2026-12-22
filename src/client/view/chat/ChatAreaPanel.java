package client.view.chat;

import client.config.AppIcons;
import client.config.UITheme;
import client.config.UITheme.AvatarPanel;
import client.config.UITheme.IconButton;
import client.config.UITheme.ModernScrollBarUI;
import client.config.UITheme.SendButton;
import client.network.AudioRecorderService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class ChatAreaPanel extends JPanel {
    private final CardLayout cardLayout = new CardLayout();
    private JPanel chatMessagesPanel;
    private JScrollPane chatScroll;
    private JTextField messageField;
    private SendButton btnSend;
    private JLabel lblChatTitle, lblChatStatus;
    private AvatarPanel headerAvatar;

    private BiConsumer<byte[], Integer> onSendVoice;
    private JButton btnVoiceRecord;
    private JButton btnVoiceCancel;
    private Timer recordTimer;
    private boolean isRecordingVoice = false;
    private Consumer<ChatMessage> onRecallMessage;
    public ChatAreaPanel(Consumer<String> onSend, Runnable onAttach, Runnable onClear) {
        setLayout(cardLayout);
        setBackground(UITheme.BG_CHAT);

        add(createEmptyState(), "EMPTY");
        add(createActiveChat(onSend, onAttach, onClear), "CHAT");
        cardLayout.show(this, "EMPTY");
    }

    public void setOnSendVoice(BiConsumer<byte[], Integer> onSendVoice) {
        this.onSendVoice = onSendVoice;
    }

    private JPanel createEmptyState() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(UITheme.BG_CHAT);
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        JComponent logo = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                AppIcons.drawLogo(g2, 0, 0, getWidth());
                g2.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(80, 80));
        logo.setMaximumSize(new Dimension(80, 80));
        logo.setAlignmentX(CENTER_ALIGNMENT);

        JLabel title = new JLabel("IT World Messenger");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(UITheme.TEXT_MAIN);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Chọn một người bạn (theo dõi nhau) để bắt đầu trò chuyện & gửi file");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(UITheme.TEXT_MUTED);
        sub.setAlignmentX(CENTER_ALIGNMENT);

        box.add(logo);
        box.add(Box.createVerticalStrut(14));
        box.add(title);
        box.add(Box.createVerticalStrut(6));
        box.add(sub);
        empty.add(box);
        return empty;
    }

    public void setOnRecallMessage(Consumer<ChatMessage> onRecallMessage) {
        this.onRecallMessage = onRecallMessage;
    }

    private JPanel createActiveChat(Consumer<String> onSend, Runnable onAttach, Runnable onClear) {
        JPanel active = new JPanel(new BorderLayout());
        active.setBackground(UITheme.BG_CHAT);

        // 1. Header Chat
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                new EmptyBorder(12, 20, 12, 20)
        ));

        JPanel userMeta = new JPanel(new BorderLayout(12, 0));
        userMeta.setOpaque(false);

        headerAvatar = new AvatarPanel("", 42, false);
        userMeta.add(headerAvatar, BorderLayout.WEST);

        JPanel names = new JPanel(new GridLayout(2, 1, 0, 2));
        names.setOpaque(false);

        lblChatTitle = new JLabel("Chưa chọn");
        lblChatTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblChatTitle.setForeground(UITheme.TEXT_MAIN);

        lblChatStatus = new JLabel("● Đang trực tuyến");
        lblChatStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblChatStatus.setForeground(UITheme.ONLINE);

        names.add(lblChatTitle);
        names.add(lblChatStatus);
        userMeta.add(names, BorderLayout.CENTER);
        header.add(userMeta, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);

        IconButton btnFile = new IconButton("clip", "Gửi tệp tin");
        btnFile.addActionListener(e -> onAttach.run());
        IconButton btnClear = new IconButton("trash", "Xoá cuộc trò chuyện phía tôi");
        btnClear.addActionListener(e -> onClear.run());

        actions.add(btnFile);
        actions.add(btnClear);
        header.add(actions, BorderLayout.EAST);
        active.add(header, BorderLayout.NORTH);

        // 2. Danh sách tin nhắn
        chatMessagesPanel = new JPanel();
        chatMessagesPanel.setLayout(new BoxLayout(chatMessagesPanel, BoxLayout.Y_AXIS));
        chatMessagesPanel.setBackground(UITheme.BG_CHAT);
        chatMessagesPanel.setBorder(new EmptyBorder(14, 16, 14, 16));

        chatScroll = new JScrollPane(chatMessagesPanel);
        UITheme.configureSmoothScroll(chatScroll);
        chatScroll.setBorder(null);
        chatScroll.setBackground(UITheme.BG_CHAT);
        chatScroll.getViewport().setBackground(UITheme.BG_CHAT);
        chatScroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        chatScroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        active.add(chatScroll, BorderLayout.CENTER);

        // 3. Thanh nhập liệu
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
                new EmptyBorder(12, 20, 14, 20)
        ));

        JPanel pill = new JPanel(new BorderLayout(8, 0)) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.setColor(UITheme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g2.dispose();
            }
        };
        pill.setOpaque(false);
        pill.setBorder(new EmptyBorder(3, 6, 3, 6));

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        leftTools.setOpaque(false);

        IconButton clip = new IconButton("clip", "Đính kèm tệp");
        clip.addActionListener(e -> onAttach.run());

        btnVoiceRecord = new JButton("Ghi âm");
        btnVoiceRecord.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnVoiceRecord.setForeground(new Color(37, 99, 235));
        btnVoiceRecord.setBackground(new Color(239, 246, 255));
        btnVoiceRecord.setBorder(new EmptyBorder(6, 12, 6, 12));
        btnVoiceRecord.setFocusPainted(false);
        btnVoiceRecord.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVoiceRecord.setToolTipText("Nhấn để ghi âm tin nhắn thoại");
        btnVoiceRecord.addActionListener(e -> toggleVoiceRecording());

        btnVoiceCancel = new JButton("Hủy");
        btnVoiceCancel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnVoiceCancel.setForeground(new Color(71, 85, 105));
        btnVoiceCancel.setBackground(new Color(226, 232, 240));
        btnVoiceCancel.setBorder(new EmptyBorder(6, 10, 6, 10));
        btnVoiceCancel.setFocusPainted(false);
        btnVoiceCancel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVoiceCancel.setToolTipText("Hủy bản ghi âm hiện tại");
        btnVoiceCancel.setVisible(false);
        btnVoiceCancel.addActionListener(e -> cancelVoiceRecording());

        leftTools.add(clip);
        leftTools.add(btnVoiceRecord);
        leftTools.add(btnVoiceCancel);

        messageField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(UITheme.TEXT_MUTED);
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(isRecordingVoice ? "Đang thu âm từ micro..." : "Nhập tin nhắn... (Nhấn Enter để gửi)", getInsets().left + 3, y);
                    g2.dispose();
                }
            }
        };
        messageField.setOpaque(false);
        messageField.setBorder(new EmptyBorder(8, 12, 8, 12));
        messageField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) { messageField.repaint(); }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) { messageField.repaint(); }
        });
        messageField.addCaretListener(e -> {
            int avail = messageField.getWidth() - messageField.getInsets().left - messageField.getInsets().right;
            if (avail > 0) {
                FontMetrics fm = messageField.getFontMetrics(messageField.getFont());
                if (fm.stringWidth(messageField.getText()) <= avail) {
                    messageField.setScrollOffset(0);
                }
            }
        });

        btnSend = new SendButton();
        btnSend.addActionListener(e -> send(onSend));
        messageField.addActionListener(e -> send(onSend));

        messageField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { btnSend.setHasText(!messageField.getText().trim().isEmpty()); }
            public void removeUpdate(DocumentEvent e) { btnSend.setHasText(!messageField.getText().trim().isEmpty()); }
            public void changedUpdate(DocumentEvent e) { btnSend.setHasText(!messageField.getText().trim().isEmpty()); }
        });

        pill.add(leftTools, BorderLayout.WEST);
        pill.add(messageField, BorderLayout.CENTER);
        pill.add(btnSend, BorderLayout.EAST);
        bottom.add(pill, BorderLayout.CENTER);
        active.add(bottom, BorderLayout.SOUTH);

        return active;
    }

    public void setTargetOnlineStatus(boolean isOnline) {
        if (lblChatStatus != null) {
            if (isOnline) {
                lblChatStatus.setText("● Đang trực tuyến");
                lblChatStatus.setForeground(UITheme.ONLINE);
            } else {
                lblChatStatus.setText("● Ngoại tuyến");
                lblChatStatus.setForeground(new Color(156, 163, 175));
            }
        }
    }

    private void toggleVoiceRecording() {
        if (!isRecordingVoice) {
            boolean started = AudioRecorderService.startRecording();
            if (!started) {
                JOptionPane.showMessageDialog(this, "Không tìm thấy Microphone trên thiết bị!", "Lỗi ghi âm", JOptionPane.WARNING_MESSAGE);
                return;
            }
            isRecordingVoice = true;
            messageField.setEnabled(false);
            messageField.repaint();

            btnVoiceCancel.setVisible(true);
            btnVoiceRecord.setForeground(Color.WHITE);
            btnVoiceRecord.setBackground(new Color(220, 38, 38));
            btnVoiceRecord.setText("Gửi (00:01)");

            recordTimer = new Timer(500, e -> {
                int sec = AudioRecorderService.getElapsedSeconds();
                btnVoiceRecord.setText(String.format("Gửi (00:%02d)", sec));
            });
            recordTimer.start();
        } else {
            int durationSec = AudioRecorderService.getElapsedSeconds();
            if (recordTimer != null) recordTimer.stop();
            byte[] wavBytes = AudioRecorderService.stopRecordingAndGetWav();
            resetVoiceButtonsUI();

            if (wavBytes != null && wavBytes.length > 0 && onSendVoice != null) {
                onSendVoice.accept(wavBytes, durationSec);
            }
        }
    }

    private void cancelVoiceRecording() {
        if (recordTimer != null) recordTimer.stop();
        AudioRecorderService.cancelRecording();
        resetVoiceButtonsUI();
    }

    private void resetVoiceButtonsUI() {
        isRecordingVoice = false;
        messageField.setEnabled(true);
        messageField.repaint();
        btnVoiceCancel.setVisible(false);
        btnVoiceRecord.setForeground(new Color(37, 99, 235));
        btnVoiceRecord.setBackground(new Color(239, 246, 255));
        btnVoiceRecord.setText("Ghi âm");
    }

    private void send(Consumer<String> onSend) {
        String txt = messageField.getText().trim();
        if (!txt.isEmpty()) {
            onSend.accept(txt);
            messageField.setText("");
            messageField.setScrollOffset(0);
        }
    }

    public void selectChat(String username) {
        if (isRecordingVoice) {
            cancelVoiceRecording();
        }
        AudioRecorderService.stopPlayback();
        if (username == null) {
            cardLayout.show(this, "EMPTY");
        } else {
            headerAvatar.setUserName(username);
            lblChatTitle.setText(username);
            cardLayout.show(this, "CHAT");
            messageField.requestFocus();
        }
    }

    public void displayHistory(List<ChatMessage> history) {
        chatMessagesPanel.removeAll();
        if (history != null) {
            for (ChatMessage msg : history) {
                chatMessagesPanel.add(buildMessageRow(msg));
                chatMessagesPanel.add(Box.createVerticalStrut(10));
            }
        }
        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();
        scrollToBottom();
    }

    public void appendBubble(ChatMessage msg) {
        chatMessagesPanel.add(buildMessageRow(msg));
        chatMessagesPanel.add(Box.createVerticalStrut(10));
        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();
        scrollToBottom();
    }

    private JComponent buildMessageRow(ChatMessage msg) {
        if (msg.isVoiceMessage() && !msg.isRecalled()) {
            return new MessengerVoiceBubble(msg, this, onRecallMessage);
        }
        return MessageBubbleFactory.createBubble(msg, this, onRecallMessage);
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> chatScroll.getVerticalScrollBar().setValue(chatScroll.getVerticalScrollBar().getMaximum()));
    }

    private static class MessengerVoiceBubble extends JPanel {
        private final ChatMessage msg;
        private final int[] waveHeights;
        private boolean isPlaying = false;
        private double progress = 0.0;
        private final JLabel lblDuration;
        private final JComponent waveCanvas;
        private final JButton btnPlayPause;

        public MessengerVoiceBubble(ChatMessage msg, Component parent, Consumer<ChatMessage> onRecall) {
            this.msg = msg;
            boolean isMe = msg.isMe();

            this.waveHeights = new int[28];
            Random rand = new Random(msg.getAudioData() != null ? msg.getAudioData().length : 42);
            for (int i = 0; i < waveHeights.length; i++) {
                waveHeights[i] = 6 + rand.nextInt(15);
            }

            setLayout(new FlowLayout(isMe ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
            setOpaque(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

            JPanel bubble = new JPanel(new BorderLayout(10, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(isMe ? new Color(0, 132, 255) : Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                    if (!isMe) {
                        g2.setColor(UITheme.BORDER);
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                    }
                    g2.dispose();
                }
            };
            bubble.setOpaque(false);
            bubble.setBorder(new EmptyBorder(8, 10, 8, 14));

            btnPlayPause = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();

                    g2.setColor(isMe ? Color.WHITE : new Color(0, 132, 255));
                    g2.fillOval(0, 0, w, h);

                    g2.setColor(isMe ? new Color(0, 132, 255) : Color.WHITE);
                    if (!isPlaying) {
                        int[] xPoints = {w / 2 - 3, w / 2 - 3, w / 2 + 6};
                        int[] yPoints = {h / 2 - 6, h / 2 + 6, h / 2};
                        g2.fillPolygon(xPoints, yPoints, 3);
                    } else {
                        g2.fillRoundRect(w / 2 - 5, h / 2 - 6, 3, 12, 2, 2);
                        g2.fillRoundRect(w / 2 + 2, h / 2 - 6, 3, 12, 2, 2);
                    }
                    g2.dispose();
                }
            };
            btnPlayPause.setPreferredSize(new Dimension(34, 34));
            btnPlayPause.setContentAreaFilled(false);
            btnPlayPause.setBorderPainted(false);
            btnPlayPause.setFocusPainted(false);
            btnPlayPause.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnPlayPause.setToolTipText("Nghe / Dừng tin nhắn thoại");

            waveCanvas = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    int count = waveHeights.length;
                    int barWidth = 3;
                    int gap = 3;
                    int startX = 2;
                    int midY = getHeight() / 2;

                    for (int i = 0; i < count; i++) {
                        double barRatio = (double) i / count;
                        boolean active = isPlaying && (barRatio <= progress);

                        if (isMe) {
                            g2.setColor(active ? Color.WHITE : new Color(255, 255, 255, 115));
                        } else {
                            g2.setColor(active ? new Color(0, 132, 255) : new Color(203, 213, 225));
                        }

                        int bh = waveHeights[i];
                        int x = startX + i * (barWidth + gap);
                        g2.fillRoundRect(x, midY - bh / 2, barWidth, bh, 3, 3);
                    }
                    g2.dispose();
                }
            };
            waveCanvas.setPreferredSize(new Dimension(172, 28));
            waveCanvas.setCursor(new Cursor(Cursor.HAND_CURSOR));
            waveCanvas.setToolTipText("Nhấn để tua đến vị trí này");
            waveCanvas.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (isPlaying) {
                        double ratio = (double) e.getX() / waveCanvas.getWidth();
                        progress = Math.max(0.0, Math.min(1.0, ratio));
                        AudioRecorderService.seekTo(progress);
                        waveCanvas.repaint();
                    }
                }
            });

            int totalSec = Math.max(1, msg.getAudioDurationSec());
            lblDuration = new JLabel(String.format("00:%02d", totalSec));
            lblDuration.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblDuration.setForeground(isMe ? Color.WHITE : new Color(71, 85, 105));

            btnPlayPause.addActionListener(e -> {
                if (isPlaying) {
                    AudioRecorderService.stopPlayback();
                } else {
                    isPlaying = true;
                    progress = 0.0;
                    btnPlayPause.repaint();
                    waveCanvas.repaint();

                    AudioRecorderService.playWav(
                            msg.getAudioData(),
                            ratio -> {
                                this.progress = ratio;
                                int currentSec = (int) Math.round(ratio * totalSec);
                                lblDuration.setText(String.format("00:%02d / 00:%02d", currentSec, totalSec));
                                waveCanvas.repaint();
                            },
                            () -> {
                                this.isPlaying = false;
                                this.progress = 0.0;
                                lblDuration.setText(String.format("00:%02d", totalSec));
                                btnPlayPause.repaint();
                                waveCanvas.repaint();
                            }
                    );
                }
            });

            bubble.add(btnPlayPause, BorderLayout.WEST);
            bubble.add(waveCanvas, BorderLayout.CENTER);
            bubble.add(lblDuration, BorderLayout.EAST);

            if (msg.isMe() && onRecall != null && msg.getId() != null && !msg.getId().isEmpty()) {
                JPopupMenu popup = new JPopupMenu();
                JMenuItem itemRecall = new JMenuItem("Thu hồi tin nhắn");
                itemRecall.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                itemRecall.addActionListener(e -> {
                    int confirm = JOptionPane.showConfirmDialog(
                            parent,
                            "Thu hồi tin nhắn với mọi người ?",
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
                waveCanvas.addMouseListener(popupListener);
                lblDuration.addMouseListener(popupListener);
            }

            rowAddWithTime(bubble, isMe, msg.time());
        }

        private void rowAddWithTime(JPanel bubble, boolean isMe, String timeText) {
            JPanel wrapper = new JPanel();
            wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
            wrapper.setOpaque(false);

            bubble.setAlignmentX(isMe ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
            wrapper.add(bubble);

            JLabel lblTime = new JLabel(timeText != null ? timeText : "");
            lblTime.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            lblTime.setForeground(UITheme.TEXT_MUTED);
            lblTime.setBorder(new EmptyBorder(2, 6, 0, 6));
            lblTime.setAlignmentX(isMe ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
            wrapper.add(lblTime);

            add(wrapper);
        }
    }
}