package client;

import client.presenter.LoginPresenter;
import client.view.auth.LoginGUI;

import javax.swing.SwingUtilities;

/**
 * Điểm khởi chạy chính (Main Entry Point) của ứng dụng IT World Client
 */
public class MainClient {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            LoginGUI loginGUI = new LoginGUI();
            LoginPresenter presenter = new LoginPresenter(loginGUI);
            loginGUI.setPresenter(presenter);
            loginGUI.setVisible(true);
        });
    }
}
