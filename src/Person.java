import java.io.Serializable;

/** Abstract base class for everybody in the app (OOP: abstraction + inheritance). */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;
    protected final String username;
    protected String fullName, gender, bio;
    protected int age;
    protected byte[] avatar;

    protected Person(String username, String fullName, int age, String gender, String bio, byte[] avatar) {
        this.username = username; this.fullName = fullName; this.age = age;
        this.gender = gender; this.bio = bio == null ? "" : bio; this.avatar = avatar;
    }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public int getAge() { return age; }
    public String getGender() { return gender; }
    public String getBio() { return bio; }
    public byte[] getAvatar() { return avatar; }
    public void setBio(String bio) { this.bio = bio; }
    public void setAvatar(byte[] avatar) { this.avatar = avatar; }
    public String initial() { return fullName == null || fullName.isEmpty() ? "?" : fullName.substring(0, 1).toUpperCase(); }
    /** Each subclass describes itself differently (polymorphism). */
    public abstract String subtitle();
}
