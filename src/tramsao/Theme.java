package tramsao;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.text.JTextComponent;

final class Theme {
    static final Color BG = new Color(10, 16, 27);
    static final Color PANEL = new Color(17, 28, 44);
    static final Color LINE = new Color(49, 68, 91);
    static final Color TEXT = new Color(238, 246, 255);
    static final Color MUTED = new Color(168, 190, 211);
    static final Color ACCENT = new Color(98, 228, 217);
    static final Color GOLD = new Color(255, 200, 113);
    static final Color RED = new Color(255, 141, 141);
    static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
    static final Font MONO = new Font(Font.MONOSPACED, Font.BOLD, 13);

    static JLabel label(String value, int size, Color color, boolean bold) {
        JLabel label = new JLabel(value);
        label.setForeground(color);
        label.setFont(BODY.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static JPanel column(Component... items) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (Component item : items) {
            if (panel.getComponentCount() != 0) panel.add(Box.createVerticalStrut(12));
            if (item instanceof JComponent component) component.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(item);
        }
        return panel;
    }

    static JPanel grid(int columns, Component... items) {
        JPanel panel = new JPanel(new GridLayout(0, columns, 10, 10));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component item : items) panel.add(item);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        return panel;
    }

    static void card(JPanel panel) {
        panel.setOpaque(true);
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
    }

    static JButton button(String title, boolean primary, Runnable action) {
        JButton button = new JButton(title) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = primary ? ACCENT : PANEL;
                if (getModel().isPressed()) fill = fill.darker();
                else if (getModel().isRollover() || isFocusOwner()) fill = fill.brighter();
                if (!isEnabled()) fill = BG;
                g.setColor(fill);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
                g.setColor(isFocusOwner() ? TEXT : primary && isEnabled() ? ACCENT : LINE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
                if (isFocusOwner()) g.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 7, 7);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setForeground(primary ? BG : TEXT);
        button.setFont(BODY.deriveFont(Font.BOLD));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        Dimension natural = button.getPreferredSize();
        button.setPreferredSize(new Dimension(natural.width, Math.max(44, natural.height)));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> action.run());
        return button;
    }

    static JButton compactButton(String title, boolean primary, Runnable action) {
        JButton button = button(title, primary, action);
        button.setFont(BODY.deriveFont(Font.BOLD, 13f));
        button.setBorder(BorderFactory.createEmptyBorder(6, 11, 6, 11));
        button.setPreferredSize(null);
        Dimension natural = button.getPreferredSize();
        Dimension size = new Dimension(natural.width, Math.max(34, natural.height));
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
        return button;
    }

    static JTextArea text(String value) {
        JTextArea area = new JTextArea(value);
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(BODY);
        area.setForeground(MUTED);
        area.setFocusable(false);
        if (value.length() > 110) area.setRows(2);
        int height = area.getPreferredSize().height;
        area.setMinimumSize(new Dimension(0, height));
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return area;
    }

    static void field(JTextComponent component) {
        component.setForeground(TEXT);
        component.setCaretColor(TEXT);
        component.setBackground(BG);
        component.setSelectionColor(LINE);
        component.setFont(BODY);
        component.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(10, 13, 10, 13)));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
    }

    static JScrollPane scroll(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(PANEL);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private Theme() {}
}
