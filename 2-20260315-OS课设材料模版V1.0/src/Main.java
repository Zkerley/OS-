import javax.swing.*;

/**
 * 主程序入口
 * 启动GUI界面
 */
public class Main {
    public static void main(String[] args) {
        // 设置系统外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 忽略
        }

        // 在EDT线程中启动GUI
        SwingUtilities.invokeLater(() -> {
            new MainGUI();
        });
    }
}
