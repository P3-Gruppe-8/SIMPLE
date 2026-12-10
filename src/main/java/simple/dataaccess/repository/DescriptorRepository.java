package simple.dataaccess.repository;

import java.util.List;
import java.util.Optional;
import simple.domain.exception.ActiveLoanException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.LastBarcodeException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;

public interface DescriptorRepository {

    /*
     * public Optional<Descriptor> findById(int id);
     *
     * public Optional<Descriptor> findByName(String name);
     *
     * public List<Descriptor> findAll();
     */

    /**
     * Adjusts the stored stock quantity by the given amount.
     *
     * @param descriptorId the ID of the descriptor to update
     * @param change        the quantity adjustment, positive for restocking
     *                      and negative for write-offs
     * @return {@code true} if a descriptor row was updated,
     *         or {@code false} if no descriptor matched the ID
     * @throws DataAccessException if the database operation fails,
     *                             including when the resulting quantity would be
     *                             negative
     */
    public Optional<Descriptor> changeQuantity(String barcode, int officeId, int delta);

    public Optional<Descriptor> findByBarcode(String barcode, int officeId);

    /** All barcodes of a descriptor, oldest first. */
    public List<String> findBarcodes(int descriptorId, int officeId);

    public boolean softDelete(int descriptorId, int officeId);

    /**
     * Soft deletes a loanable descriptor and all its units in one transaction.
     *
     * @return the IDs of the deleted units
     * @throws ActiveLoanException if any unit is on loan; nothing is deleted then
     */
    public List<Integer> softDeleteLoanableDescriptor(int descriptorId, int officeId);

    public Descriptor createNewConsumableDescriptor(ConsumableRegistration registration, int officeId);

    public Descriptor createLoanableDescriptor(LoanableDescriptorRegistration registration, int officeId);

    /**
     * Adds another barcode to an existing consumable descriptor.
     *
     * @return the descriptor, or empty if no consumable descriptor has this ID in the office
     * @throws AlreadyExistsException if the barcode already belongs to an item type in the office
     */
    public Optional<Descriptor> addBarcode(int descriptorId, String barcode, int officeId);

    /**
     * Removes one barcode from a consumable descriptor.
     *
     * @return {@code true} if it was removed, {@code false} if the descriptor has no such barcode
     * @throws LastBarcodeException if it is the descriptor's only barcode; nothing is removed then
     */
    public boolean deleteBarcode(int descriptorId, String barcode, int officeId);
}
