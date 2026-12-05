/** A contact or a pending request: a public profile snapshot of another user. */
public class Friend extends Person {
    private static final long serialVersionUID = 1L;
    private long since = System.currentTimeMillis();

    public Friend(String username, String fullName, int age, String gender, String bio, byte[] avatar) {
        super(username, fullName, age, gender, bio, avatar);
    }
    public long getSince() { return since; }
    public void setSince(long since) { this.since = since; }
    @Override public String subtitle() { return "@" + username; }
}
