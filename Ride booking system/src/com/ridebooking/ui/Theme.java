package com.ridebooking.ui;

import com.ridebooking.model.DriverStatus;
import com.ridebooking.model.RideStatus;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Centralized Design System for the Ride Booking Desktop Application.
 * Provides a cohesive light theme, rounded card panels, modern table styling,
 * status badge renderers, and crisp Java2D vector icons.
 */
public final class Theme {

    private Theme() {
    }

    // Light Theme Color Palette
    public static final Color BG_APP = new Color(244, 247, 251);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_SIDEBAR = Color.WHITE;
    public static final Color BG_INPUT = new Color(248, 250, 252);
    public static final Color BG_TABLE_ALT = new Color(249, 250, 252);
    public static final Color BG_TABLE_HEADER = new Color(241, 245, 249);

    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color PRIMARY_HOVER = new Color(29, 78, 216);
    public static final Color PRIMARY_SOFT = new Color(239, 246, 255);

    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color SUCCESS_SOFT = new Color(220, 252, 231);

    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color WARNING_SOFT = new Color(254, 243, 199);

    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color DANGER_SOFT = new Color(254, 226, 226);

    public static final Color PURPLE = new Color(124, 58, 237);
    public static final Color PURPLE_SOFT = new Color(237, 233, 254);

    public static final Color TEAL = new Color(13, 148, 136);
    public static final Color TEAL_SOFT = new Color(204, 251, 241);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color BORDER_INPUT = new Color(203, 213, 225);

