package simple.presentation;

/** One IT staff member in GET /staff. */
public record ITStaffDetails(int id, String username, String firstName, String lastName, boolean deletable) {}
