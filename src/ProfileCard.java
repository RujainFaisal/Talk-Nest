import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** White rounded card with a gradient banner and a big avatar: used for "Add Friend" and "Friend Request". */
public class ProfileCard extends JPanel {
    public ProfileCard(Person p, boolean online, JComponent body, JComponent actions) {
        setOpaque(false); setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setBorder(new EmptyBorder(54, 28, 26, 28));
        Theme.Avatar av = new Theme.Avatar(p, 104, online ? 1 : 2).ring(); av.setAlignmentX(0.5f); add(av);
        add(Box.createVerticalStrut(8)); add(center(Theme.label(p.getFullName(), Font.BOLD, 22, Theme.INK)));
        add(center(Theme.label("@" + p.getUsername(), Font.BOLD, 13, Theme.VIOLET)));
        add(center(Theme.label(online ? "Online now" : "Offline", Font.PLAIN, 13, online ? new Color(0x16A34A) : Theme.MUTED)));
        if (body != null) { add(Box.createVerticalStrut(14)); add(body); }
        if (actions != null) { add(Box.createVerticalStrut(20)); add(actions); }
    }
    private static JComponent center(JComponent c) { c.setAlignmentX(0.5f); return c; }
    @Override public Dimension getPreferredSize() { Dimension d = super.getPreferredSize(); d.width = 440; return d; }
    @Override public Dimension getMaximumSize() { return getPreferredSize(); }
    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create(); Theme.aa(g2);
        g2.setClip(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 28, 28));
        g2.setColor(Color.WHITE); g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setPaint(new GradientPaint(0, 0, Theme.VIOLET, getWidth(), 110, Theme.PINK)); g2.fillRect(0, 0, getWidth(), 110);
        g2.setClip(null); g2.setColor(Theme.LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 28, 28);
        g2.dispose(); super.paintComponent(g);
    }
}
