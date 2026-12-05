/** The logged-in account owner. Stores hashed password and security answer. */
public class User extends Person {
    private static final long serialVersionUID = 1L;
    private String passHash, secQuestion, secAnswerHash;

    public User(String username, String fullName, int age, String gender, String bio, byte[] avatar,
                String password, String secQuestion, String secAnswer) {
        super(username, fullName, age, gender, bio, avatar);
        this.secQuestion = secQuestion;
        setPassword(password);
        this.secAnswerHash = FileManager.hash(secAnswer.trim().toLowerCase());
    }
    public void setPassword(String pw) { passHash = FileManager.hash(username + pw); }
    public boolean checkPassword(String pw) { return passHash.equals(FileManager.hash(username + pw)); }
    public boolean checkAnswer(String a) { return secAnswerHash.equals(FileManager.hash(a.trim().toLowerCase())); }
    public String getSecQuestion() { return secQuestion; }
    /** Public snapshot of this user that is safe to send to another person (no password data). */
    public Friend toFriend(boolean withPhoto) {
        return new Friend(username, fullName, age, gender, bio, withPhoto ? avatar : null);
    }
    @Override public String subtitle() { return "@" + username + " (you)"; }
}
