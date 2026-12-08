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
                result.getObject("unit_number", Integer.class),
                result.getObject("quantity_delta", Integer.class),
                result.getString("borrower"),
                result.getString("info"));
    }
}
