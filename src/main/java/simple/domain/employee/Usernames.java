package simple.domain.employee;

import java.util.Locale;

/** The rule for usernames, for IT staff and borrowers alike. */
public class Usernames {

    public static String normalize(String username) {
        if (username == null) {
            return null;
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
