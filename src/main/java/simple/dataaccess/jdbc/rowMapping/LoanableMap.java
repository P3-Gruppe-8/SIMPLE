package simple.dataaccess.jdbc.rowMapping;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableLogEntry;

public class LoanableMap {
    public static final Loanable mapRow(ResultSet result) throws SQLException {

        Descriptor descriptor = DescriptorMap.mapRow(result);

        return new Loanable(
                result.getInt("loanable_id"),
                result.getString("loanable_barcode"),
                result.getInt("unit_number"),
                result.getString("loanable_info_field"),
                result.getObject("loanable_deleted", OffsetDateTime.class),
                descriptor);
    }

        public static final LoanableLogEntry mapLogRow(ResultSet result) throws SQLException {

        return new LoanableLogEntry(
                result.getInt("loanable_id"),
                result.getString("loanable_barcode"),
                result.getInt("unit_number"),
                result.getString("loanable_info_field"),
                result.getObject("loanable_deleted", OffsetDateTime.class),
                result.getInt("descriptor_id"));
    }
}
