package client.view.chat;

import client.config.UITheme;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/**
 * Khung phát video trực tiếp ngay trong bong bóng tin nhắn Swing bằng JavaFX MediaView.
 * Sử dụng icon vẽ vector Graphics2D để không bao giờ bị lỗi font ô vuông trên Windows.
 */
public class InlineVideoPlayerPanel extends JPanel {
    private final File videoFile;
    private final String fileName;
    private final String timeText;
    private final boolean isMe;

    private JButton btnPlayPause;
    private JButton btnMute;
    private JSlider seekSlider;
    private JLabel lblTimeInfo;
    private MediaPlayer mediaPlayer;
    private boolean isPlaying = false;
    private boolean isMuted = false;
    private boolean userDraggingSlider = false;
    private boolean disposed = false;
    private Timer swingSyncTimer;

    public InlineVideoPlayerPanel(File videoFile, String fileName, String timeText, boolean isMe, Component parent) {
        this.videoFile = videoFile;
        this.fileName = fileName;
        this.timeText = timeText;
        this.isMe = isMe;

        setLayout(new BorderLayout(0, 0));
        setBackground(new Color(15, 23, 42));
        setBorder(BorderFactory.createLineBorder(isMe ? UITheme.PRIMARY : UITheme.BORDER, 1, true));
        setPreferredSize(new Dimension(340, 240));

        initUI(parent);
    }

