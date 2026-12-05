/** One chat message (stored line by line in a text file). */
public class Message {
    private final String sender, text;
    private final long time;
    public Message(String sender, String text, long time) { this.sender = sender; this.text = text; this.time = time; }
    public String getSender() { return sender; }
    public String getText() { return text; }
    public long getTime() { return time; }
}
