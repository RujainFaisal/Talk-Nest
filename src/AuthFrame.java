import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Screen 1 (Login) and Screen 2 (Create Account) in one window, switched with a CardLayout. */
public class AuthFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    // login
    private final Theme.Field lUser = new Theme.Field("Enter your username");
    private final Theme.Pass lPass = new Theme.Pass("Enter your password");
    private final JLabel lErr = Theme.label(" ", Font.PLAIN, 13, Theme.RED);
    // sign up
    private final Theme.Field sName = new Theme.Field("Ali Khan"), sUser = new Theme.Field("ali_khan"), sAge = new Theme.Field("21"),
            sAns = new Theme.Field("Your answer"), sBio = new Theme.Field("Hey there! I am using TalkNest");
    private final Theme.Pass sPass = new Theme.Pass("8+ chars, 1 capital, 1 symbol"), sConf = new Theme.Pass("Repeat password");
    private final JComboBox<String> sQ = new JComboBox<>(new String[]{"What is your pet's name?", "What is your favourite teacher's name?", "In which city were you born?", "What is your favourite food?"});
    private final Theme.Pill male = new Theme.Pill("Male"), female = new Theme.Pill("Female");
    private final JLabel sErr = Theme.label(" ", Font.PLAIN, 13, Theme.RED);
    private final Friend photoHolder = new Friend("new", "+", 0, "", "", null);
    private Theme.Avatar photoView;

    public AuthFrame() {
        super("TalkNest");
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1100, 680); setMinimumSize(new Dimension(1000, 640)); setLocationRelativeTo(null);
        root.add(buildLogin(), "login"); root.add(buildSignup(), "signup");
        setContentPane(root);
    }

    // ---------------- shared hero panel ----------------
    private JPanel hero(int w, String sub) {
        Theme.Grad h = new Theme.Grad(Theme.PLUM, Theme.MAGENTA, 0) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create(); Theme.aa(g2);
                g2.setColor(new Color(168, 85, 247, 80)); g2.fillOval(getWidth() - 200, -120, 320, 320);
                g2.setColor(new Color(251, 146, 60, 70)); g2.fillOval(-90, getHeight() - 200, 300, 300); g2.dispose();
            }
        };
        h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS)); h.setPreferredSize(new Dimension(w, 0)); h.setBorder(new EmptyBorder(40, 44, 40, 40));
        JLabel name = Theme.label("<html>Talk<font color='#FDBA74'>Nest</font></html>", Font.BOLD, 44, Color.WHITE);
        JLabel s = Theme.label("<html><div style='width:" + (w - 120) + "px'>" + sub + "</div></html>", Font.PLAIN, 16, new Color(255, 255, 255, 215));
        Theme.Logo logo = new Theme.Logo(76);
        h.add(Box.createVerticalGlue()); h.add(logo); h.add(Box.createVerticalStrut(18)); h.add(name); h.add(Box.createVerticalStrut(14)); h.add(s); h.add(Box.createVerticalGlue());
        for (Component c : h.getComponents()) ((JComponent) c).setAlignmentX(0f);
        return h;
    }

    // ---------------- Screen 1: Login ----------------
    private JPanel buildLogin() {
        JPanel form = new JPanel(); form.setOpaque(false); form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(380, 400));
        JPanel forgot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); forgot.setOpaque(false); forgot.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        forgot.add(Theme.link("Forgot password?", Theme.VIOLET, this::forgot));
        Theme.GButton login = new Theme.GButton("Login", Theme.VIOLET, Theme.PINK); login.setPreferredSize(new Dimension(100, 50)); login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        login.addActionListener(e -> doLogin()); lUser.addActionListener(e -> doLogin()); lPass.addActionListener(e -> doLogin());
        form.add(Theme.label("Welcome back", Font.BOLD, 30, Theme.INK)); form.add(Box.createVerticalStrut(4));
        form.add(Theme.label("Log in to continue your conversations.", Font.PLAIN, 14, Theme.MUTED)); form.add(Box.createVerticalStrut(22));
        form.add(Theme.labeled("Username", lUser)); form.add(Box.createVerticalStrut(10));
        form.add(Theme.labeled("Password", lPass)); form.add(Box.createVerticalStrut(2)); form.add(forgot);
        form.add(Box.createVerticalStrut(6)); form.add(lErr); form.add(Box.createVerticalStrut(8)); form.add(login);
        for (Component c : form.getComponents()) ((JComponent) c).setAlignmentX(0f);

        JPanel centre = new JPanel(new GridBagLayout()); centre.setOpaque(false); centre.add(form);
        JPanel corner = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); corner.setOpaque(false); corner.setBorder(new EmptyBorder(0, 0, 22, 28));
        corner.add(Theme.label("New to TalkNest?", Font.PLAIN, 13, Theme.MUTED));
        corner.add(Theme.link("Sign Up", Theme.VIOLET, () -> { sErr.setText(" "); cards.show(root, "signup"); }));
        JPanel right = new JPanel(new BorderLayout()); right.setBackground(Theme.BG); right.add(centre, BorderLayout.CENTER); right.add(corner, BorderLayout.SOUTH);
        JPanel p = new JPanel(new BorderLayout()); p.add(hero(470, "Chat. Connect. Belong.<br><br>Real-time peer-to-peer messaging with your friends, right on your network."), BorderLayout.WEST);
        p.add(right, BorderLayout.CENTER); return p;
    }
    private void doLogin() {
        try {
            String u = lUser.getText().trim().toLowerCase(), pw = new String(lPass.getPassword());
            if (u.isEmpty() || pw.isEmpty()) throw new ChatException("Please enter your username and password.");
            User user = FileManager.loadUsers().get(u);
            if (user == null || !user.checkPassword(pw)) throw new ChatException("Wrong username or password.");
            new MainFrame(user).setVisible(true); dispose();
        } catch (ChatException ex) { lErr.setText(ex.getMessage()); }
    }
    private void forgot() {
        try {
            String u = JOptionPane.showInputDialog(this, "Enter your username:"); if (u == null) return;
            User user = FileManager.loadUsers().get(u.trim().toLowerCase());
            if (user == null) throw new ChatException("No account with that username.");
            String a = JOptionPane.showInputDialog(this, user.getSecQuestion()); if (a == null) return;
            if (!user.checkAnswer(a)) throw new ChatException("Wrong answer to the security question.");
            String np = JOptionPane.showInputDialog(this, "New password (8+ characters, 1 capital letter, 1 special character):"); if (np == null) return;
            String weak = weakness(np); if (weak != null) throw new ChatException(weak);
            user.setPassword(np);
            Map<String, User> all = FileManager.loadUsers(); all.put(user.getUsername(), user); FileManager.saveUsers(all);
            JOptionPane.showMessageDialog(this, "Password changed. You can log in now.");
        } catch (ChatException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "TalkNest", JOptionPane.WARNING_MESSAGE); }
    }

    /** Returns null when the password is strong, otherwise a message saying what is missing. */
    private static String weakness(String pw) {
        java.util.List<String> miss = new java.util.ArrayList<>();
        if (pw.length() < 8) miss.add("at least 8 characters");
        if (!pw.matches(".*[A-Z].*")) miss.add("one capital letter");
        if (!pw.matches(".*[^A-Za-z0-9].*")) miss.add("one special character (e.g. @ # $ !)");
        return miss.isEmpty() ? null : "Weak password. It needs " + String.join(", ", miss) + ".";
    }

    // ---------------- Screen 2: Create Account ----------------
    private JPanel buildSignup() {
        photoView = new Theme.Avatar(photoHolder, 72, 0);
        photoView.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        photoView.addMouseListener(new java.awt.event.MouseAdapter() { public void mouseClicked(java.awt.event.MouseEvent e) { pickPhoto(); } });
        ButtonGroup bg = new ButtonGroup(); bg.add(male); bg.add(female);
        JPanel gender = new JPanel(new GridLayout(1, 2, 8, 0)); gender.setOpaque(false); gender.add(male); gender.add(female);
        sQ.setFont(Theme.font(Font.PLAIN, 14)); sQ.setBackground(Color.WHITE);

        JPanel head = new JPanel(new BorderLayout(16, 0)); head.setOpaque(false);
        JPanel titles = new JPanel(); titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(Theme.label("Create your account", Font.BOLD, 26, Theme.INK));
        titles.add(Theme.link("Upload profile picture", Theme.VIOLET, this::pickPhoto));
        for (Component c : titles.getComponents()) ((JComponent) c).setAlignmentX(0f);
        head.add(photoView, BorderLayout.WEST); head.add(titles, BorderLayout.CENTER); head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));

        JPanel grid = new JPanel(new GridLayout(4, 2, 14, 4)); grid.setOpaque(false);
        grid.add(Theme.labeled("Full name", sName)); grid.add(Theme.labeled("Username", sUser));
        grid.add(Theme.labeled("Password", sPass)); grid.add(Theme.labeled("Confirm password", sConf));
        grid.add(Theme.labeled("Age", sAge)); grid.add(Theme.labeled("Gender", gender));
        grid.add(Theme.labeled("Security question", sQ)); grid.add(Theme.labeled("Answer", sAns));
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));

        Theme.GButton create = new Theme.GButton("Create Account", Theme.VIOLET, Theme.PINK);
        create.setPreferredSize(new Dimension(100, 50)); create.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50)); create.addActionListener(e -> doSignup());

        JPanel form = new JPanel(); form.setOpaque(false); form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS)); form.setBorder(new EmptyBorder(22, 44, 22, 44));
        form.add(Theme.link("<  Back to Login", Theme.VIOLET, () -> cards.show(root, "login"))); form.add(Box.createVerticalStrut(8));
        form.add(head); form.add(Box.createVerticalStrut(10)); form.add(grid);
        form.add(Theme.labeled("Bio / status (optional)", sBio)); form.add(sErr); form.add(Box.createVerticalStrut(6)); form.add(create);
        for (Component c : form.getComponents()) ((JComponent) c).setAlignmentX(0f);
        JPanel right = new JPanel(new BorderLayout()); right.setBackground(Theme.BG); right.add(form, BorderLayout.CENTER);
        JPanel p = new JPanel(new BorderLayout()); p.add(hero(330, "Join the nest.<br><br>Create your account in a minute and start chatting."), BorderLayout.WEST); p.add(right, BorderLayout.CENTER);
        return p;
    }
    private void pickPhoto() {
        JFileChooser fc = new JFileChooser(); fc.setFileFilter(new FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { photoHolder.setAvatar(Theme.avatarBytes(fc.getSelectedFile())); photoView.refresh(); }
        catch (ChatException ex) { sErr.setText(ex.getMessage()); }
    }
    private void doSignup() {
        try {
            String name = sName.getText().trim(), u = sUser.getText().trim().toLowerCase(), pw = new String(sPass.getPassword()), cf = new String(sConf.getPassword());
            String ans = sAns.getText().trim();
            if (name.isEmpty() || u.isEmpty() || pw.isEmpty() || sAge.getText().trim().isEmpty() || ans.isEmpty()) throw new ChatException("Please fill in all required fields.");
            if (!name.matches("\\p{L}[\\p{L} .'\\-]{1,39}")) throw new ChatException("Full name must contain letters only (no numbers).");
            if (!u.matches("[a-z0-9_]{3,20}")) throw new ChatException("Username: 3-20 letters, digits or underscore only.");
            String weak = weakness(pw); if (weak != null) throw new ChatException(weak);
            if (!pw.equals(cf)) throw new ChatException("Passwords do not match.");
            int age;
            try { age = Integer.parseInt(sAge.getText().trim()); } catch (NumberFormatException e) { throw new ChatException("Age must be a number."); }
            if (age < 10 || age > 100) throw new ChatException("Please enter a valid age (10-100).");
            if (!male.isSelected() && !female.isSelected()) throw new ChatException("Please choose your gender.");
            Map<String, User> all = FileManager.loadUsers();
            if (all.containsKey(u)) throw new ChatException("That username is already taken.");
            all.put(u, new User(u, name, age, male.isSelected() ? "Male" : "Female", sBio.getText().trim(), photoHolder.getAvatar(), pw, (String) sQ.getSelectedItem(), ans));
            FileManager.saveUsers(all);
            JOptionPane.showMessageDialog(this, "Account created! You can log in now.");
            lUser.setText(u); lPass.setText(""); lErr.setText(" "); cards.show(root, "login");
        } catch (ChatException ex) { sErr.setText(ex.getMessage()); }
    }
}