    private void initUI(Component parent) {
        // 1. Màn hình phát video trực tiếp (JFXPanel nhúng trong Swing)
        JFXPanel jfxPanel = new JFXPanel();
        jfxPanel.setPreferredSize(new Dimension(340, 190));
        jfxPanel.setBackground(Color.BLACK);
        add(jfxPanel, BorderLayout.CENTER);

        // 2. Thanh điều khiển ngay dưới khung video
        JPanel controlBar = new JPanel(new BorderLayout(6, 4));
        controlBar.setBackground(new Color(30, 41, 59));
        controlBar.setBorder(new EmptyBorder(6, 10, 6, 10));

        JPanel topControls = new JPanel(new BorderLayout(8, 0));
        topControls.setOpaque(false);

        // Nút Play / Pause vẽ vector
        btnPlayPause = createVectorIconButton(28, 24, (g2, w, h) -> {
            g2.setColor(Color.WHITE);
            if (isPlaying) {
                // Icon Pause (2 thanh dọc)
                g2.fillRoundRect(w / 2 - 5, h / 2 - 5, 3, 10, 1, 1);
                g2.fillRoundRect(w / 2 + 2, h / 2 - 5, 3, 10, 1, 1);
            } else {
                // Icon Play (Tam giác)
                int[] xPts = {w / 2 - 4, w / 2 - 4, w / 2 + 6};
                int[] yPts = {h / 2 - 6, h / 2 + 6, h / 2};
                g2.fillPolygon(xPts, yPts, 3);
            }
        });
        btnPlayPause.setToolTipText("Phát / Tạm dừng");
        btnPlayPause.addActionListener(e -> togglePlayPause());

        seekSlider = new JSlider(0, 1000, 0);
        seekSlider.setOpaque(false);
        seekSlider.setCursor(new Cursor(Cursor.HAND_CURSOR));
        seekSlider.addChangeListener(e -> {
            if (seekSlider.getValueIsAdjusting()) {
                userDraggingSlider = true;
            } else if (userDraggingSlider) {
                userDraggingSlider = false;
                seekToRatio(seekSlider.getValue() / 1000.0);
            }
        });

        // Nút Loa (Bật / Tắt tiếng) vẽ vector
        btnMute = createVectorIconButton(28, 24, (g2, w, h) -> {
            g2.setColor(Color.WHITE);
            int cx = w / 2 - 2;
            int cy = h / 2;
            // Thân loa
            g2.fillRect(cx - 5, cy - 3, 4, 6);
            int[] xCone = {cx - 2, cx + 3, cx + 3, cx - 2};
            int[] yCone = {cy - 3, cy - 6, cy + 6, cy + 3};
            g2.fillPolygon(xCone, yCone, 4);

            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (isMuted) {
                g2.setColor(new Color(248, 113, 113));
                g2.drawLine(cx + 5, cy - 3, cx + 9, cy + 3);
                g2.drawLine(cx + 9, cy - 3, cx + 5, cy + 3);
            } else {
                g2.drawArc(cx + 3, cy - 4, 5, 8, -45, 90);
            }
        });
        btnMute.setToolTipText("Tắt / Bật tiếng");
        btnMute.addActionListener(e -> toggleMute());

        topControls.add(btnPlayPause, BorderLayout.WEST);
        topControls.add(seekSlider, BorderLayout.CENTER);
        topControls.add(btnMute, BorderLayout.EAST);
        controlBar.add(topControls, BorderLayout.NORTH);

        // Dòng tên file + thời gian + các nút mở rộng / thư mục
        JPanel footerMeta = new JPanel(new BorderLayout(6, 0));
        footerMeta.setOpaque(false);

        String shortName = (fileName != null && fileName.length() > 24)
                ? fileName.substring(0, 21) + "..."
                : (fileName != null ? fileName : "video.mp4");
        lblTimeInfo = new JLabel(shortName + " • " + timeText);
        lblTimeInfo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTimeInfo.setForeground(new Color(203, 213, 225));

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        rightBtns.setOpaque(false);

        // Nút Mở trình phát ngoài
        JButton btnOpenExt = new JButton("Mở");
        btnOpenExt.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnOpenExt.setForeground(Color.WHITE);
        btnOpenExt.setBackground(new Color(51, 65, 85));
        btnOpenExt.setBorder(new EmptyBorder(3, 9, 3, 9));
        btnOpenExt.setFocusPainted(false);
        btnOpenExt.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnOpenExt.setToolTipText("Mở bằng trình phát video");
        btnOpenExt.addActionListener(e -> {
            try {
                if (videoFile != null && videoFile.exists()) {
                    Desktop.getDesktop().open(videoFile);
                }
            } catch (Exception ignored) {}
        });

        // Nút Mở thư mục vẽ vector icon Folder
        JButton btnFolder = createVectorIconButton(26, 22, (g2, w, h) -> {
            g2.setColor(new Color(250, 204, 21));
            int x = (w - 14) / 2;
            int y = (h - 11) / 2;
            g2.fillRoundRect(x, y, 6, 3, 1, 1);
            g2.fillRoundRect(x, y + 2, 14, 9, 2, 2);
        });
        btnFolder.setToolTipText("Mở thư mục chứa file");
        btnFolder.addActionListener(e -> {
            try {
                File dir = (videoFile != null && videoFile.getParentFile() != null)
                        ? videoFile.getParentFile()
                        : new File("received_files");
                if (!dir.exists()) dir = new File(".");
                Desktop.getDesktop().open(dir);
            } catch (Exception ignored) {}
        });

        rightBtns.add(btnOpenExt);
        rightBtns.add(btnFolder);

        footerMeta.add(lblTimeInfo, BorderLayout.CENTER);
        footerMeta.add(rightBtns, BorderLayout.EAST);
        controlBar.add(footerMeta, BorderLayout.SOUTH);

        add(controlBar, BorderLayout.SOUTH);

        // Khởi tạo MediaPlayer trên JavaFX Application Thread
        Platform.runLater(() -> {
            try {
                Media media = new Media(videoFile.toURI().toString());
                mediaPlayer = new MediaPlayer(media);
                MediaView mediaView = new MediaView(mediaPlayer);
                mediaView.setFitWidth(340);
                mediaView.setFitHeight(190);
                mediaView.setPreserveRatio(true);

                StackPane root = new StackPane(mediaView);
                root.setStyle("-fx-background-color: #000000;");
                Scene scene = new Scene(root, 340, 190);
                jfxPanel.setScene(scene);

                mediaPlayer.setOnReady(() -> mediaPlayer.pause());

                mediaPlayer.setOnEndOfMedia(() -> {
                    mediaPlayer.stop();
                    SwingUtilities.invokeLater(() -> {
                        isPlaying = false;
                        btnPlayPause.repaint();
                        seekSlider.setValue(0);
                    });
                });

                SwingUtilities.invokeLater(this::startProgressSyncTimer);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
    }

    @FunctionalInterface
    private interface IconPainter {
        void paint(Graphics2D g2, int width, int height);
    }

    private JButton createVectorIconButton(int width, int height, IconPainter painter) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(71, 85, 105) : new Color(51, 65, 85));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                painter.paint(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(width, height));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void startProgressSyncTimer() {
        if (disposed) return;
        if (swingSyncTimer != null) {
            swingSyncTimer.stop();
        }
        swingSyncTimer = new Timer(200, e -> {
            if (disposed || mediaPlayer == null || userDraggingSlider) return;
            Platform.runLater(() -> {
                if (disposed || mediaPlayer == null) return;
                Duration cur = mediaPlayer.getCurrentTime();
                Duration tot = mediaPlayer.getTotalDuration();
                if (cur != null && tot != null && tot.toMillis() > 0) {
                    int val = (int) ((cur.toMillis() / tot.toMillis()) * 1000);
                    SwingUtilities.invokeLater(() -> {
                        if (!disposed) {
                            seekSlider.setValue(Math.min(1000, Math.max(0, val)));
                        }
                    });
                }
            });
        });
        swingSyncTimer.start();
    }

    @Override
    public void removeNotify() {
        disposed = true;
        if (swingSyncTimer != null) {
            swingSyncTimer.stop();
            swingSyncTimer = null;
        }
        MediaPlayer mp = mediaPlayer;
        mediaPlayer = null;
        if (mp != null) {
            Platform.runLater(() -> {
                try {
                    mp.stop();
                    mp.dispose();
                } catch (Exception ignored) {}
            });
        }
        super.removeNotify();
    }

    private void togglePlayPause() {
        if (mediaPlayer == null) return;
        final boolean shouldPlay = !isPlaying;
        Platform.runLater(() -> {
            if (shouldPlay) mediaPlayer.play();
            else mediaPlayer.pause();
        });
        isPlaying = shouldPlay;
        btnPlayPause.repaint();
    }

    private void toggleMute() {
        if (mediaPlayer == null) return;
        final boolean nextMute = !isMuted;
        Platform.runLater(() -> mediaPlayer.setMute(nextMute));
        isMuted = nextMute;
        btnMute.repaint();
    }

    private void seekToRatio(double ratio) {
        if (mediaPlayer == null) return;
        Platform.runLater(() -> {
            Duration tot = mediaPlayer.getTotalDuration();
            if (tot != null && tot.toMillis() > 0) {
                mediaPlayer.seek(Duration.millis(tot.toMillis() * ratio));
            }
        });
    }
}