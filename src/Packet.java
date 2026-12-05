import java.io.Serializable;

/** The unit that travels over the socket between two TalkNest apps. */
public class Packet implements Serializable {
    private static final long serialVersionUID = 1L;
    public enum Type { REQUEST, ACCEPT, REJECT, MESSAGE, TYPING }
    public final Type type;
    public final Friend from;   // sender's public profile
    public final String text;
    public final long time = System.currentTimeMillis();

    public Packet(Type type, Friend from, String text) { this.type = type; this.from = from; this.text = text; }
}
