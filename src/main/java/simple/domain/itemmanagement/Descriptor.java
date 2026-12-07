package simple.domain.itemmanagement;

public record Descriptor(
        int id, String name, 
        boolean isLoanable, 
        int quantity, 
        String infoField, 
        String infoTemplate, 
        int officeId) {}
