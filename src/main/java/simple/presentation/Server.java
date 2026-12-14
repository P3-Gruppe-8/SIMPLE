package simple.presentation;

import static io.javalin.apibuilder.ApiBuilder.delete;
import static io.javalin.apibuilder.ApiBuilder.get;
import static io.javalin.apibuilder.ApiBuilder.path;
import static io.javalin.apibuilder.ApiBuilder.post;

import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.javalin.http.staticfiles.Location;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import simple.Main;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.UnknownStaffException;

public class Server {

    private static final Logger log = LoggerFactory.getLogger(Main.class);
    private static final String DEV_STATIC_DIR = "src/main/resources/static";

    public static void start(
            int port,
            DescriptorController descriptorController,
            LoanableController loanableController,
            LoanController loanController,
            ITStaffController itStaffController,
            AlertController alertController,
            OfficeController officeController,
            LogController logController) {

        Javalin app = Javalin.create(config -> {
            config.requestLogger.http((context, ms) ->
                    log.info("{} {} -> {} ({} ms)", context.method(), context.path(), context.statusCode(), ms));
            // When run from the repo, serve the source folder straight from disk for hot
            // reloads
            if (Files.isDirectory(Path.of(DEV_STATIC_DIR))) {
                log.info("Serving static files from {} (live reload on refresh)", DEV_STATIC_DIR);
                try {
                    String staticDir = Path.of(DEV_STATIC_DIR).toRealPath().toString();
                    config.staticFiles.add(staticDir, Location.EXTERNAL);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException("Could not resolve the static files directory", e);
                }
            } else {
                config.staticFiles.add("/static", Location.CLASSPATH);
            }
            config.routes.get("/", context -> context.redirect("index.html"));
            config.routes.get("/ping", context -> context.result("Pong!"));

            config.routes.exception(DataAccessException.class, (e, context) -> {
                log.error("Database error on {} {}", context.method(), context.path(), e);
                context.status(HttpStatus.SERVICE_UNAVAILABLE).result("Database error: " + e.getMessage());
            });
            config.routes.exception(UnknownStaffException.class, (e, context) -> {
                context.status(HttpStatus.UNAUTHORIZED).result(e.getMessage());
            });

            config.routes.apiBuilder(() -> {
                path("/descriptors", () -> {
                    get(descriptorController::getAll);
                    post(descriptorController::create);
                    post("/loanable", descriptorController::createLoanable);
                    delete("/loanable/{id}", descriptorController::deleteLoanable);
                    path("/id/{id}/barcodes", () -> {
                        get(descriptorController::getBarcodes);
                        post(descriptorController::addBarcode);
                        delete("/{barcode}", descriptorController::deleteBarcode);
                    });
                    path("/{barcode}", () -> {
                        get(descriptorController::getOne);
                        post("/restock", descriptorController::restock);
                        post("/write-off", descriptorController::writeOff);
                        delete(descriptorController::delete);
                    });
                });
                path("/loanables", () -> {
                    get(loanableController::getAll);
                    post("create", loanableController::create);
                    post("/delete/{id}", loanableController::softDelete);
                    path("/{barcode}", () -> {
                        get(loanableController::getOne);
                    });
                });
                path("/loan-agreements", () -> {
                    get(loanController::getAll);
                    post(loanController::create);
                    post("/update", loanController::changeDate);
                    delete("/{barcode}", loanController::delete);
                    path("/{barcode}", () -> {
                        get(loanController::getOne);
                    });
                });
                path("/staff", () -> {
                    get(itStaffController::getAll);
                    post(itStaffController::create);
                    path("/{username}", () -> {
                        get(itStaffController::checkExists);
                    });
                    path("/id/{id}", () -> {
                        delete(itStaffController::delete);
                    });
                });
                path("/offices", () -> {
                    get(officeController::getAll);
                    post(officeController::create);
                });
                path("/alerts", () -> {
                    get(alertController::getAllActiveAlerts);
                });
                path("/log-entries", () -> {
                    get(logController::getPage);
                });
            });
        });

        app.start(port);
        log.info("Server started on port {}", port);
    }
}
