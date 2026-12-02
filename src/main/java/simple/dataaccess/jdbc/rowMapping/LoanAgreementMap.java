package simple.dataaccess.jdbc.rowMapping;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementLogEntry;

public class LoanAgreementMap {
    public static LoanAgreement mapRow(ResultSet result) throws SQLException {

        Loanable loanable = LoanableMap.mapRow(result);

        return new LoanAgreement(
                result.getInt("loan_id"),
                result.getObject("loan_time", OffsetDateTime.class),
                result.getObject("agreed_return_date", OffsetDateTime.class),
                result.getString("borrower"),
                result.getString("lender_id"),
                result.getString("note"),
                result.getObject("actual_return_date", OffsetDateTime.class),
                loanable);
    }

    public static LoanAgreementLogEntry mapLogRow(ResultSet result) throws SQLException {

        return new LoanAgreementLogEntry(
                result.getInt("loan_id"),
                result.getObject("loan_time", OffsetDateTime.class),
                result.getObject("agreed_return_date", OffsetDateTime.class),
                result.getString("borrower"),
                result.getString("lender_id"),
                result.getString("note"),
                result.getObject("actual_return_date", OffsetDateTime.class),
                result.getInt("loanable_id"));
    }
}
