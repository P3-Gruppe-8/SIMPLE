package simple.dataaccess.jdbc.rowMapping;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import simple.domain.logging.LogEntryType;
import simple.domain.logging.LogEntryView;

public class LogEntryViewMap {
    public static final LogEntryView mapRow(ResultSet result) throws SQLException {
        return new LogEntryView(
                result.getInt("entry_id"),
                LogEntryType.valueOf(result.getString("entry_type")),
                result.getObject("entry_time", OffsetDateTime.class),
                result.getString("staff_username"),
                result.getString("descriptor_name"),
                result.getObject("quantity_delta", Integer.class),
                result.getObject("unit_number", Integer.class),
                result.getString("loanable_barcode"),
                result.getObject("agreed_return_date", OffsetDateTime.class),
                result.getObject("actual_return_date", OffsetDateTime.class),
                result.getString("lender_username"),
                result.getObject("stock_alert_min_quantity", Integer.class),
                result.getString("alert_urgency"),
                result.getString("borrower"),
                result.getString("info"));
    }
}
