import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Screens 3, 4 and 5: dashboard with chats, add-friend search and incoming requests. */
public class MainFrame extends JFrame implements NetworkService.Listener, ChatPanel.Host {
    private enum Mode { CHATS, REQUESTS, FRIENDS, ADD }

    private final User me;
    private final NetworkService net;
    private final List<Friend> friends, requests;
    private final Map<String, Integer> unread = new HashMap<>();
    private final Map<String, Message> last = new HashMap<>();
    private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "tn-send"); t.setDaemon(true); return t; });
    private Mode mode = Mode.CHATS;
    private String selected, selectedReq;
    private boolean muted;
    private long lastTyping;

    private final JLabel title = Theme.label("Chats", Font.BOLD, 24, Theme.INK);
    private final Theme.Field search = new Theme.Field("Search friends...");
    private final JPanel rows = new JPanel();
    private final Theme.GButton actionBtn = new Theme.GButton("+  Add Friend", Theme.VIOLET, Theme.PINK);
    private final CardLayout cards = new CardLayout();
    private final JPanel rightHolder = new JPanel(cards), addHolder = new JPanel(new GridBagLayout()), reqHolder = new JPanel(new GridBagLayout());
    private final ChatPanel chat;
    private final Nav[] navs = new Nav[3];
    private static final SimpleDateFormat HM = new SimpleDateFormat("HH:mm"), DAY = new SimpleDateFormat("EEE"), FULL = new SimpleDateFormat("dd MMM, HH:mm");

    public MainFrame(User me) {
        super("TalkNest  -  " + me.getFullName());
        this.me = me;
        friends = FileManager.loadFriends(me.getUsername());
        requests = FileManager.loadRequests(me.getUsername());
        for (Friend f : friends) {
            List<Message> h = FileManager.loadChat(me.getUsername(), f.getUsername());
            if (!h.isEmpty()) last.put(f.getUsername(), h.get(h.size() - 1));
        }
        net = new NetworkService(me, this);
        chat = new ChatPanel(me.getUsername(), this);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); setSize(1100, 680); setMinimumSize(new Dimension(1000, 640)); setLocationRelativeTo(null);

        JPanel centre = new JPanel(new BorderLayout()); centre.add(buildMid(), BorderLayout.WEST); centre.add(buildRight(), BorderLayout.CENTER);
        JPanel root = new JPanel(new BorderLayout()); root.add(buildSidebar(), BorderLayout.WEST); root.add(centre, BorderLayout.CENTER);
        setContentPane(root);
        addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { shutdown(); System.exit(0); } });
        try { net.start(); } catch (ChatException e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Network error", JOptionPane.ERROR_MESSAGE); }
        setMode(Mode.CHATS);
    }
    private void shutdown() { net.stop(); pool.shutdownNow(); }

    // =====================================================  sidebar
    /** Left navigation button with a vector icon and optional red counter. */
    private static class Nav extends JButton {
        private final String icon; boolean active; int badge;
        Nav(String text, String icon, Runnable r) {
            super(text); this.icon = icon;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setForeground(Color.WHITE);
            setFont(Theme.font(Font.PLAIN, 15)); setHorizontalAlignment(LEFT); setBorder(new EmptyBorder(0, 50, 0, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); setPreferredSize(new Dimension(200, 46));
            setAlignmentX(0f); addActionListener(e -> r.run());
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); Theme.aa(g2);
            if (active) { g2.setColor(new Color(255, 255, 255, 55)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16); }
            Theme.icon(g2, icon, 16, (getHeight() - 20) / 2, 20, Color.WHITE);
            if (badge > 0) {
                g2.setColor(Theme.RED); g2.fillRoundRect(getWidth() - 40, (getHeight() - 20) / 2, 26, 20, 20, 20);
                g2.setColor(Color.WHITE); g2.setFont(Theme.font(Font.BOLD, 12)); FontMetrics fm = g2.getFontMetrics(); String s = String.valueOf(badge);
                g2.drawString(s, getWidth() - 27 - fm.stringWidth(s) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose(); super.paintComponent(g);
        }
    }
    private JPanel buildSidebar() {
        Theme.Grad side = new Theme.Grad(Theme.PLUM, Theme.MAGENTA, 0);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setPreferredSize(new Dimension(230, 0)); side.setBorder(new EmptyBorder(24, 16, 20, 16));
        JPanel brand = new JPanel(new BorderLayout(12, 0)); brand.setOpaque(false); brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        JPanel t = new JPanel(new GridLayout(2, 1)); t.setOpaque(false);
        t.add(Theme.label("<html>Talk<font color='#FDBA74'>Nest</font></html>", Font.BOLD, 22, Color.WHITE));
        t.add(Theme.label("Chat \u00B7 Connect \u00B7 Belong", Font.PLAIN, 10, new Color(255, 255, 255, 190)));
        brand.add(new Theme.Logo(46), BorderLayout.WEST); brand.add(t, BorderLayout.CENTER);
        navs[0] = new Nav("Chats", "chat", () -> setMode(Mode.CHATS));
        navs[1] = new Nav("Requests", "req", () -> setMode(Mode.REQUESTS));
        navs[2] = new Nav("Friends", "users", () -> setMode(Mode.FRIENDS));
        Nav settings = new Nav("Settings", "gear", this::openSettings), logout = new Nav("Logout", "out", this::logout);
        JSeparator sep = new JSeparator(); sep.setForeground(new Color(255, 255, 255, 60)); sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));

        Theme.Grad chip = new Theme.Grad(new Color(255, 255, 255, 36), new Color(255, 255, 255, 36), 18);
        chip.setLayout(new BorderLayout(10, 0)); chip.setBorder(new EmptyBorder(10, 10, 10, 10)); chip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        JPanel who = new JPanel(new GridLayout(2, 1)); who.setOpaque(false);
        who.add(Theme.label(me.getFullName(), Font.BOLD, 13, Color.WHITE)); who.add(Theme.label("Online", Font.PLAIN, 11, new Color(0x86EFAC)));
        chip.add(new Theme.Avatar(me, 40, 1), BorderLayout.WEST); chip.add(who, BorderLayout.CENTER);
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { openSettings(); } });

        side.add(brand); side.add(Box.createVerticalStrut(28));
        side.add(navs[0]); side.add(Box.createVerticalStrut(4)); side.add(navs[1]); side.add(Box.createVerticalStrut(4)); side.add(navs[2]);
        side.add(Box.createVerticalStrut(12)); side.add(sep); side.add(Box.createVerticalStrut(12));
        side.add(settings); side.add(Box.createVerticalStrut(4)); side.add(logout); side.add(Box.createVerticalGlue()); side.add(chip);
        for (Component c : side.getComponents()) ((JComponent) c).setAlignmentX(0f);
        return side;
    }

    // =====================================================  middle list
    private static class ListRow extends JPanel {
        private final boolean sel; private boolean hover;
        ListRow(Person p, String sub, Color subColor, String time, int status, int badge, boolean sel, Runnable click) {
            this.sel = sel; setOpaque(false); setLayout(new BorderLayout(12, 0)); setBorder(new EmptyBorder(10, 12, 10, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 68)); setPreferredSize(new Dimension(100, 68)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JPanel mid = new JPanel(new GridLayout(2, 1)); mid.setOpaque(false);
            mid.add(Theme.label(p.getFullName(), Font.BOLD, 15, Theme.INK)); mid.add(Theme.label(sub, Font.PLAIN, 12, subColor));
            JPanel east = new JPanel(new GridLayout(2, 1)); east.setOpaque(false);
            JLabel tl = Theme.label(time, Font.PLAIN, 11, Theme.MUTED); tl.setHorizontalAlignment(SwingConstants.RIGHT); east.add(tl);
            JPanel bp = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); bp.setOpaque(false);
            if (badge > 0) bp.add(new Theme.Badge(String.valueOf(badge))); east.add(bp);
            add(new Theme.Avatar(p, 46, status), BorderLayout.WEST); add(mid, BorderLayout.CENTER); add(east, BorderLayout.EAST);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { click.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            if (sel || hover) { Graphics2D g2 = (Graphics2D) g.create(); Theme.aa(g2); g2.setColor(sel ? Theme.SOFT : new Color(0xF5F3FF)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18); g2.dispose(); }
            super.paintComponent(g);
        }
    }
    private JPanel buildMid() {
        JPanel mid = new JPanel(new BorderLayout(0, 8)); mid.setBackground(Color.WHITE); mid.setBorder(new EmptyBorder(22, 16, 16, 16)); mid.setPreferredSize(new Dimension(330, 0));
        JPanel top = new JPanel(); top.setOpaque(false); top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        title.setBorder(new EmptyBorder(0, 6, 10, 0)); search.setPreferredSize(new Dimension(100, 44)); search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        top.add(title); top.add(search); title.setAlignmentX(0f); search.setAlignmentX(0f);
        search.getDocument().addDocumentListener(new DocumentListener() {
            void ch() { if (!muted && mode != Mode.ADD) refreshList(); }
            public void insertUpdate(DocumentEvent e) { ch(); } public void removeUpdate(DocumentEvent e) { ch(); } public void changedUpdate(DocumentEvent e) { }
        });
        search.addActionListener(e -> { if (mode == Mode.ADD) lookup(); });
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS)); rows.setBackground(Color.WHITE);
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setBackground(Color.WHITE); wrap.add(rows, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(wrap); sp.setBorder(null); sp.getViewport().setBackground(Color.WHITE); sp.getVerticalScrollBar().setUnitIncrement(16);
        actionBtn.setPreferredSize(new Dimension(100, 50)); actionBtn.arc(50);
        actionBtn.addActionListener(e -> { if (mode == Mode.ADD) lookup(); else setMode(Mode.ADD); });
        mid.add(top, BorderLayout.NORTH); mid.add(sp, BorderLayout.CENTER); mid.add(actionBtn, BorderLayout.SOUTH);
        return mid;
    }
    private JPanel buildRight() {
        JPanel empty = new JPanel(new GridBagLayout()); empty.setBackground(Theme.BG);
        JPanel box = new JPanel(); box.setOpaque(false); box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.Logo logo = new Theme.Logo(72); logo.setAlignmentX(0.5f);
        JLabel l1 = Theme.label("Welcome to TalkNest", Font.BOLD, 22, Theme.INK), l2 = Theme.label("Select a friend to start chatting", Font.PLAIN, 14, Theme.MUTED);
        l1.setAlignmentX(0.5f); l2.setAlignmentX(0.5f);
        box.add(logo); box.add(Box.createVerticalStrut(14)); box.add(l1); box.add(l2); empty.add(box);
        addHolder.setBackground(Theme.BG); reqHolder.setBackground(Theme.BG);
        rightHolder.add(empty, "empty"); rightHolder.add(chat, "chat"); rightHolder.add(addHolder, "add"); rightHolder.add(reqHolder, "req");
        return rightHolder;
    }

    // =====================================================  modes and list
    private void setMode(Mode m) {
        mode = m; muted = true; search.setText(""); muted = false;
        navs[0].active = m == Mode.CHATS || m == Mode.ADD; navs[1].active = m == Mode.REQUESTS; navs[2].active = m == Mode.FRIENDS;
        title.setText(m == Mode.CHATS ? "Chats" : m == Mode.REQUESTS ? "Requests" : m == Mode.FRIENDS ? "Friends" : "Add Friend");
        search.setHint(m == Mode.ADD ? "Enter exact username" : m == Mode.REQUESTS ? "Search requests..." : "Search friends...");
        actionBtn.setVisible(m != Mode.REQUESTS); actionBtn.setText(m == Mode.ADD ? "Find User" : "+  Add Friend");
        refreshList();
        if (m == Mode.ADD) showAdd(null, null, "Type a username on the left<br>to find a friend.");
        else if (m == Mode.REQUESTS) { if (requests.isEmpty()) showNoRequests(); else showRequest(requests.get(0)); }
        else cards.show(rightHolder, selected != null ? "chat" : "empty");
        if (mode == Mode.ADD) search.requestFocusInWindow();
    }
    private void refreshList() {
        rows.removeAll();
        String q = search.getText().trim().toLowerCase();
        if (mode == Mode.CHATS || mode == Mode.FRIENDS) {
            List<Friend> list = new ArrayList<>();
            for (Friend f : friends) if (q.isEmpty() || f.getFullName().toLowerCase().contains(q) || f.getUsername().contains(q)) list.add(f);
            if (mode == Mode.CHATS) list.sort((a, b) -> Long.compare(activity(b), activity(a)));
            else list.sort((a, b) -> a.getFullName().compareToIgnoreCase(b.getFullName()));
            for (Friend f : list) {
                String u = f.getUsername(); boolean on = net.isOnline(u); Message m = last.get(u);
                String sub = mode == Mode.FRIENDS ? (on ? "Online" : "Offline")
                        : m == null ? "New friend \u00B7 say hi!" : (m.getSender().equals(me.getUsername()) ? "You: " : "") + shorten(m.getText());
                Color sc = m == null && mode == Mode.CHATS ? Theme.VIOLET : mode == Mode.FRIENDS && on ? new Color(0x16A34A) : Theme.MUTED;
                rows.add(new ListRow(f, sub, sc, mode == Mode.FRIENDS ? "" : when(activity(f)), on ? 1 : 2, unread.getOrDefault(u, 0), u.equals(selected), () -> openChat(f)));
            }
            if (list.isEmpty()) rows.add(hint(friends.isEmpty() ? "No friends yet.\nTap  + Add Friend  to start." : "No match."));
        } else if (mode == Mode.REQUESTS) {
            for (Friend f : requests) if (q.isEmpty() || f.getFullName().toLowerCase().contains(q) || f.getUsername().contains(q))
                rows.add(new ListRow(f, "Wants to connect", Theme.MUTED, when(f.getSince()), net.isOnline(f.getUsername()) ? 1 : 2, 0, f.getUsername().equals(selectedReq), () -> showRequest(f)));
            if (requests.isEmpty()) rows.add(hint("No pending requests."));
        }
        navs[1].badge = requests.size(); navs[1].repaint();
        rows.revalidate(); rows.repaint();
    }
    private JComponent hint(String s) {
        JLabel l = Theme.label("<html><div style='text-align:center;width:240px'>" + s.replace("\n", "<br>") + "</div></html>", Font.PLAIN, 13, Theme.MUTED);
        l.setBorder(new EmptyBorder(30, 0, 0, 0)); l.setHorizontalAlignment(SwingConstants.CENTER); l.setAlignmentX(0.5f); return l;
    }
    private long activity(Friend f) { Message m = last.get(f.getUsername()); return m != null ? m.getTime() : f.getSince(); }
    private static String shorten(String s) { s = s.replace("\n", " "); return s.length() > 30 ? s.substring(0, 29) + "..." : s; }
    private static String when(long t) {
        long day = 86_400_000L, now = System.currentTimeMillis();
        Date today = new Date(now); String d0 = new SimpleDateFormat("yyyyMMdd").format(today), d1 = new SimpleDateFormat("yyyyMMdd").format(new Date(t));
        if (d0.equals(d1)) return HM.format(new Date(t));
        if (now - t < 2 * day) return "Yesterday";
        return now - t < 7 * day ? DAY.format(new Date(t)) : new SimpleDateFormat("dd MMM").format(new Date(t));
    }
    private boolean isFriend(String u) { for (Friend f : friends) if (f.getUsername().equals(u)) return true; return false; }
    private boolean hasRequest(String u) { for (Friend f : requests) if (f.getUsername().equals(u)) return true; return false; }

    // =====================================================  Screen 3: chat
    private void openChat(Friend f) {
        selected = f.getUsername(); unread.remove(selected);
        chat.open(f, FileManager.loadChat(me.getUsername(), selected), net.isOnline(selected));
        cards.show(rightHolder, "chat"); refreshList();
    }
    @Override public boolean sendText(Friend f, String text) {
        if (!net.isOnline(f.getUsername())) { Theme.toast(this, f.getFullName() + " is offline. Message not sent."); return false; }
        Message m = new Message(me.getUsername(), text, System.currentTimeMillis());
        pool.submit(() -> {
            try {
                net.send(f.getUsername(), new Packet(Packet.Type.MESSAGE, me.toFriend(false), text));
                SwingUtilities.invokeLater(() -> {
                    try { FileManager.appendMessage(me.getUsername(), f.getUsername(), m); } catch (ChatException e) { Theme.toast(this, e.getMessage()); }
                    last.put(f.getUsername(), m);
                    if (f.getUsername().equals(selected)) chat.addMessage(m);
                    refreshList();
                });
            } catch (ChatException e) { Theme.toast(this, e.getMessage() + " Message not sent."); }
        });
        return true;
    }
    @Override public void typing(Friend f) {
        long now = System.currentTimeMillis();
        if (now - lastTyping < 1500 || !net.isOnline(f.getUsername())) return;
        lastTyping = now;
        pool.submit(() -> { try { net.send(f.getUsername(), new Packet(Packet.Type.TYPING, me.toFriend(false), "")); } catch (ChatException ignored) { } });
    }
    @Override public void clearChat(Friend f) {
        if (JOptionPane.showConfirmDialog(this, "Delete all messages with " + f.getFullName() + "?", "Clear chat", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        FileManager.deleteChat(me.getUsername(), f.getUsername()); last.remove(f.getUsername()); openChat(f);
    }
    @Override public void removeFriend(Friend f) {
        if (JOptionPane.showConfirmDialog(this, "Remove " + f.getFullName() + " from your friends?", "Remove friend", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        friends.removeIf(x -> x.getUsername().equals(f.getUsername())); FileManager.deleteChat(me.getUsername(), f.getUsername()); last.remove(f.getUsername());
        selected = null; saveFriends(); setMode(Mode.CHATS);
    }

    // =====================================================  Screen 4: add friend
    private void lookup() {
        String u = search.getText().trim().toLowerCase();
        if (u.isEmpty()) { showAdd(null, null, "Please type a username first."); return; }
        if (u.equals(me.getUsername())) { showAdd(null, null, "That is your own username."); return; }
        NetworkService.Peer p = net.find(u);
        if (p == null) { showAdd(null, null, "No user with this username is online.<br><small>Both people must be logged in on the same network.</small>"); return; }
        showAdd(u, net.fullNameOf(u), null);
    }
    private void showAdd(String username, String fullName, String message) {
        addHolder.removeAll(); rows.removeAll();
        JPanel col = new JPanel(); col.setOpaque(false); col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        if (username == null) {
            JLabel l = Theme.label("<html><div style='text-align:center;width:300px'>" + message + "</div></html>", Font.PLAIN, 16, Theme.MUTED);
            l.setAlignmentX(0.5f); Theme.Logo lg = new Theme.Logo(64); lg.setAlignmentX(0.5f);
            col.add(lg); col.add(Box.createVerticalStrut(16)); col.add(l);
        } else {
            Friend p = new Friend(username, fullName, 0, "", "", null);
            rows.add(new ListRow(p, "@" + username + " \u00B7 Online", Theme.MUTED, "", 1, 0, true, () -> { }));
            JLabel status = Theme.label(" ", Font.BOLD, 14, new Color(0x166534)); status.setAlignmentX(0.5f);
            Theme.GButton send = new Theme.GButton(isFriend(username) ? "Already your friend" : "Send Request", Theme.VIOLET, Theme.PINK);
            send.setPreferredSize(new Dimension(100, 50)); send.setEnabled(!isFriend(username));
            send.addActionListener(e -> {
                send.setEnabled(false); status.setForeground(Theme.MUTED); status.setText("Sending...");
                pool.submit(() -> {
                    try {
                        net.send(username, new Packet(Packet.Type.REQUEST, me.toFriend(true), "Hey! Let's chat."));
                        SwingUtilities.invokeLater(() -> { status.setForeground(new Color(0x166534)); status.setText("Request sent! Waiting for " + fullName + " to accept."); });
                    } catch (ChatException ex) {
                        SwingUtilities.invokeLater(() -> { status.setForeground(Theme.RED); status.setText(ex.getMessage()); send.setEnabled(true); });
                    }
                });
            });
            ProfileCard card = new ProfileCard(p, true, Theme.label("Ready to connect", Font.PLAIN, 13, Theme.MUTED), send);
            card.setAlignmentX(0.5f); col.add(card); col.add(Box.createVerticalStrut(16)); col.add(status);
        }
        addHolder.add(col); addHolder.revalidate(); addHolder.repaint(); rows.revalidate(); rows.repaint();
        cards.show(rightHolder, "add");
    }

    // =====================================================  Screen 5: incoming requests
    private void showNoRequests() {
        reqHolder.removeAll(); reqHolder.add(Theme.label("No pending friend requests", Font.PLAIN, 16, Theme.MUTED));
        reqHolder.revalidate(); reqHolder.repaint(); cards.show(rightHolder, "req");
    }
    private JComponent kv(String k, String v) {
        Theme.Grad g = new Theme.Grad(new Color(0xF5F3FF), new Color(0xF5F3FF), 14); g.setLayout(new GridLayout(2, 1)); g.setBorder(new EmptyBorder(8, 12, 8, 12));
        g.add(Theme.label(k, Font.BOLD, 11, Theme.VIOLET)); g.add(Theme.label(v, Font.BOLD, 15, Theme.INK)); return g;
    }
    private void showRequest(Friend f) {
        selectedReq = f.getUsername(); refreshList();
        reqHolder.removeAll();
        JPanel body = new JPanel(); body.setOpaque(false); body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JPanel facts = new JPanel(new GridLayout(1, 3, 10, 0)); facts.setOpaque(false);
        facts.add(kv("Age", String.valueOf(f.getAge()))); facts.add(kv("Gender", f.getGender())); facts.add(kv("Status", net.isOnline(f.getUsername()) ? "Online" : "Offline"));
        Theme.Grad note = new Theme.Grad(new Color(0xF5F3FF), new Color(0xF5F3FF), 14); note.setLayout(new GridLayout(2, 1)); note.setBorder(new EmptyBorder(10, 14, 10, 14));
        note.add(Theme.label("\"" + (f.getBio().isEmpty() ? "Hey! Let's chat." : shorten(f.getBio())) + "\"", Font.PLAIN, 14, Theme.INK));
        note.add(Theme.label("Sent " + FULL.format(new Date(f.getSince())), Font.PLAIN, 11, Theme.MUTED));
        body.add(facts); body.add(Box.createVerticalStrut(10)); body.add(note);
        Theme.GButton ok = new Theme.GButton("Accept", new Color(0x16A34A), new Color(0x0D9488)), no = new Theme.GButton("Reject", Theme.RED, new Color(0xE11D48));
        ok.setPreferredSize(new Dimension(100, 50)); no.setPreferredSize(new Dimension(100, 50));
        ok.addActionListener(e -> accept(f)); no.addActionListener(e -> reject(f));
        JPanel btns = new JPanel(new GridLayout(1, 2, 12, 0)); btns.setOpaque(false); btns.add(ok); btns.add(no);
        reqHolder.add(new ProfileCard(f, net.isOnline(f.getUsername()), body, btns));
        reqHolder.revalidate(); reqHolder.repaint(); cards.show(rightHolder, "req");
    }
    private void accept(Friend f) {
        pool.submit(() -> {
            try {
                net.send(f.getUsername(), new Packet(Packet.Type.ACCEPT, me.toFriend(true), ""));
                SwingUtilities.invokeLater(() -> {
                    requests.removeIf(x -> x.getUsername().equals(f.getUsername())); saveRequests();
                    if (!isFriend(f.getUsername())) { f.setSince(System.currentTimeMillis()); friends.add(f); saveFriends(); }
                    selectedReq = null; setMode(Mode.CHATS); openChat(f);
                    Theme.toast(this, "You and " + f.getFullName() + " are now friends");
                });
            } catch (ChatException ex) { Theme.toast(this, f.getFullName() + " is offline now. Try again when they are online."); }
        });
    }
    private void reject(Friend f) {
        pool.submit(() -> { try { net.send(f.getUsername(), new Packet(Packet.Type.REJECT, me.toFriend(false), "")); } catch (ChatException ignored) { } });
        requests.removeIf(x -> x.getUsername().equals(f.getUsername())); saveRequests(); selectedReq = null; setMode(Mode.REQUESTS);
    }

    // =====================================================  network callbacks (called from worker threads)
    @Override public void onPacket(Packet p) { SwingUtilities.invokeLater(() -> handle(p)); }
    @Override public void onPresenceChanged() {
        SwingUtilities.invokeLater(() -> {
            if (mode == Mode.CHATS || mode == Mode.FRIENDS || mode == Mode.REQUESTS) refreshList();
            if (selected != null) chat.setOnline(net.isOnline(selected));
        });
    }
    private void handle(Packet p) {
        Friend from = p.from; String u = from.getUsername();
        switch (p.type) {
            case REQUEST:
                if (isFriend(u)) { pool.submit(() -> { try { net.send(u, new Packet(Packet.Type.ACCEPT, me.toFriend(true), "")); } catch (ChatException ignored) { } }); return; }
                if (hasRequest(u)) return;
                from.setSince(System.currentTimeMillis()); requests.add(from); saveRequests();
                Theme.toast(this, from.getFullName() + " sent you a friend request");
                refreshList(); break;
            case ACCEPT:
                if (!isFriend(u)) { from.setSince(System.currentTimeMillis()); friends.add(from); saveFriends(); }
                Theme.toast(this, from.getFullName() + " accepted your friend request");
                if (mode == Mode.ADD) setMode(Mode.CHATS); else refreshList();
                break;
            case REJECT: Theme.toast(this, from.getFullName() + " declined your request"); break;
            case MESSAGE: {
                if (!isFriend(u)) return;
                Message m = new Message(u, p.text, p.time);
                try { FileManager.appendMessage(me.getUsername(), u, m); } catch (ChatException e) { Theme.toast(this, e.getMessage()); }
                last.put(u, m);
                if (u.equals(selected) && (mode == Mode.CHATS || mode == Mode.FRIENDS)) chat.addMessage(m);
                else { unread.merge(u, 1, Integer::sum); Theme.toast(this, from.getFullName() + ": " + shorten(p.text)); }
                refreshList(); break;
            }
            case TYPING: if (u.equals(selected)) chat.showTyping(); break;
            default: break;
        }
    }

    // =====================================================  misc
    private void saveFriends() { try { FileManager.saveFriends(me.getUsername(), friends); } catch (ChatException e) { Theme.toast(this, e.getMessage()); } }
    private void saveRequests() { try { FileManager.saveRequests(me.getUsername(), requests); } catch (ChatException e) { Theme.toast(this, e.getMessage()); } }
    private void logout() { shutdown(); dispose(); new AuthFrame().setVisible(true); }
    private void openSettings() {
        Theme.Field bio = new Theme.Field("Bio / status"); bio.setText(me.getBio()); bio.setPreferredSize(new Dimension(300, 42));
        byte[][] photo = {me.getAvatar()};
        JButton pic = new JButton("Choose a new profile photo...");
        pic.addActionListener(e -> {
            JFileChooser fc = new JFileChooser(); fc.setFileFilter(new FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try { photo[0] = Theme.avatarBytes(fc.getSelectedFile()); pic.setText("Photo selected"); }
                catch (ChatException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "TalkNest", JOptionPane.WARNING_MESSAGE); }
            }
        });
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 8)); p.add(new JLabel("Bio / status")); p.add(bio); p.add(pic);
        if (JOptionPane.showConfirmDialog(this, p, "My Profile", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        me.setBio(bio.getText().trim()); me.setAvatar(photo[0]);
        try {
            Map<String, User> all = FileManager.loadUsers(); all.put(me.getUsername(), me); FileManager.saveUsers(all);
            shutdown(); dispose(); new MainFrame(me).setVisible(true);       // reopen so the new photo shows everywhere
        } catch (ChatException e) { Theme.toast(this, e.getMessage()); }
    }
}
