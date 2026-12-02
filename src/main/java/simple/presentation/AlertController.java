package simple.presentation;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import io.javalin.http.Context;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.StockAlert;
import simple.domain.alert.Urgency;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.service.AlertService;

public class AlertController {

        public final AlertService alertService;

        public AlertController(AlertService alertService) {
                this.alertService = alertService;
        }

        // TODO: remove when service layer is finished
        private static final List<StockAlert> DUMMY_ALERTS_STOCK = List.of(
                        new StockAlert(1, Urgency.INFO, true, false, 10,
                                        new Descriptor(1, "Printer_Cartridge", false, 15, "info_fields",
                                                        "info_templates", 1)),
                        new StockAlert(2, Urgency.WARNING, true, false, 10,
                                        new Descriptor(2, "Pencil", false, 10, "info_fields", "info_templates", 1)),
                        new StockAlert(3, Urgency.CRITICAL, true, false, 10,
                                        new Descriptor(3, "3D_Fillament", false, 0, "info_fields", "info_templates",
                                                        1)));

        private static final List<LoanAlert> DUMMY_ALERTS_STOCK_2 = List.of(
                        new LoanAlert(4, Urgency.INFO, true, false,
                                        new LoanAgreement(1,
                                                        OffsetDateTime.parse("2026-11-20T09:15:30.125272274Z"),
                                                        OffsetDateTime.parse("2026-12-04T17:00:00.000000000Z"),
                                                        "lauritz", "note", null,
                                                        new Loanable(1, "barcode", 1, "Infofield", null,
                                                                        new Descriptor(3, "3D_Fillament", true, 0,
                                                                                        "info_fields", "info_templates",
                                                                                        1),
                                                                        1))),
                        new LoanAlert(5, Urgency.WARNING, true, false,
                                        new LoanAgreement(2,
                                                        OffsetDateTime.parse("2026-10-25T14:22:10.000000000Z"),
                                                        OffsetDateTime.parse("2026-11-29T17:00:00.000000000Z"),
                                                        "anne", "overdue by 3 days", null,
                                                        new Loanable(2, "BC-0042", 2, "Printer", null,
                                                                        new Descriptor(7, "3D_Printer", true, 1,
                                                                                        "info_fields", "info_templates",
                                                                                        2),
                                                                        1))),
                        new LoanAlert(6, Urgency.CRITICAL, true, false,
                                        new LoanAgreement(3,
                                                        OffsetDateTime.parse("2026-10-10T08:45:12.000000000Z"),
                                                        OffsetDateTime.parse("2026-11-10T17:00:00.000000000Z"),
                                                        "mikkel", "damaged item reported", null,
                                                        new Loanable(3, "BC-0099", 3, "Nozzle", null,
                                                                        new Descriptor(5, "Nozzle", true, 2,
                                                                                        "info_fields", "info_templates",
                                                                                        1),
                                                                        2))));

        // TODO: change when service layer is finished
        public void getDummyAlerts(Context context) {
                List<Object> DUMMY_ALERTS = new ArrayList<>();

                DUMMY_ALERTS.add(DUMMY_ALERTS_STOCK);
                DUMMY_ALERTS.add(DUMMY_ALERTS_STOCK_2);

                context.json(DUMMY_ALERTS);
        }
}
