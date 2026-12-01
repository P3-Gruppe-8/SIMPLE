package simple.dataaccess.jdbc;

import java.sql.*;
import java.util.ArrayList;
import simple.dataaccess.config.Databaseconnection;
import simple.dataaccess.jdbc.rowMapping.DescriptorMap;
import simple.dataaccess.jdbc.rowMapping.LoanableMap;
import simple.domain.exception.DataAccessException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Inventory;
import simple.domain.itemmanagement.Loanable;
import simple.domain.repository.InventoryRepository;

public class JdbcInventory implements InventoryRepository {

    @Override
    public Inventory getInventoryByOffice(int officeId) {

        ArrayList<Descriptor> consumables = new ArrayList<Descriptor>();
        ArrayList<Descriptor> loanableDescriptors = new ArrayList<Descriptor>();
        ArrayList<Loanable> loanables = new ArrayList<Loanable>();

        String Sql = """
                SELECT descriptors.*,
                       loanables.loanable_id,
                       loanables.loanable_barcode,
                       loanables.unit_number,
                       loanables.loanable_info_field,
                       loanables.loanable_deleted,
                       loanables.shelf_id
                FROM descriptors
                LEFT JOIN loanables
                  ON loanables.descriptor_id = descriptors.descriptor_id
                 AND descriptors.is_loanable = true
                 AND loanables.loanable_deleted IS NULL
                WHERE descriptors.office_id = ?
                  AND descriptors.descriptor_deleted IS NULL
                ORDER BY descriptors.descriptor_name, descriptors.descriptor_id, loanables.unit_number
                """;

        Databaseconnection databaseConnection = new Databaseconnection();

        try (Connection connection = databaseConnection.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(Sql)) {
            statement.setInt(1, officeId);

            try (ResultSet result = statement.executeQuery()) {
                int previousId = -1;
                while (result.next()) {
                    Descriptor descriptor = DescriptorMap.mapRow(result);
                    if (!descriptor.is_loanable()) {
                        consumables.add(descriptor);
                        continue;
                    }
                    // a loanable descriptor has one row per loanable
                    if (descriptor.id() != previousId) {
                        loanableDescriptors.add(descriptor);
                        previousId = descriptor.id();
                    }
                    if (result.getObject("loanable_id", Integer.class) != null) {
                        loanables.add(LoanableMap.mapRow(result));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: Failed to load inventory for office " + officeId, e);
        }

        return new Inventory(consumables, loanableDescriptors, loanables);
    }
    ;
}
