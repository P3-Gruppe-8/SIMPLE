package simple.domain.employee;

public record ITStaffRegistration(String username, String firstName, String lastName) {
    public ITStaffRegistration {
        username = Usernames.normalize(username);
    }
}
