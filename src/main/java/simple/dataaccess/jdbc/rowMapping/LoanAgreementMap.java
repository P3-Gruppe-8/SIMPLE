package simple.dataaccess.jdbc.rowMapping;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import simple.domain.employee.ITStaff;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;

public class LoanAgreementMap {
    public static LoanAgreement mapRow(ResultSet result) throws SQLException {

        Loanable loanable = LoanableMap.mapRow(result);
        ITStaff lender = new ITStaff(
                result.getInt("lender_id"),
                result.getString("lender_username"),
                result.getString("lender_first_name"),
                result.getString("lender_last_name"),
                result.getInt("lender_office_id"));

        return new LoanAgreement(
                result.getInt("loan_id"),
                result.getObject("loan_time", OffsetDateTime.class),
                result.getObject("agreed_return_date", OffsetDateTime.class),
                result.getString("borrower"),
                lender,
                result.getString("note"),
                result.getObject("actual_return_date", OffsetDateTime.class),
                loanable);
    }
}
