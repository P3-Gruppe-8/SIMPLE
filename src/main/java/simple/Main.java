package simple;

import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.JdbcDescriptorRepository;
import simple.dataaccess.jdbc.JdbcITStaffDAO;
import simple.dataaccess.jdbc.JdbcInventory;
import simple.dataaccess.jdbc.JdbcLoanAgreementRepository;
import simple.dataaccess.jdbc.JdbcLoanAlertDAO;
import simple.dataaccess.jdbc.JdbcLoanableDAO;
import simple.dataaccess.jdbc.JdbcLogEntryDAO;
import simple.dataaccess.jdbc.JdbcOfficeDAO;
import simple.dataaccess.jdbc.JdbcStockAlertDAO;
import simple.presentation.AlertController;
import simple.presentation.DescriptorController;
import simple.presentation.ITStaffController;
import simple.presentation.LoanController;
import simple.presentation.LoanableController;
import simple.presentation.LogController;
import simple.presentation.OfficeController;
import simple.presentation.Server;
import simple.service.AlertService;
import simple.service.DescriptorService;
import simple.service.ITStaffService;
import simple.service.InventoryService;
import simple.service.LoanService;
import simple.service.LoanableService;
import simple.service.LogService;
import simple.service.OfficeService;

public class Main {
    public static void main(String[] args) {

        DatabaseConnection db = new DatabaseConnection();

        // Applies pending database migrations before starting the server.
        db.migrate();

        // Use port from environment variables if available,
        // Azure supplies this port because it is what it opens
        String portValue = System.getenv("PORT");
        int port = (portValue == null || portValue.isBlank()) ? 7070 : Integer.parseInt(portValue);

        JdbcLogEntryDAO logEntryDAO = new JdbcLogEntryDAO();
        AlertService alertService =
                new AlertService(new JdbcStockAlertDAO(), new JdbcLoanAlertDAO(), logEntryDAO, new JdbcLoanableDAO());
        ITStaffService itStaffService = new ITStaffService(new JdbcITStaffDAO(), logEntryDAO);
        DescriptorService descriptorService =
                new DescriptorService(new JdbcDescriptorRepository(), alertService, itStaffService, logEntryDAO);
        InventoryService inventoryService = new InventoryService(new JdbcInventory());
        LoanableService loanableService =
                new LoanableService(new JdbcLoanableDAO(), alertService, itStaffService, logEntryDAO);
        LoanService loanService = new LoanService(
                new JdbcLoanAgreementRepository(), loanableService, alertService, itStaffService, logEntryDAO);

        OfficeService officeService = new OfficeService(new JdbcOfficeDAO(), itStaffService, logEntryDAO);
        LogService logService = new LogService(logEntryDAO);

        Server.start(
                port,
                new DescriptorController(descriptorService, inventoryService),
                new LoanableController(inventoryService, loanableService),
                new LoanController(loanService),
                new ITStaffController(itStaffService),
                new AlertController(alertService),
                new OfficeController(officeService),
                new LogController(logService));
    }
}
