// Calls to the backend's REST API.
import { getStaffId } from "./session.js";
import { getOfficeId } from "./office.js";

// sends a request, with `body` as JSON if given, and returns the server's text reply.
// when someone is logged in, their staff ID is included in a header, and so is the tablet's office.
async function send(method, path, body) {
    const options = { method: method, headers: {} };
    if (body !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }
    if (getStaffId() !== null) {
        options.headers["X-Staff-Id"] = getStaffId();
    }
    if (getOfficeId() !== null) {
        options.headers["X-Office-Id"] = getOfficeId();
    }
    const response = await fetch(path, options);
    if (!response.ok) {
        const reply = await response.text();
        const error = new Error(
            reply || method + " " + path + " failed: " + response.status,
        );
        error.status = response.status; // so callers can tell e.g. 404 from other failures
        throw error;
    }
    if (method !== "GET") {
        // stock or loans may have changed, which can raise or clear alerts
        window.dispatchEvent(new Event("data-changed"));
    }
    return await response.text();
}

// barcodes can contain spaces and other characters that aren't allowed in a URL
function descriptorPath(barcode) {
    return "descriptors/" + encodeURIComponent(barcode);
}

export async function registerItemType(itemType) {
    return await send("POST", "descriptors", itemType);
}

// descriptor as { name, infoTemplate }
export async function registerLoanableDescriptor(descriptor) {
    return await send("POST", "descriptors/loanable", descriptor);
}

// replies with the new unit number
export async function registerLoanableItem(loanable) {
    return await send("POST", "loanables", loanable);
}

export async function deleteLoanableItem(id) {
    return await send("DELETE", "loanables/id/" + id);
}

// adds another barcode to the consumable item type with this id
export async function addBarcode(descriptorId, barcode) {
    return await send("POST", "descriptors/id/" + descriptorId + "/barcodes", {
        barcode: barcode,
    });
}

// the barcodes of the consumable item type with this id, oldest first
export async function getBarcodes(descriptorId) {
    return JSON.parse(
        await send("GET", "descriptors/id/" + descriptorId + "/barcodes"),
    );
}

export async function deleteBarcode(descriptorId, barcode) {
    return await send(
        "DELETE",
        "descriptors/id/" +
            descriptorId +
            "/barcodes/" +
            encodeURIComponent(barcode),
    );
}

export async function deleteLoanableDescriptor(id) {
    return await send("DELETE", "descriptors/loanable/" + id);
}

// the item type as { barcode, name, quantity }
export async function getItemDetails(barcode) {
    return JSON.parse(await send("GET", descriptorPath(barcode)));
}

export async function deregisterItemType(barcode) {
    return await send("DELETE", descriptorPath(barcode));
}

export async function restock(barcode, amount) {
    return await send("POST", descriptorPath(barcode) + "/restock", {
        amount: amount,
    });
}

export async function writeOff(barcode, amount) {
    return await send("POST", descriptorPath(barcode) + "/write-off", {
        amount: amount,
    });
}

// the offices as a list of { id, name }
export async function getOffices() {
    return JSON.parse(await send("GET", "offices"));
}

// succeeds if the username belongs to IT staff in the tablet's office, and throws otherwise
export async function checkStaff(username) {
    return await send("GET", "staff/" + encodeURIComponent(username));
}

// the office's IT staff, as a list of { id, username, firstName, lastName }.
// officeId is optional and defaults to the tablet's office.
export async function getAllStaff(officeId) {
    const query = officeId === undefined ? "" : "?officeId=" + officeId;
    return JSON.parse(await send("GET", "staff" + query));
}

// staff as { username, firstName, lastName }
export async function registerStaff(staff) {
    return await send("POST", "staff", staff);
}

export async function deleteStaff(id) {
    return await send("DELETE", "staff/id/" + id);
}

// office as { name, address }
export async function createOffice(office) {
    return await send("POST", "offices", office);
}

// the office's descriptors, as a list of { id, loanable, name, quantity }
export async function getAllDescriptors() {
    return JSON.parse(await send("GET", "descriptors"));
}

// the office's loanables, as a list of { barcode, descriptorId, unitNumber, infoField }
export async function getAllLoanables() {
    return JSON.parse(await send("GET", "loanables"));
}

export async function getOneLoanable(barcode) {
    return JSON.parse(
        await send("GET", "loanables/" + encodeURIComponent(barcode)),
    );
}

// the office's active loans, as a list of
// { id, descriptorName, unitNumber, barcode, borrower, lender, loanTime, agreedReturnDate, note, overdue }
export async function getAllLoans() {
    return JSON.parse(await send("GET", "loan-agreements"));
}

export async function getOneLoan(barcode) {
    return JSON.parse(
        await send("GET", "loan-agreements/" + encodeURIComponent(barcode)),
    );
}

// one page (from 1) of the office's log, newest first, as { entries, hasMore }.
// type is a log entry type or "" for all, itStaffId is "" for all staff.
// each entry is { id, type, time, staffUsername, descriptorName, quantityDelta, unitNumber,
//   borrower, info },
// where everything but id, type and time can be null
export async function getLogPage(officeId, page, type, itStaffId) {
    const query = new URLSearchParams({
        officeId: officeId,
        page: page,
        type: type,
    });
    // left out for all staff, so the server doesn't filter by staff
    if (itStaffId !== "") {
        query.set("itStaffId", itStaffId);
    }
    return JSON.parse(await send("GET", "log-entries?" + query));
}

export async function endLoan(barcode) {
    return await send(
        "DELETE",
        "loan-agreements/" + encodeURIComponent(barcode),
    );
}

export async function newLoan(loanDetails) {
    return await send("POST", "loan-agreements", loanDetails);
}

export async function getAlerts() {
    return await send("GET", "alerts/");
}

// newAgreedReturnDate is a "yyyy-mm-dd" string
export async function changeAgreedReturnDate(loanId, newAgreedReturnDate) {
    return await send("POST", "loan-agreements/id/" + loanId + "/return-date", {
        newAgreedReturnDate: newAgreedReturnDate,
    });
}
