import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Peer-to-peer networking (multithreaded):
 *  - a ServerSocket thread receives packets from friends,
 *  - an announce thread tells the local network "I am <username>, reach me on port X" (UDP),
 *  - a discovery thread listens for the same announcements and keeps the online-users list.
 */
public class NetworkService {
    public interface Listener { void onPacket(Packet p); void onPresenceChanged(); }
    public static class Peer { final String ip, fullName; final int port; volatile long seen = System.currentTimeMillis();
        Peer(String ip, int port, String fullName) { this.ip = ip; this.port = port; this.fullName = fullName; } }

    private static final String GROUP = "230.0.0.1";
    private static final int DISCOVERY_PORT = 45454;
    private final User me;
    private final Listener listener;
    private final Map<String, Peer> online = new ConcurrentHashMap<>();
    private ServerSocket server;
    private volatile boolean running;

    public NetworkService(User me, Listener listener) { this.me = me; this.listener = listener; }

    public void start() throws ChatException {
        try { server = new ServerSocket(0); }                       // 0 = pick any free port automatically
        catch (IOException e) { throw new ChatException("Could not open a network port.", e); }
        running = true;
        spawn("tn-accept", this::acceptLoop);
        spawn("tn-announce", this::announceLoop);
        spawn("tn-discover", this::discoverLoop);
    }
    public void stop() {
        if (!running) return;
        running = false;
        broadcast(("TALKNEST|BYE|" + me.getUsername()).getBytes(StandardCharsets.UTF_8));
        try { server.close(); } catch (IOException ignored) { }
    }
    private void spawn(String name, Runnable r) { Thread t = new Thread(r, name); t.setDaemon(true); t.start(); }

    // ---------- receiving ----------
    private void acceptLoop() {
        while (running) {
            try { Socket s = server.accept(); spawn("tn-conn", () -> handle(s)); }
            catch (IOException e) { if (running) System.err.println("Accept error: " + e.getMessage()); }
        }
    }
    private void handle(Socket s) {
        try (Socket sock = s) {
            sock.setSoTimeout(5000);
            ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(sock.getInputStream()));
            Object o = in.readObject();
            if (o instanceof Packet) listener.onPacket((Packet) o);
        } catch (IOException | ClassNotFoundException e) { System.err.println("Bad packet: " + e.getMessage()); }
    }

    // ---------- sending ----------
    public void send(String toUser, Packet p) throws ChatException {
        Peer peer = online.get(toUser);
        if (peer == null) throw new ChatException(toUser + " is offline right now.");
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(peer.ip, peer.port), 2500);
            ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(s.getOutputStream()));
            out.writeObject(p); out.flush();
        } catch (IOException e) { throw new ChatException("Could not reach " + toUser + ".", e); }
    }

    // ---------- discovery ----------
    private void broadcast(byte[] data) {
        try (MulticastSocket ms = new MulticastSocket()) {
            ms.setTimeToLive(1);
            ms.send(new DatagramPacket(data, data.length, InetAddress.getByName(GROUP), DISCOVERY_PORT));
        } catch (IOException ignored) { }
        try (DatagramSocket ds = new DatagramSocket()) {
            ds.setBroadcast(true);
            ds.send(new DatagramPacket(data, data.length, InetAddress.getByName("255.255.255.255"), DISCOVERY_PORT));
        } catch (IOException ignored) { }
    }
    private void announceLoop() {
        byte[] hello = ("TALKNEST|HI|" + me.getUsername() + "|" + server.getLocalPort() + "|" + me.getFullName()).getBytes(StandardCharsets.UTF_8);
        while (running) {
            broadcast(hello);
            try { Thread.sleep(2000); } catch (InterruptedException e) { return; }
        }
    }
    private void discoverLoop() {
        try (MulticastSocket ms = new MulticastSocket(null)) {
            ms.setReuseAddress(true);
            ms.bind(new InetSocketAddress(DISCOVERY_PORT));
            try { ms.joinGroup(InetAddress.getByName(GROUP)); } catch (IOException e) { System.err.println("Multicast join failed, using broadcast only."); }
            ms.setSoTimeout(1000);
            byte[] buf = new byte[1024];
            while (running) {
                try {
                    DatagramPacket dp = new DatagramPacket(buf, buf.length);
                    ms.receive(dp);
                    parse(new String(dp.getData(), 0, dp.getLength(), StandardCharsets.UTF_8), dp.getAddress().getHostAddress());
                } catch (SocketTimeoutException ignored) { }
                expire();
            }
        } catch (IOException e) { System.err.println("Discovery stopped: " + e.getMessage()); }
    }
    private void parse(String msg, String ip) {
        String[] p = msg.split("\\|", 5);
        if (p.length < 3 || !p[0].equals("TALKNEST") || p[2].equals(me.getUsername())) return;
        if (p[1].equals("BYE")) { if (online.remove(p[2]) != null) listener.onPresenceChanged(); return; }
        if (p[1].equals("HI") && p.length == 5) {
            try {
                Peer fresh = new Peer(ip, Integer.parseInt(p[3]), p[4]);
                Peer old = online.put(p[2], fresh);
                if (old == null || old.port != fresh.port || !old.ip.equals(fresh.ip)) listener.onPresenceChanged();
            } catch (NumberFormatException ignored) { }
        }
    }
    private void expire() {
        long now = System.currentTimeMillis();
        boolean changed = online.values().removeIf(pe -> now - pe.seen > 8000);
        if (changed) listener.onPresenceChanged();
    }

    public boolean isOnline(String u) { return online.containsKey(u); }
    public Peer find(String u) { return online.get(u); }
    public String fullNameOf(String u) { Peer p = online.get(u); return p == null ? u : p.fullName; }
}
