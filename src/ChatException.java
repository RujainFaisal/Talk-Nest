/** Custom checked exception used for every expected problem (bad input, offline friend, file errors). */
public class ChatException extends Exception {
    public ChatException(String message) { super(message); }
    public ChatException(String message, Throwable cause) { super(message, cause); }
}
