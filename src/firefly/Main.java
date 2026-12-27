package firefly;

import firefly.ui.ForestPanel;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import javax.swing.*;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("图形界面需要桌面环境。无显示器时可运行 test 目录中的自动测试。");
            return;
        }
        SwingUtilities.invokeLater(Main::open);
    }

    private static void open() {
        Path directory = Path.of(System.getProperty("user.home"), ".firefly-watch");
        ForestPanel game = new ForestPanel(directory);
        JFrame window = new JFrame("萤火守夜人");
        window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        window.setContentPane(game);
        window.pack();
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        double scale = Math.min(1.0, Math.min((screen.width-28.0)/window.getWidth(),
                (screen.height-28.0)/window.getHeight()));
        window.setSize((int)(scale*window.getWidth()),(int)(scale*window.getHeight()));
        window.setMinimumSize(new Dimension(Math.min(window.getWidth(),870),Math.min(window.getHeight(),555)));
        window.setLocationRelativeTo(null);
        WindowAdapter events = new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                game.close();
                window.dispose();
            }
            @Override public void windowIconified(WindowEvent e) {
                game.onMinimized();
            }
            @Override public void windowDeiconified(WindowEvent e) {
                game.onRestored();
            }
        };
        window.addWindowListener(events);
        window.setVisible(true);
        game.begin();
    }
}
