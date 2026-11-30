package simple.presentation;

/** One IT staff member in GET /staff, and the JSON body of POST /staff. */
public record ITStaffDetails(String username, String firstName, String lastName) {}
