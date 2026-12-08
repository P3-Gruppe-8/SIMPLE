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
import simple.presentation.OfficeController;
import simple.presentation.Server;
import simple.service.AlertService;
import simple.service.DescriptorService;
import simple.service.ITStaffService;
import simple.service.InventoryService;
import simple.service.LoanService;
import simple.service.LoanableService;
import simple.service.OfficeService;

public class Main {
        public static void main(String[] args) {

                DatabaseConnection db = new DatabaseConnection();

                // Applies pending database migrations before starting the server.
                db.migrate();

                // Test af existsByUsername:

                // ITStaffService itStaffService = new ITStaffService(new JdbcITStaffDAO());
                // System.out.println(itStaffService.existsByUsername("demo.anna", 1));
                // System.out.println(itStaffService.existsByUsername("demo.victor", 1));

                // Test af getOverviewByOffice
                // InventoryService inventoryService = new InventoryService(new
                // JdbcInventory());
                // // Get alerts by office id test:

                // AlertService alertService = new AlertService(new JdbcStockAlertDAO(), new
                // JdbcLoanAlertDAO());

                // System.out.println("Stock alerts:");
                // alertService.getActiveByOfficeId(1).stockAlerts().forEach(System.out::println);

                // System.out.println("Loan alerts:");
                // alertService.getActiveByOfficeId(1).loanAlerts().forEach(System.out::println);

                // // Test af existsByUsername:

                // ITStaffService itStaffService = new ITStaffService(new JdbcITStaffDAO());
                // System.out.println(itStaffService.existsByUsername("demo.anna", 1));
                // System.out.println(itStaffService.existsByUsername("demo.victor", 1));

                // // Test af getOverviewByOffice
                // InventoryService inventoryService = new InventoryService(new
                // JdbcInventory());

                // Inventory inventory = inventoryService.getOverviewByOffice(1);

                // System.out.println("Consumables:");
                // inventory.consumables().forEach(System.out::println);

                // System.out.println("Loanables:");
                // inventory.loanables().forEach(System.out::println);

                // // Tests af findByBarcode og changeQuantity på descriptor

                // JdbcDescriptorRepository jdbcDescriptorRepository = new
                // JdbcDescriptorRepository();

                // Optional<Descriptor> descriptor1 = jdbcDescriptorRepository
                // .findByBarcode("2001000000012", 1);

                // System.out.println("Quantaty før ændring: " +
                // descriptor1.orElseThrow().quantity());

                // descriptor1 = jdbcDescriptorRepository.changeQuantity("2001000000012", 1, 1);

                // System.out.println(
                // "Quantaty efter ændring: " + descriptor1.orElseThrow().quantity());

                // Use port from environment variables if available,
                // Azure supplies this port because it is what it opens
                String portValue = System.getenv("PORT");
                int port = (portValue == null || portValue.isBlank()) ? 7070 : Integer.parseInt(portValue);

                JdbcLogEntryDAO logEntryDAO = new JdbcLogEntryDAO();
                AlertService alertService = new AlertService(new JdbcStockAlertDAO(), new JdbcLoanAlertDAO(),
                                logEntryDAO);
                ITStaffService itStaffService = new ITStaffService(new JdbcITStaffDAO(), logEntryDAO);
                DescriptorService descriptorService = new DescriptorService(new JdbcDescriptorRepository(),
                                alertService, itStaffService, logEntryDAO);
                InventoryService inventoryService = new InventoryService(new JdbcInventory());
                LoanableService loanableService = new LoanableService(new JdbcLoanableDAO(), alertService,
                                itStaffService, logEntryDAO);
                LoanService loanService = new LoanService(
                                new JdbcLoanAgreementRepository(), loanableService, alertService, itStaffService,
                                logEntryDAO);

                OfficeService officeService = new OfficeService(new JdbcOfficeDAO());

                Server.start(port,
                                new DescriptorController(descriptorService, inventoryService),
                                new LoanableController(inventoryService),
                                new LoanController(loanService),
                                new ITStaffController(itStaffService),
                                new AlertController(alertService),
                                new OfficeController(officeService));
        }
}
