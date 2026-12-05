import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Screen 3 (right side): gradient header, scrolling message bubbles and the message box. */
public class ChatPanel extends JPanel {
    public interface Host {
        boolean sendText(Friend f, String text);
        void typing(Friend f);
        void clearChat(Friend f);
        void removeFriend(Friend f);
    }
    private final String me; private final Host host;
    private Friend friend; private boolean online, typing;
    private final JPanel avatarBox = new JPanel(new BorderLayout()), list = new JPanel();
    private final JLabel nameL = Theme.label(" ", Font.BOLD, 20, Color.WHITE), statusL = Theme.label(" ", Font.PLAIN, 13, Color.WHITE);
    private final JScrollPane scroll;
    private final Theme.Field input = new Theme.Field("Type a message...");
    private final javax.swing.Timer typingTimer = new javax.swing.Timer(2500, e -> { typing = false; updateStatus(); });
    private static final SimpleDateFormat HM = new SimpleDateFormat("HH:mm");

    public ChatPanel(String me, Host host) {
        this.me = me; this.host = host; typingTimer.setRepeats(false);
        setLayout(new BorderLayout()); setBackground(Theme.BG);

        Theme.Grad header = new Theme.Grad(Theme.VIOLET, Theme.PINK, 0); header.setLayout(new BorderLayout(14, 0));
        header.setBorder(new EmptyBorder(0, 24, 0, 18)); header.setPreferredSize(new Dimension(100, 92));
        avatarBox.setOpaque(false);
        JPanel names = new JPanel(new GridLayout(2, 1)); names.setOpaque(false); names.add(nameL); names.add(statusL);
        JButton menu = new JButton("\u22EE"); menu.setForeground(Color.WHITE); menu.setFont(Theme.font(Font.BOLD, 24));
        menu.setBorderPainted(false); menu.setContentAreaFilled(false); menu.setFocusPainted(false); menu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPopupMenu pop = new JPopupMenu();
        JMenuItem clear = new JMenuItem("Clear chat"), remove = new JMenuItem("Remove friend");
        clear.addActionListener(e -> { if (friend != null) host.clearChat(friend); });
        remove.addActionListener(e -> { if (friend != null) host.removeFriend(friend); });
        pop.add(clear); pop.add(remove);
        menu.addActionListener(e -> pop.show(menu, -100, menu.getHeight()));
        header.add(avatarBox, BorderLayout.WEST); header.add(names, BorderLayout.CENTER); header.add(menu, BorderLayout.EAST);

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS)); list.setOpaque(false); list.setBorder(new EmptyBorder(20, 24, 12, 24));
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setBackground(Theme.BG); wrap.add(list, BorderLayout.NORTH);
        scroll = new JScrollPane(wrap); scroll.setBorder(null); scroll.getViewport().setBackground(Theme.BG); scroll.getVerticalScrollBar().setUnitIncrement(18);

        Theme.GButton send = new Theme.GButton("", Theme.VIOLET, Theme.PINK).icon("send").arc(52); send.setPreferredSize(new Dimension(52, 52));
        input.setPreferredSize(new Dimension(100, 52));
        JPanel bar = new JPanel(new BorderLayout(10, 0)); bar.setBackground(Theme.BG); bar.setBorder(new EmptyBorder(6, 24, 20, 24));
        bar.add(input, BorderLayout.CENTER); bar.add(send, BorderLayout.EAST);
        Runnable doSend = () -> { String t = input.getText().trim(); if (!t.isEmpty() && friend != null && host.sendText(friend, t)) input.setText(""); };
        send.addActionListener(e -> doSend.run()); input.addActionListener(e -> doSend.run());
        input.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { if (friend != null) host.typing(friend); }
            public void removeUpdate(DocumentEvent e) { }
            public void changedUpdate(DocumentEvent e) { }
        });
        add(header, BorderLayout.NORTH); add(scroll, BorderLayout.CENTER); add(bar, BorderLayout.SOUTH);
    }

    public Friend getFriend() { return friend; }

    public void open(Friend f, List<Message> history, boolean online) {
        friend = f; this.online = online; typing = false; nameL.setText(f.getFullName());
        list.removeAll();
        for (Message m : history) addRow(m);
        updateStatus(); list.revalidate(); list.repaint(); scrollDown(); input.requestFocusInWindow();
    }
    public void addMessage(Message m) { addRow(m); list.revalidate(); list.repaint(); scrollDown(); }
    public void setOnline(boolean on) { online = on; updateStatus(); }
    public void showTyping() { typing = true; updateStatus(); typingTimer.restart(); }

    private void updateStatus() {
        if (friend == null) return;
        statusL.setText(online ? (typing ? "Online  \u00B7  typing..." : "Online") : "Offline");
        statusL.setForeground(online ? new Color(0xBBF7D0) : new Color(255, 255, 255, 190));
        avatarBox.removeAll(); avatarBox.add(new Theme.Avatar(friend, 54, online ? 1 : 2)); avatarBox.revalidate(); avatarBox.repaint();
    }
    private void scrollDown() {
        SwingUtilities.invokeLater(() -> { JScrollBar b = scroll.getVerticalScrollBar(); b.setValue(b.getMaximum()); });
    }
    private void addRow(Message m) {
        boolean mine = m.getSender().equals(me);
        JPanel row = new JPanel(new BorderLayout()) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        row.setOpaque(false); row.add(new Bubble(m.getText(), HM.format(new Date(m.getTime())), mine), mine ? BorderLayout.EAST : BorderLayout.WEST);
        list.add(row); list.add(Box.createVerticalStrut(10));
    }

    /** One rounded chat bubble: gradient for my messages, white for received ones. */
    private static class Bubble extends JPanel {
        private final boolean mine;
        Bubble(String text, String time, boolean mine) {
            this.mine = mine; setOpaque(false); setLayout(new BorderLayout(0, 3)); setBorder(new EmptyBorder(10, 16, 8, 16));
            Font f = Theme.font(Font.PLAIN, 15); FontMetrics fm = new JLabel().getFontMetrics(f);
            int w = 0; for (String ln : text.split("\n")) w = Math.max(w, fm.stringWidth(ln));
            w = Math.min(w + 8, 340);
            String html = "<html><body style='width:" + w + "px'>" + text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>") + "</body></html>";
            JLabel t = new JLabel(html); t.setFont(f); t.setForeground(mine ? Color.WHITE : Theme.INK);
            JLabel tm = Theme.label(time, Font.PLAIN, 11, mine ? new Color(255, 255, 255, 190) : Theme.MUTED); tm.setHorizontalAlignment(SwingConstants.RIGHT);
            add(t, BorderLayout.CENTER); add(tm, BorderLayout.SOUTH);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); Theme.aa(g2);
            if (mine) g2.setPaint(new GradientPaint(0, 0, Theme.VIOLET, getWidth(), getHeight(), Theme.PINK)); else g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
            if (!mine) { g2.setColor(Theme.LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22); }
            g2.dispose(); super.paintComponent(g);
        }
    }
}
