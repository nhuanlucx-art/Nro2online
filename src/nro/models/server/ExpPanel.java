package nro.models.server;

import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Điều chỉnh EXP trong phiên hiện tại. Mọi thao tác giao diện chạy trên EDT. */
final class ExpPanel extends JPanel {
    private static final Color INK = new Color(19, 43, 63);
    private static final Color TEAL = new Color(0, 112, 95);
    private static final Color PALE = new Color(232, 241, 245);
    private static JFrame window;
    private final JLabel current = label("", 34, Color.WHITE);
    private final JLabel status = label("Áp dụng ngay từ đòn đánh tiếp theo.", 14, TEAL);
    private final JTextField custom = new JTextField(5);
    private final JButton[] presets = new JButton[10];

    static void open() {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Không có màn hình để mở bảng EXP.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            if (window == null) {
                window = new JFrame("Điều chỉnh EXP • Cổng " + ServerManager.PORT);
                window.setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
                window.setContentPane(new ExpPanel());
                window.setResizable(false);
                window.pack();
                window.setLocationByPlatform(true);
            }
            window.setState(Frame.NORMAL);
            window.setVisible(true);
            window.toFront();
        });
    }

    ExpPanel() {
        super(new BorderLayout(0, 16));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(18, 20, 18, 20));
        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        header.setBackground(INK);
        header.add(label("EXP đánh quái", 19, Color.WHITE), BorderLayout.WEST);
        header.add(current, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 5, 8, 8));
        grid.setOpaque(false);
        for (int i = 0; i < presets.length; i++) {
            int rate = i + 1;
            JButton preset = button("x" + rate);
            preset.addActionListener(e -> apply(rate));
            presets[i] = preset;
            grid.add(preset);
        }
        add(grid, BorderLayout.CENTER);

        JPanel footer = new JPanel(new GridLayout(0, 1, 0, 3));
        footer.setOpaque(false);
        JPanel entry = new JPanel(new BorderLayout(10, 0));
        entry.setOpaque(false);
        entry.add(label("Tùy chọn (1–127)", 14, INK), BorderLayout.WEST);
        custom.setHorizontalAlignment(JTextField.CENTER);
        custom.setFont(current.getFont().deriveFont(16f));
        custom.getAccessibleContext().setAccessibleName("Hệ số EXP");
        custom.addActionListener(e -> applyCustom());
        entry.add(custom, BorderLayout.CENTER);
        JButton submit = button("Áp dụng");
        submit.setBackground(TEAL);
        submit.setForeground(Color.WHITE);
        submit.addActionListener(e -> applyCustom());
        entry.add(submit, BorderLayout.EAST);
        footer.add(entry);
        footer.add(status);
        footer.add(label("Khởi động lại sẽ dùng EXP trong Config.properties.", 13, INK));
        footer.add(label("Đóng bảng vẫn chạy server. Gõ exp trong console để mở lại.", 13, INK));
        add(footer, BorderLayout.SOUTH);
        refresh();
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", size > 13 ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 16));
        button.setBorder(new EmptyBorder(9, 12, 9, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void applyCustom() {
        try {
            int rate = Integer.parseInt(custom.getText().trim());
            if (rate >= 1 && rate <= Byte.MAX_VALUE) {
                apply(rate);
                return;
            }
        } catch (NumberFormatException ignored) {
            // Dùng chung hướng dẫn cho số sai định dạng và ngoài phạm vi.
        }
        status.setForeground(new Color(174, 45, 44));
        status.setText("Nhập số nguyên từ 1 đến 127. EXP vẫn là " + current.getText() + ".");
        custom.selectAll();
        custom.requestFocusInWindow();
    }

    private void apply(int rate) {
        Manager.RATE_EXP_SERVER = (byte) rate;
        refresh();
        status.setForeground(TEAL);
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        status.setText("Đã áp dụng EXP x" + rate + " lúc " + time);
        System.out.println(status.getText());
    }

    private void refresh() {
        int rate = Manager.RATE_EXP_SERVER;
        current.setText("x" + rate);
        custom.setText(String.valueOf(rate));
        for (int i = 0; i < presets.length; i++) {
            boolean selected = rate == i + 1;
            presets[i].setBackground(selected ? TEAL : PALE);
            presets[i].setForeground(selected ? Color.WHITE : INK);
        }
    }
}
