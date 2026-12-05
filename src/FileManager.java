import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** All data storage lives here: plain files only, no database. */
public final class FileManager {
    private FileManager() {}
    private static final File ROOT = new File("TalkNestData");

    public static String hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private static File userDir(String u) { File d = new File(ROOT, u); d.mkdirs(); return d; }

    @SuppressWarnings("unchecked")
    private static <T> T read(File f, T fallback) {
        if (!f.exists()) return fallback;
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            return (T) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            File bad = new File(f.getPath() + ".bad");      // corrupt file: keep a backup, start fresh
            bad.delete(); f.renameTo(bad);
            return fallback;
        }
    }
    private static void write(File f, Object o) throws ChatException {
        f.getParentFile().mkdirs();
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(f)))) {
            out.writeObject(o);
        } catch (IOException e) { throw new ChatException("Could not save " + f.getName(), e); }
    }

    // ---- accounts ----
    public static Map<String, User> loadUsers() { return read(new File(ROOT, "users.dat"), new HashMap<String, User>()); }
    public static void saveUsers(Map<String, User> m) throws ChatException { write(new File(ROOT, "users.dat"), new HashMap<>(m)); }

    // ---- friends and requests ----
    public static List<Friend> loadFriends(String u) { return read(new File(userDir(u), "friends.dat"), new ArrayList<Friend>()); }
    public static void saveFriends(String u, List<Friend> l) throws ChatException { write(new File(userDir(u), "friends.dat"), new ArrayList<>(l)); }
    public static List<Friend> loadRequests(String u) { return read(new File(userDir(u), "requests.dat"), new ArrayList<Friend>()); }
    public static void saveRequests(String u, List<Friend> l) throws ChatException { write(new File(userDir(u), "requests.dat"), new ArrayList<>(l)); }

    // ---- chat history: one text file per friend, one line per message ----
    private static File chatFile(String me, String friend) { return new File(userDir(me), "chat_" + friend + ".txt"); }

    public static void appendMessage(String me, String friend, Message m) throws ChatException {
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(chatFile(me, friend), true), StandardCharsets.UTF_8))) {
            w.write(m.getTime() + "\t" + m.getSender() + "\t" + esc(m.getText()));
            w.newLine();
        } catch (IOException e) { throw new ChatException("Could not save the message.", e); }
    }
    public static List<Message> loadChat(String me, String friend) {
        List<Message> list = new ArrayList<>();
        File f = chatFile(me, friend);
        if (!f.exists()) return list;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t", 3);
                if (p.length < 3) continue;                  // skip damaged lines
                try { list.add(new Message(p[1], unesc(p[2]), Long.parseLong(p[0]))); } catch (NumberFormatException ignored) { }
            }
        } catch (IOException e) { System.err.println("Chat read problem: " + e.getMessage()); }
        return list;
    }
    public static void deleteChat(String me, String friend) { chatFile(me, friend).delete(); }

    private static String esc(String s) { return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", ""); }
    private static String unesc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) { char n = s.charAt(++i); b.append(n == 'n' ? '\n' : n == 't' ? '\t' : n); }
            else b.append(c);
        }
        return b.toString();
    }
}
