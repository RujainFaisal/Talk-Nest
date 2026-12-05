import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;

/** Colours, fonts and all the custom-painted Swing components that give TalkNest its look. */
public final class Theme {
    private Theme() {}
    public static final Color PLUM = new Color(0x2E1065), PURPLE = new Color(0x6B21A8), MAGENTA = new Color(0xBE185D),
            VIOLET = new Color(0x7C3AED), PINK = new Color(0xDB2777), PEACH = new Color(0xFDBA74), ORANGE = new Color(0xFB923C),
            BG = new Color(0xF3F0FF), INK = new Color(0x1E1B4B), MUTED = new Color(0x6B7280), LINE = new Color(0xDDD6FE),
            SOFT = new Color(0xEDE9FE), GREEN = new Color(0x22C55E), GREY = new Color(0x9CA3AF), RED = new Color(0xF43F5E);

    public static Font font(int style, int size) { return new Font("Segoe UI", style, size); }
    public static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
    public static JLabel label(String t, int style, int size, Color c) {
        JLabel l = new JLabel(t); l.setFont(font(style, size)); l.setForeground(c); return l;
    }
    public static JButton link(String text, Color c, Runnable r) {
        JButton b = new JButton(text);
        b.setBorderPainted(false); b.setContentAreaFilled(false); b.setFocusPainted(false);
        b.setForeground(c); b.setFont(font(Font.BOLD, 13)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMargin(new Insets(0, 0, 0, 0)); b.addActionListener(e -> r.run());
        return b;
    }
    /** Small caption above a field. */
    public static JPanel labeled(String text, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 5)); p.setOpaque(false);
        p.add(label(text, Font.BOLD, 12, new Color(0x4C1D95)), BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(100, 66)); p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        return p;
    }

    // ---------- panels ----------
    /** Panel with a diagonal gradient (or flat colour when both colours are equal) and optional rounded corners. */
    public static class Grad extends JPanel {
        private final Color a, b; private final int arc;
        public Grad(Color a, Color b, int arc) { this.a = a; this.b = b; this.arc = arc; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            g2.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b));
            if (arc > 0) g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc); else g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose(); super.paintComponent(g);
        }
    }

    // ---------- buttons ----------
    public static class GButton extends JButton {
        private final Color a, b; private boolean hover; private String icon; private int arc = 18;
        public GButton(String text, Color a, Color b) {
            super(text); this.a = a; this.b = b;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setForeground(Color.WHITE); setFont(font(Font.BOLD, 15)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        public GButton icon(String n) { icon = n; return this; }
        public GButton arc(int v) { arc = v; return this; }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            Color c1 = !isEnabled() ? GREY : hover ? a.brighter() : a, c2 = !isEnabled() ? GREY : hover ? b.brighter() : b;
            g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), 0, c2));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (icon != null) Theme.icon(g2, icon, (getWidth() - 20) / 2, (getHeight() - 20) / 2, 20, Color.WHITE);
            g2.dispose(); super.paintComponent(g);
        }
    }
    /** Two-state toggle used for Male / Female. */
    public static class Pill extends JToggleButton {
        public Pill(String t) {
            super(t); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setFont(font(Font.PLAIN, 14)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            if (isSelected()) { g2.setPaint(new GradientPaint(0, 0, VIOLET, getWidth(), 0, PINK)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16); setForeground(Color.WHITE); }
            else { g2.setColor(Color.WHITE); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                   g2.setColor(LINE); g2.setStroke(new BasicStroke(1.5f)); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16); setForeground(MUTED); }
            g2.dispose(); super.paintComponent(g);
        }
    }

    // ---------- text fields ----------
    static void styleField(JTextComponent c) {
        c.setOpaque(false); c.setFont(font(Font.PLAIN, 14)); c.setForeground(INK); c.setCaretColor(VIOLET);
        c.setBorder(new EmptyBorder(0, 14, 0, 14));
        c.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { c.repaint(); }
            public void focusLost(FocusEvent e) { c.repaint(); }
        });
    }
    static void paintFieldBg(Graphics g, JTextComponent c) {
        Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
        g2.setColor(Color.WHITE); g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 16, 16);
        g2.setColor(c.hasFocus() ? VIOLET : LINE); g2.setStroke(new BasicStroke(c.hasFocus() ? 2f : 1.5f));
        g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 16, 16); g2.dispose();
    }
    static void paintHint(Graphics g, JTextComponent c, String hint) {
        if (c.getDocument().getLength() > 0 || hint == null) return;
        Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(new Color(0x8B86B3)); g2.setFont(c.getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(hint, c.getInsets().left, (c.getHeight() + fm.getAscent() - fm.getDescent()) / 2); g2.dispose();
    }
    public static class Field extends JTextField {
        private String hint;
        public Field(String hint) { this.hint = hint; styleField(this); }
        public void setHint(String h) { hint = h; repaint(); }
        @Override protected void paintComponent(Graphics g) { paintFieldBg(g, this); super.paintComponent(g); paintHint(g, this, hint); }
    }
    public static class Pass extends JPasswordField {
        private final String hint;
        public Pass(String hint) { this.hint = hint; styleField(this); }
        @Override protected void paintComponent(Graphics g) { paintFieldBg(g, this); super.paintComponent(g); paintHint(g, this, hint); }
    }

    // ---------- avatar, logo, badge ----------
    private static final int[][] PAL = {{0xF472B6, 0xC026D3}, {0xFB923C, 0xE11D48}, {0xA78BFA, 0x7C3AED}, {0x34D399, 0x059669}, {0xFBBF24, 0xEA580C}, {0x2DD4BF, 0x0D9488}};

    /** Round profile picture (or coloured initial) with an optional green/grey status dot. status: 0 none, 1 online, 2 offline. */
    public static class Avatar extends JComponent {
        private final Person p; private final int size, status; private BufferedImage img; private boolean ring;
        public Avatar(Person p, int size, int status) {
            this.p = p; this.size = size; this.status = status; refresh();
            setPreferredSize(new Dimension(size, size)); setMinimumSize(new Dimension(size, size));
        }
        public Avatar ring() { ring = true; return this; }
        public final void refresh() {
            img = null;
            if (p.getAvatar() != null) try { img = ImageIO.read(new ByteArrayInputStream(p.getAvatar())); } catch (IOException ignored) { }
            repaint();
        }
        @Override public Dimension getMaximumSize() { return new Dimension(size, size); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            int s = size, pad = ring ? 4 : 0;
            if (ring) { g2.setColor(Color.WHITE); g2.fillOval(0, 0, s, s); }
            Shape old = g2.getClip();
            g2.setClip(new Ellipse2D.Float(pad, pad, s - 2 * pad, s - 2 * pad));
            if (img != null) g2.drawImage(img, pad, pad, s - 2 * pad, s - 2 * pad, null);
            else {
                int[] c = PAL[Math.abs(p.getUsername().hashCode()) % PAL.length];
                g2.setPaint(new GradientPaint(0, 0, new Color(c[0]), s, s, new Color(c[1]))); g2.fillRect(0, 0, s, s);
                g2.setColor(Color.WHITE); g2.setFont(font(Font.BOLD, (int) (s * 0.42)));
                FontMetrics fm = g2.getFontMetrics(); String t = p.initial();
                g2.drawString(t, (s - fm.stringWidth(t)) / 2, (s + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.setClip(old);
            if (status > 0) {
                int d = Math.max(12, s / 4);
                g2.setColor(Color.WHITE); g2.fillOval(s - d - 2, s - d - 2, d + 4, d + 4);
                g2.setColor(status == 1 ? GREEN : GREY); g2.fillOval(s - d, s - d, d, d);
            }
            g2.dispose();
        }
    }
    public static class Logo extends JComponent {
        private final int s;
        public Logo(int s) { this.s = s; setPreferredSize(new Dimension(s, s)); setMaximumSize(new Dimension(s, s)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            g2.setPaint(new GradientPaint(0, 0, ORANGE, s, s, new Color(0xEC4899))); g2.fillRoundRect(0, 0, s, s, s / 3, s / 3);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(s * .2f, s * .24f, s * .6f, s * .42f, s * .2f, s * .2f));
            g2.fillPolygon(new int[]{(int) (s * .3), (int) (s * .3), (int) (s * .48)}, new int[]{(int) (s * .6), (int) (s * .8), (int) (s * .62)}, 3);
            g2.setColor(new Color(0xDB2777));
            g2.fillOval((int) (s * .36), (int) (s * .39), (int) (s * .09), (int) (s * .09));
            g2.fillOval((int) (s * .55), (int) (s * .39), (int) (s * .09), (int) (s * .09));
            g2.dispose();
        }
    }
    public static class Badge extends JComponent {
        private final String t;
        public Badge(String t) { this.t = t; setPreferredSize(new Dimension(Math.max(22, t.length() * 9 + 14), 20)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            g2.setPaint(new GradientPaint(0, 0, VIOLET, getWidth(), 0, PINK)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2.setColor(Color.WHITE); g2.setFont(font(Font.BOLD, 11)); FontMetrics fm = g2.getFontMetrics();
            g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2); g2.dispose();
        }
    }

    // ---------- vector icons (20x20) ----------
    public static void icon(Graphics2D g, String n, int x, int y, int s, Color c) {
        g.setColor(c); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (n) {
            case "chat": g.drawRoundRect(x + 1, y + 2, 18, 13, 6, 6); g.drawLine(x + 5, y + 15, x + 4, y + 19); g.drawLine(x + 4, y + 19, x + 9, y + 15); break;
            case "req": g.drawOval(x + 2, y + 2, 8, 8); g.drawArc(x, y + 12, 12, 14, 0, 180); g.drawLine(x + 15, y + 6, x + 15, y + 14); g.drawLine(x + 11, y + 10, x + 19, y + 10); break;
            case "users": g.drawOval(x + 1, y + 3, 7, 7); g.drawArc(x - 1, y + 12, 11, 12, 0, 180); g.drawOval(x + 11, y + 3, 7, 7); g.drawArc(x + 9, y + 12, 11, 12, 0, 180); break;
            case "gear": g.drawOval(x + 6, y + 6, 8, 8);
                for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4;
                    g.drawLine((int) (x + 10 + 6 * Math.cos(a)), (int) (y + 10 + 6 * Math.sin(a)), (int) (x + 10 + 9 * Math.cos(a)), (int) (y + 10 + 9 * Math.sin(a))); } break;
            case "out": g.drawLine(x + 8, y + 2, x + 2, y + 2); g.drawLine(x + 2, y + 2, x + 2, y + 18); g.drawLine(x + 2, y + 18, x + 8, y + 18);
                g.drawLine(x + 7, y + 10, x + 18, y + 10); g.drawLine(x + 14, y + 6, x + 18, y + 10); g.drawLine(x + 14, y + 14, x + 18, y + 10); break;
            case "send": g.fillPolygon(new int[]{x + 2, x + 18, x + 2, x + 6}, new int[]{y + 2, y + 10, y + 18, y + 10}, 4); break;
            case "search": g.drawOval(x + 2, y + 2, 12, 12); g.drawLine(x + 12, y + 12, x + 18, y + 18); break;
            default: break;
        }
    }

    // ---------- helpers ----------
    /** Pops up a small dark notification at the top-right of the given window. */
    public static void toast(Window owner, String msg) {
        SwingUtilities.invokeLater(() -> {
            JWindow w = new JWindow(owner); w.setAlwaysOnTop(true);
            try { w.setBackground(new Color(0, 0, 0, 0)); } catch (Exception ignored) { }
            Grad p = new Grad(INK, new Color(0x4C1D95), 18); p.setLayout(new BorderLayout()); p.setBorder(new EmptyBorder(12, 20, 12, 20));
            p.add(label(msg, Font.PLAIN, 13, Color.WHITE)); w.setContentPane(p); w.pack();
            w.setLocation(owner.getX() + owner.getWidth() - w.getWidth() - 28, owner.getY() + 46); w.setVisible(true);
            Timer t = new Timer(3200, e -> w.dispose()); t.setRepeats(false); t.start();
        });
    }
    /** Reads an image file, crops it to a square and scales it to a small PNG so it is cheap to store and send. */
    public static byte[] avatarBytes(File f) throws ChatException {
        try {
            BufferedImage src = ImageIO.read(f);
            if (src == null) throw new ChatException("That file is not a valid image.");
            int m = Math.min(src.getWidth(), src.getHeight());
            BufferedImage sq = src.getSubimage((src.getWidth() - m) / 2, (src.getHeight() - m) / 2, m, m);
            BufferedImage out = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics(); aa(g); g.drawImage(sq, 0, 0, 128, 128, null); g.dispose();
            ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(out, "png", bo); return bo.toByteArray();
        } catch (IOException e) { throw new ChatException("Could not read the image.", e); }
    }
}