    // Typography (Segoe UI renders ₹ cleanly on Windows)
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_CARD_VALUE = new Font("Segoe UI", Font.BOLD, 24);
    public static final Font FONT_CARD_LABEL = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 13);

    /**
     * Custom JPanel that renders rounded corners and a subtle border.
     * Demonstrates Polymorphism by overriding paintComponent(Graphics).
     */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color borderColor;

        public RoundedPanel(int radius) {
            this(radius, BG_CARD, BORDER);
        }

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.borderColor = borderColor;
            setBackground(bgColor);
            setOpaque(false);
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, radius, radius));
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Reusable KPI statistic card for Dashboard and Reports.
     */
    public static class StatCard extends RoundedPanel {
        private final JLabel valueLabel;
        private final JLabel subtitleLabel;

        public StatCard(String title, String initialValue, String subtitle, Color accentColor, Color softBg) {
            super(16, BG_CARD, BORDER);
            setLayout(new BorderLayout(10, 8));
            setBorder(new EmptyBorder(16, 18, 16, 18));

            JPanel topRow = new JPanel(new BorderLayout(8, 0));
            topRow.setOpaque(false);

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(FONT_CARD_LABEL);
            titleLabel.setForeground(TEXT_SECONDARY);

            JPanel dotBadge = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(softBg);
                    g2.fillOval(0, 0, 26, 26);
                    g2.setColor(accentColor);
                    g2.fillOval(8, 8, 10, 10);
                    g2.dispose();
                }
            };
            dotBadge.setOpaque(false);
            dotBadge.setPreferredSize(new Dimension(26, 26));

            topRow.add(titleLabel, BorderLayout.CENTER);
            topRow.add(dotBadge, BorderLayout.EAST);

            valueLabel = new JLabel(initialValue);
            valueLabel.setFont(FONT_CARD_VALUE);
            valueLabel.setForeground(TEXT_PRIMARY);

            subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(FONT_SMALL);
            subtitleLabel.setForeground(accentColor);

            add(topRow, BorderLayout.NORTH);
            add(valueLabel, BorderLayout.CENTER);
            add(subtitleLabel, BorderLayout.SOUTH);
        }

        public void updateCard(String value, String subtitle) {
            valueLabel.setText(value);
            subtitleLabel.setText(subtitle);
        }
    }

    /**
     * Builds a modern header panel with title, subtitle, and optional right-side component.
     */
    public static JPanel createPageHeader(String title, String subtitle, Component rightComponent) {
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        JPanel textCol = new JPanel(new BorderLayout(0, 4));
        textCol.setOpaque(false);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(FONT_TITLE);
        titleLbl.setForeground(TEXT_PRIMARY);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(FONT_SUBTITLE);
        subLbl.setForeground(TEXT_SECONDARY);

        textCol.add(titleLbl, BorderLayout.NORTH);
        textCol.add(subLbl, BorderLayout.SOUTH);
        header.add(textCol, BorderLayout.CENTER);

        if (rightComponent != null) {
            header.add(rightComponent, BorderLayout.EAST);
        }
        return header;
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY, PRIMARY_HOVER, Color.WHITE);
    }

    public static JButton createSuccessButton(String text) {
        return createStyledButton(text, SUCCESS, new Color(21, 128, 61), Color.WHITE);
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER, new Color(185, 28, 28), Color.WHITE);
    }

    public static JButton createWarningButton(String text) {
        return createStyledButton(text, WARNING, new Color(180, 83, 9), Color.WHITE);
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(BORDER_INPUT);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BUTTON);
        btn.setForeground(TEXT_PRIMARY);
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(BG_TABLE_HEADER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(Color.WHITE);
            }
        });
        return btn;
    }

    private static JButton createStyledButton(String text, Color bg, Color hover, Color fg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? getBackground() : new Color(148, 163, 184));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BUTTON);
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(9, 18, 9, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    public static JTextField createTextField() {
        JTextField tf = new JTextField();
        tf.setFont(FONT_BODY);
        tf.setForeground(TEXT_PRIMARY);
        tf.setBackground(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_INPUT, 1, true),
                new EmptyBorder(7, 10, 7, 10)
        ));
        tf.setPreferredSize(new Dimension(220, 36));
        return tf;
    }

    public static <T> void styleComboBox(JComboBox<T> combo) {
        combo.setFont(FONT_BODY);
        combo.setBackground(Color.WHITE);
        combo.setForeground(TEXT_PRIMARY);
        combo.setPreferredSize(new Dimension(220, 36));
    }

    public static JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_BODY_BOLD);
        lbl.setForeground(TEXT_PRIMARY);
        return lbl;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(8, 0));

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_CARD_LABEL);
        header.setBackground(BG_TABLE_HEADER);
        header.setForeground(TEXT_SECONDARY);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    setBackground(row % 2 == 0 ? Color.WHITE : BG_TABLE_ALT);
                }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    /**
     * Custom TableCellRenderer that renders RideStatus or DriverStatus as colored pill badges.
     */
    public static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.setBorder(new EmptyBorder(5, 8, 5, 8));
            wrapper.setBackground(isSelected ? table.getSelectionBackground()
                    : (row % 2 == 0 ? Color.WHITE : BG_TABLE_ALT));

            String text = value == null ? "" : value.toString();
            Color fg = TEXT_PRIMARY;
            Color bg = BG_TABLE_HEADER;

            if (value instanceof RideStatus status) {
                text = status.getLabel();
                switch (status) {
                    case BOOKED -> {
                        fg = PRIMARY;
                        bg = PRIMARY_SOFT;
                    }
                    case IN_PROGRESS -> {
                        fg = PURPLE;
                        bg = PURPLE_SOFT;
                    }
                    case COMPLETED -> {
                        fg = SUCCESS;
                        bg = SUCCESS_SOFT;
                    }
                    case CANCELLED -> {
                        fg = DANGER;
                        bg = DANGER_SOFT;
                    }
                    case PENDING -> {
                        fg = WARNING;
                        bg = WARNING_SOFT;
                    }
                }
            } else if (value instanceof DriverStatus status) {
                text = status.getLabel();
                switch (status) {
                    case AVAILABLE -> {
                        fg = SUCCESS;
                        bg = SUCCESS_SOFT;
                    }
                    case BUSY -> {
                        fg = WARNING;
                        bg = WARNING_SOFT;
                    }
                    case OFFLINE -> {
                        fg = TEXT_SECONDARY;
                        bg = BG_TABLE_HEADER;
                    }
                }
            }

            final Color pillBg = bg;
            final Color pillFg = fg;
            JLabel badge = new JLabel(text, SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(pillBg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setForeground(pillFg);
            badge.setOpaque(false);
            badge.setBorder(new EmptyBorder(3, 10, 3, 10));
            wrapper.add(badge, BorderLayout.CENTER);
            return wrapper;
        }
    }

    /**
     * Creates simple crisp vector icons using Java2D for sidebar navigation items.
     */
    public static Icon createNavIcon(final String kind, final Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int ox = x + 1;
                int oy = y + 1;

                switch (kind) {
                    case "dashboard" -> {
                        g2.drawRoundRect(ox, oy, 6, 6, 2, 2);
                        g2.drawRoundRect(ox + 9, oy, 6, 6, 2, 2);
                        g2.drawRoundRect(ox, oy + 9, 6, 6, 2, 2);
                        g2.drawRoundRect(ox + 9, oy + 9, 6, 6, 2, 2);
                    }
                    case "book" -> {
                        g2.drawOval(ox + 1, oy + 1, 13, 13);
                        g2.drawLine(ox + 7, oy + 4, ox + 7, oy + 11);
                        g2.drawLine(ox + 4, oy + 7, ox + 11, oy + 7);
                    }
                    case "passengers" -> {
                        g2.drawOval(ox + 4, oy + 1, 7, 7);
                        g2.drawArc(ox + 1, oy + 9, 13, 8, 0, 180);
                    }
                    case "drivers" -> {
                        g2.drawRoundRect(ox + 1, oy + 5, 13, 7, 3, 3);
                        g2.drawLine(ox + 3, oy + 5, ox + 5, oy + 2);
                        g2.drawLine(ox + 5, oy + 2, ox + 10, oy + 2);
                        g2.drawLine(ox + 10, oy + 2, ox + 12, oy + 5);
                        g2.fillOval(ox + 3, oy + 11, 3, 3);
                        g2.fillOval(ox + 10, oy + 11, 3, 3);
                    }
                    case "rides" -> {
                        g2.drawLine(ox + 2, oy + 3, ox + 14, oy + 3);
                        g2.drawLine(ox + 2, oy + 8, ox + 14, oy + 8);
                        g2.drawLine(ox + 2, oy + 13, ox + 14, oy + 13);
                    }
                    case "pending" -> {
                        g2.drawOval(ox + 1, oy + 1, 13, 13);
                        g2.drawLine(ox + 7, oy + 4, ox + 7, oy + 8);
                        g2.drawLine(ox + 7, oy + 8, ox + 10, oy + 10);
                    }
                    case "reports" -> {
                        g2.drawLine(ox + 2, oy + 14, ox + 14, oy + 14);
                        g2.fillRect(ox + 3, oy + 8, 3, 6);
                        g2.fillRect(ox + 7, oy + 4, 3, 10);
                        g2.fillRect(ox + 11, oy + 6, 3, 8);
                    }
                    default -> {
                        g2.drawOval(ox + 1, oy + 1, 13, 13);
                        g2.drawLine(ox + 7, oy + 7, ox + 7, oy + 11);
                        g2.fillOval(ox + 6, oy + 3, 2, 2);
                    }
                }
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 18;
            }

            @Override
            public int getIconHeight() {
                return 18;
            }
        };
    }
}
