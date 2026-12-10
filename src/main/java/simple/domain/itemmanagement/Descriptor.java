package simple.domain.itemmanagement;

public record Descriptor(
        int id, String name, boolean isLoanable, int quantity, String infoField, String infoTemplate, int officeId) {

    public Descriptor withQuantity(int quantity) {
        return new Descriptor(id, name, isLoanable, quantity, infoField, infoTemplate, officeId);
    }
}
