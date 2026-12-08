package simple.dataaccess.dao;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.LoanAlertLogEntry;

public interface LoanAlertDAO {
    ArrayList<LoanAlert> getActiveAlerts(int officeId);

    ArrayList<LoanAlert> raiseAlertsIfNeeded(int officeId);

    Optional<LoanAlertLogEntry> clearAlertIfNeeded(int loanAgreementId);
}
