package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;

import io.javalin.http.Context;
import simple.domain.alert.AlertOverview;
import simple.service.AlertService;

public class AlertController {

    public final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    public void getAllActiveAlerts(Context context) {
        AlertOverview activeAlerts = alertService.getActiveByOfficeId(requireOfficeId(context));
        context.json(activeAlerts);
    }
}
