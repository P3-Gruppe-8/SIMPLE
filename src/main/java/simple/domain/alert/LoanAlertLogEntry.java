package simple.domain.alert;

public record LoanAlertLogEntry(int id, Urgency urgency, boolean active, boolean muted, int loanAgreementId) {

}
