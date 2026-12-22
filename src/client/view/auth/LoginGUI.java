package client.view.auth;

import client.config.AppIcons;
import client.presenter.LoginPresenter;
import client.view.main.ITWorldMainFrame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class LoginGUI extends JFrame {
    private LoginPresenter presenter;

    // Trạng thái hiện tại: true = Đăng nhập, false = Đăng ký
    private boolean isLoginMode = true;

    // Design System
    private static final Color COLOR_PRIMARY = new Color(37, 99, 235);       // #2563EB
    private static final Color COLOR_PRIMARY_HOVER = new Color(29, 78, 216); // #1D4ED8
    private static final Color COLOR_BG = new Color(248, 250, 252);          // #F8FAFC
    private static final Color COLOR_BORDER = new Color(226, 232, 240);      // #E2E8F0
    private static final Color COLOR_TEXT_MAIN = new Color(15, 23, 42);      // #0F172A
    private static final Color COLOR_TEXT_MUTED = new Color(100, 116, 139);  // #64748B

    // Các thành phần UI Đăng nhập
    private ModernInput txtLoginUser;
    private ModernPasswordInput txtLoginPass;
    private ModernButton btnLoginSubmit;

    // Các thành phần UI Đăng ký
    private ModernInput txtRegUser;
    private ModernPasswordInput txtRegPass;
    private ModernPasswordInput txtRegConfirmPass;
    private ModernInput txtRegFullName;
    private JComboBox<String> cbRegLevel;
    private ModernButton btnRegSubmit;

    // Tabs & Thông báo
    private JButton tabLogin;
    private JButton tabRegister;
    private JPanel formContainer;
    private CardLayout formCardLayout;
    private AlertBanner alertBanner;
    private JLabel lblServerConfig;

    public LoginGUI() {
        this(null);
    }

    public LoginGUI(LoginPresenter presenter) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        this.presenter = (presenter != null) ? presenter : new LoginPresenter(this);
        this.presenter.setView(this);

        setTitle("IT World • Nền tảng Cộng đồng Lập trình viên");
        setIconImage(AppIcons.getAppLogoImage(64));
        setSize(450, 720);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(COLOR_BG);

        initUI();
    }

    public void setPresenter(LoginPresenter presenter) {
        this.presenter = presenter;
        this.presenter.setView(this);
        if (lblServerConfig != null && presenter != null) {
            updateServerConfigLabel(presenter.getServerIp());
        }
    }

    private void initUI() {
        JPanel mainCard = new JPanel();
        mainCard.setLayout(new BoxLayout(mainCard, BoxLayout.Y_AXIS));
        mainCard.setBackground(Color.WHITE);
        mainCard.setBorder(new EmptyBorder(26, 36, 22, 36));

        // 1. Logo Brand Badge Vector
        JComponent lblLogo = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                AppIcons.drawLogo(g2, 0, 0, getWidth());
                g2.dispose();
            }
        };
        lblLogo.setPreferredSize(new Dimension(54, 54));
        lblLogo.setMaximumSize(new Dimension(54, 54));
        lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 2. Tiêu đề
        JLabel lblTitle = new JLabel("IT World", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblTitle.setForeground(COLOR_TEXT_MAIN);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Cộng đồng Chia sẻ Mã nguồn & Lập trình viên", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(COLOR_TEXT_MUTED);
        lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 3. Thanh gạt Chế độ Đăng nhập / Đăng ký
        JPanel tabSwitcher = new JPanel(new GridLayout(1, 2, 10, 0));
        tabSwitcher.setOpaque(false);
        tabSwitcher.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        tabSwitcher.setAlignmentX(Component.CENTER_ALIGNMENT);

        tabLogin = createTabButton("Đăng nhập", true);
        tabRegister = createTabButton("Đăng ký tài khoản", false);

        tabLogin.addActionListener(e -> switchMode(true));
        tabRegister.addActionListener(e -> switchMode(false));

        tabSwitcher.add(tabLogin);
        tabSwitcher.add(tabRegister);

        // 4. Alert Banner
        alertBanner = new AlertBanner();
        alertBanner.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 5. Container biểu mẫu chuyển đổi động (CardLayout)
        formCardLayout = new CardLayout();
        formContainer = new JPanel(formCardLayout);
        formContainer.setOpaque(false);
        formContainer.setAlignmentX(Component.CENTER_ALIGNMENT);

        formContainer.add(createLoginForm(), "LOGIN");
        formContainer.add(createRegisterForm(), "REGISTER");

        // 6. Cấu hình máy chủ IP
        String ip = (presenter != null) ? presenter.getServerIp() : "127.0.0.1";
        lblServerConfig = new JLabel("● Máy chủ: " + ip + " (Bấm để đổi IP)", SwingConstants.CENTER);
        lblServerConfig.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblServerConfig.setForeground(new Color(100, 116, 139));
        lblServerConfig.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblServerConfig.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblServerConfig.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                promptChangeServerIp();
            }
        });

        mainCard.add(lblLogo);
        mainCard.add(Box.createVerticalStrut(8));
        mainCard.add(lblTitle);
        mainCard.add(Box.createVerticalStrut(2));
        mainCard.add(lblSub);
        mainCard.add(Box.createVerticalStrut(18));
        mainCard.add(tabSwitcher);
        mainCard.add(Box.createVerticalStrut(10));
        mainCard.add(alertBanner);
        mainCard.add(Box.createVerticalStrut(6));
        mainCard.add(formContainer);
        mainCard.add(Box.createVerticalGlue());
        mainCard.add(Box.createVerticalStrut(10));
        mainCard.add(lblServerConfig);

        add(mainCard);
    }

    private JPanel createLoginForm() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        p.add(createFieldHeader("TÊN TÀI KHOẢN"));
        p.add(Box.createVerticalStrut(5));
        txtLoginUser = new ModernInput("user", "Nhập username của bạn", "");
        p.add(txtLoginUser);
        p.add(Box.createVerticalStrut(14));

        p.add(createFieldHeader("MẬT KHẨU"));
        p.add(Box.createVerticalStrut(5));
        txtLoginPass = new ModernPasswordInput("lock", "Nhập mật khẩu");
        p.add(txtLoginPass);
        p.add(Box.createVerticalStrut(22));

        btnLoginSubmit = new ModernButton("Đăng nhập vào hệ thống");
        btnLoginSubmit.addActionListener(e -> processLogin());
        txtLoginPass.addActionListener(e -> processLogin());
        txtLoginUser.addActionListener(e -> processLogin());
        p.add(btnLoginSubmit);

        return p;
    }

    private JPanel createRegisterForm() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        p.add(createFieldHeader("TÊN TÀI KHOẢN"));
        p.add(Box.createVerticalStrut(4));
        txtRegUser = new ModernInput("user", "Tên đăng nhập (vd: alex_dev)", "");
        p.add(txtRegUser);
        p.add(Box.createVerticalStrut(10));

        p.add(createFieldHeader("HỌ VÀ TÊN HIỂN THỊ"));
        p.add(Box.createVerticalStrut(4));
        txtRegFullName = new ModernInput("name", "Họ và tên của bạn", "");
        p.add(txtRegFullName);
        p.add(Box.createVerticalStrut(10));

        p.add(createFieldHeader("TRÌNH ĐỘ / VỊ TRÍ IT"));
        p.add(Box.createVerticalStrut(4));
        String[] levels = {
                "Sinh viên IT / Thực tập sinh",
                "Fresher Developer",
                "Junior Developer",
                "Middle Developer",
                "Senior Developer",
                "Tech Lead",
                "Solution Architect",
                "DevOps / Cloud Engineer",
                "Khác"
        };
        cbRegLevel = createStyledComboBox(levels);
        p.add(cbRegLevel);
        p.add(Box.createVerticalStrut(10));

        p.add(createFieldHeader("MẬT KHẨU"));
        p.add(Box.createVerticalStrut(4));
        txtRegPass = new ModernPasswordInput("lock", "Mật khẩu bảo mật");
        p.add(txtRegPass);
        p.add(Box.createVerticalStrut(10));

        p.add(createFieldHeader("XÁC NHẬN MẬT KHẨU"));
        p.add(Box.createVerticalStrut(4));
        txtRegConfirmPass = new ModernPasswordInput("lock", "Nhập lại mật khẩu");
        p.add(txtRegConfirmPass);
        p.add(Box.createVerticalStrut(18));

        btnRegSubmit = new ModernButton("Tạo tài khoản ngay");
        btnRegSubmit.addActionListener(e -> processRegister());
        p.add(btnRegSubmit);

        return p;
    }

    private JComboBox<String> createStyledComboBox(String[] items) {
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cb.setForeground(COLOR_TEXT_MAIN);
        cb.setBackground(new Color(248, 250, 252));
        cb.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cb.setPreferredSize(new Dimension(0, 38));
        cb.setAlignmentX(Component.LEFT_ALIGNMENT);
        cb.setFocusable(false);
        cb.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cb.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(2, 8, 2, 6)
        ));

        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setBorder(new EmptyBorder(6, 10, 6, 10));
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                if (isSelected) {
                    lbl.setBackground(new Color(239, 246, 255));
                    lbl.setForeground(COLOR_PRIMARY);
                } else {
                    lbl.setBackground(Color.WHITE);
                    lbl.setForeground(COLOR_TEXT_MAIN);
                }
                return lbl;
            }
        });
        return cb;
    }

    private JButton createTabButton(String title, boolean active) {
        JButton btn = new JButton(title);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        setTabStyle(btn, active);
        return btn;
    }

    private void setTabStyle(JButton btn, boolean active) {
        if (active) {
            btn.setForeground(COLOR_PRIMARY);
            btn.setBackground(new Color(239, 246, 255));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(191, 219, 254), 1, true),
                    new EmptyBorder(8, 12, 8, 12)
            ));
        } else {
            btn.setForeground(COLOR_TEXT_MUTED);
            btn.setBackground(new Color(248, 250, 252));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                    new EmptyBorder(8, 12, 8, 12)
            ));
        }
    }

    private void switchMode(boolean login) {
        this.isLoginMode = login;
        alertBanner.hideAlert();
        setTabStyle(tabLogin, login);
        setTabStyle(tabRegister, !login);
        formCardLayout.show(formContainer, login ? "LOGIN" : "REGISTER");
    }

    private void promptChangeServerIp() {
        String currentIp = (presenter != null) ? presenter.getServerIp() : "127.0.0.1";
        String newIp = JOptionPane.showInputDialog(this,
                "Nhập địa chỉ IP của máy chủ Server:\n(Để nguyên 127.0.0.1 nếu chạy cùng máy, hoặc nhập IP mạng LAN của máy bạn bè)",
                currentIp);
        if (newIp != null && !newIp.trim().isEmpty() && presenter != null) {
            presenter.setServerIp(newIp);
        }
    }

    public void updateServerConfigLabel(String serverIp) {
        lblServerConfig.setText("● Máy chủ: " + serverIp + " (Bấm để đổi IP)");
    }

    // =========================================================
    // XỬ LÝ ĐĂNG NHẬP & ĐĂNG KÝ THÔNG QUA PRESENTER
    // =========================================================

    private void processLogin() {
        String username = txtLoginUser.getText().trim();
        String password = new String(txtLoginPass.getPassword()).trim();
        if (presenter != null) {
            presenter.handleLogin(username, password);
        }
    }

    private void processRegister() {
        String username = txtRegUser.getText().trim();
        String fullName = txtRegFullName.getText().trim();
        String itLevel = (String) cbRegLevel.getSelectedItem();
        String password = new String(txtRegPass.getPassword()).trim();
        String confirmPass = new String(txtRegConfirmPass.getPassword()).trim();

        if (presenter != null) {
            presenter.handleRegister(username, fullName, itLevel, password, confirmPass);
        }
    }

    public void setLoading(boolean loading) {
        if (isLoginMode) {
            btnLoginSubmit.setLoading(loading);
        } else {
            btnRegSubmit.setLoading(loading);
        }
    }

    public void showError(String message) {
        alertBanner.showAlert(message, true);
    }

    public void showSuccess(String message) {
        alertBanner.showAlert(message, false);
    }

    public void hideAlert() {
        alertBanner.hideAlert();
    }

    public void onLoginSuccess(Socket socket, ObjectOutputStream out, ObjectInputStream in, String username, int peerPort) {
        try {
            new ITWorldMainFrame(socket, out, in, username, peerPort).setVisible(true);
            this.dispose();
        } catch (Throwable t) {
            t.printStackTrace();
            setLoading(false);
            showError("Lỗi khởi chạy giao diện: " + t.getMessage());
        }
    }

    public void onRegisterSuccess(String username, String password) {
        JOptionPane.showMessageDialog(this,
                "Chúc mừng! Bạn đã đăng ký tài khoản @" + username + " thành công.\nHãy đăng nhập để trải nghiệm IT World!",
                "Đăng ký thành công", JOptionPane.INFORMATION_MESSAGE);
        txtLoginUser.setText(username);
        txtLoginPass.setText(password);
        switchMode(true);
    }

    private JLabel createFieldHeader(String title) {
        JLabel l = new JLabel(title);
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setForeground(COLOR_TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    // =========================================================
    // CÁC COMPONENT CUSTOM GIAO DIỆN
    // =========================================================

    static class ModernInput extends JTextField {
        private final String icon;
        private final String placeholder;

        public ModernInput(String icon, String placeholder, String initialText) {
            super(initialText);
            this.icon = icon;
            this.placeholder = placeholder;
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(COLOR_TEXT_MAIN);
            setBorder(new EmptyBorder(8, 38, 8, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(260, 40));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setOpaque(false);
            if (initialText != null && !initialText.isEmpty()) {
                SwingUtilities.invokeLater(() -> {
                    setCaretPosition(0);
                    setScrollOffset(0);
                });
            }
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
                @Override
                public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
            });
            addCaretListener(e -> ensureStartVisible());
        }

        private void ensureStartVisible() {
            int avail = getWidth() - getInsets().left - getInsets().right;
            if (avail > 0) {
                FontMetrics fm = getFontMetrics(getFont());
                if (fm.stringWidth(getText()) <= avail) {
                    setScrollOffset(0);
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(isFocusOwner() ? Color.WHITE : new Color(248, 250, 252));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

            g2.setColor(isFocusOwner() ? COLOR_PRIMARY : COLOR_BORDER);
            g2.setStroke(new BasicStroke(isFocusOwner() ? 1.5f : 1.0f));
            g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);

            if (icon != null) {
                Color c = isFocusOwner() ? COLOR_PRIMARY : new Color(148, 163, 184);
                AppIcons.drawInputIcon(g2, icon, 12, getHeight() / 2, c);
            }
            g2.dispose();

            super.paintComponent(g);

            if (getText().isEmpty() && !isFocusOwner() && placeholder != null) {
                Graphics2D p2 = (Graphics2D) g.create();
                p2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                p2.setFont(getFont());
                p2.setColor(new Color(148, 163, 184));
                FontMetrics fm = p2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                p2.drawString(placeholder, getInsets().left + 3, y);
                p2.dispose();
            }
        }
    }

    static class ModernPasswordInput extends JPasswordField {
        private final String icon;
        private final String placeholder;

        public ModernPasswordInput(String icon, String placeholder) {
            this.icon = icon;
            this.placeholder = placeholder;
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(COLOR_TEXT_MAIN);
            setBorder(new EmptyBorder(8, 38, 8, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(260, 40));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setOpaque(false);
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
                @Override
                public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
            });
            addCaretListener(e -> ensureStartVisible());
        }

        private void ensureStartVisible() {
            int avail = getWidth() - getInsets().left - getInsets().right;
            if (avail > 0) {
                FontMetrics fm = getFontMetrics(getFont());
                if (fm.stringWidth(String.valueOf(getPassword())) <= avail) {
                    setScrollOffset(0);
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(isFocusOwner() ? Color.WHITE : new Color(248, 250, 252));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

            g2.setColor(isFocusOwner() ? COLOR_PRIMARY : COLOR_BORDER);
            g2.setStroke(new BasicStroke(isFocusOwner() ? 1.5f : 1.0f));
            g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);

            if (icon != null) {
                Color c = isFocusOwner() ? COLOR_PRIMARY : new Color(148, 163, 184);
                AppIcons.drawInputIcon(g2, icon, 12, getHeight() / 2, c);
            }
            g2.dispose();

            super.paintComponent(g);

            if (getPassword().length == 0 && !isFocusOwner() && placeholder != null) {
                Graphics2D p2 = (Graphics2D) g.create();
                p2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                p2.setFont(getFont());
                p2.setColor(new Color(148, 163, 184));
                FontMetrics fm = p2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                p2.drawString(placeholder, getInsets().left + 3, y);
                p2.dispose();
            }
        }
    }

    static class ModernButton extends JButton {
        private boolean loading = false;

        public ModernButton(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(0, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        public void setLoading(boolean loading) {
            this.loading = loading;
            setEnabled(!loading);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if (loading) {
                g2.setColor(new Color(147, 197, 253));
            } else if (getModel().isPressed()) {
                g2.setColor(new Color(29, 78, 216));
            } else if (getModel().isRollover()) {
                g2.setColor(COLOR_PRIMARY_HOVER);
            } else {
                g2.setColor(COLOR_PRIMARY);
            }
            g2.fillRoundRect(0, 0, w, h, 10, 10);

            g2.setFont(getFont());
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();

            String display = loading ? "Đang xử lý kết nối..." : getText();
            int tx = (w - fm.stringWidth(display)) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(display, tx, ty);

            g2.dispose();
        }
    }

    static class AlertBanner extends JPanel {
        private JLabel lblMsg;
        private boolean isError = true;

        public AlertBanner() {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(6, 12, 6, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            setAlignmentX(Component.CENTER_ALIGNMENT);
            setVisible(false);

            lblMsg = new JLabel("Cảnh báo", SwingConstants.CENTER);
            lblMsg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lblMsg.setForeground(new Color(220, 38, 38));
            add(lblMsg, BorderLayout.CENTER);
        }

        public void showAlert(String message, boolean error) {
            this.isError = error;
            setBackground(error ? new Color(254, 242, 242) : new Color(240, 253, 244));
            lblMsg.setForeground(error ? new Color(220, 38, 38) : new Color(22, 163, 74));
            lblMsg.setText(message);
            setVisible(true);
            revalidate();
            repaint();
        }

        public void hideAlert() {
            setVisible(false);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.setColor(isError ? new Color(254, 202, 202) : new Color(187, 247, 208));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginGUI().setVisible(true));
    }
}