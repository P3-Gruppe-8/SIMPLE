package simple.domain.alert;

import java.time.OffsetDateTime;

import simple.domain.transactionmanagement.LoanAgreement;

public record LoanAlert(int id, Urgency urgency, OffsetDateTime active, boolean muted, LoanAgreement loanAgreement) {
}
