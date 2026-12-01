package simple.presentation;

import io.javalin.http.BadRequestResponse;

/** Checks the values in a request's JSON body. */
public class RequestBody {

    public static void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestResponse("The " + fieldName + " is missing");
        }
    }
}
