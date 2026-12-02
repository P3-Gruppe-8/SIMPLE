package simple.domain.logging;

public class LogEntry {

    private final LogEntryType type;
    private final int officeId;
    private Integer itStaffId, shelfId, descriptorId, loanableId, loanId;
    private Integer stockAlertId, loanAlertId, inactivityAlertId, quantityDelta;
    private String borrower, info;

    public LogEntry(LogEntryType type, int officeId) {
        this.type = type;
        this.officeId = officeId;
    }

    public LogEntry itStaff(int id) {
        this.itStaffId = id;
        return this;
    }

    public LogEntry shelf(int id) {
        this.shelfId = id;
        return this;
    }

    public LogEntry descriptor(int id) {
        this.descriptorId = id;
        return this;
    }

    public LogEntry quantity(int quantityDelta) {
        this.quantityDelta = quantityDelta;
        return this;
    }

    public LogEntry loanable(int id) {
        this.loanableId = id;
        return this;
    }

    public LogEntry loan(int id) {
        this.loanId = id;
        return this;
    }

    public LogEntry stockAlert(int id) {
        this.stockAlertId = id;
        return this;
    }

    public LogEntry loanAlert(int id) {
        this.loanAlertId = id;
        return this;
    }

    public LogEntry inactivityAlert(int id) {
        this.inactivityAlertId = id;
        return this;
    }

    public LogEntry borrower(String name) {
        this.borrower = name;
        return this;
    }

    public LogEntry info(String info) {
        this.info = info;
        return this;
    }

    public LogEntryType getType() {
        return type;
    }

    public int getOfficeId() {
        return officeId;
    }

    public Integer getItStaffId() {
        return itStaffId;
    }

    public Integer getShelfId() {
        return shelfId;
    }

    public Integer getDescriptorId() {
        return descriptorId;
    }

    public Integer getQuantity() {
        return quantityDelta;
    }

    public Integer getLoanableId() {
        return loanableId;
    }

    public Integer getLoanId() {
        return loanId;
    }

    public Integer getStockAlertId() {
        return stockAlertId;
    }

    public Integer getLoanAlertId() {
        return loanAlertId;
    }

    public Integer getInactivityAlertId() {
        return inactivityAlertId;
    }

    public String getBorrower() {
        return borrower;
    }

    public String getInfo() {
        return info;
    }
}
