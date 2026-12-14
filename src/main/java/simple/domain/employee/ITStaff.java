package simple.domain.employee;

// officeId is null for the default IT staff, who works in every office
public record ITStaff(int id, String userName, String firstName, String lastName, Integer officeId) {

    // the default IT staff can't be deleted, so someone can always log in
    public boolean isDefault() {
        return officeId == null;
    }

    public boolean worksIn(int officeId) {
        return isDefault() || this.officeId == officeId;
    }
}
