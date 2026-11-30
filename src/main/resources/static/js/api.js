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
    return await response.text();
}

// barcodes can contain spaces and other characters that aren't allowed in a URL
function descriptorPath(barcode) {
    return "descriptors/" + encodeURIComponent(barcode);
}

// itemType as { name, barcode, shelf, minQuantity } for a consumable,
// or { name, loanable: true, infoTemplate } for a loanable item type
export async function registerItemType(itemType) {
    return await send("POST", "descriptors", itemType);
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

// the item type's possible shelves, as a list of shelf names
export async function getItemTypeLocations(barcode) {
    return JSON.parse(await send("GET", descriptorPath(barcode) + "/shelves"));
}

// replaces the item type's possible shelves with `shelves`, a list of shelf names
export async function setItemTypeLocations(barcode, shelves) {
    return await send("PUT", descriptorPath(barcode) + "/shelves", shelves);
}

export async function addItemTypeLocation(barcode, shelf) {
    return await send(
        "PUT",
        descriptorPath(barcode) + "/shelves/" + encodeURIComponent(shelf),
    );
}

// the office's shelves, as a list of shelf names
export async function getShelves() {
    return JSON.parse(await send("GET", "shelves"));
}

// the offices as a list of { id, name }
export async function getOffices() {
    return JSON.parse(await send("GET", "offices"));
}

// succeeds if the username belongs to IT staff in the tablet's office, and throws otherwise
export async function checkStaff(username) {
    return await send("GET", "staff/" + encodeURIComponent(username));
}

// the office's active loans, as a list of
// { id, itemType, unitNumber, barcode, borrower, lender, loanTime, agreedReturnDate, note, overdue }
export async function getAllLoans() {
    return JSON.parse(await send("GET", "loan-agreements"));
}

// the office's item types, as a list of { id, loanable, barcode, name, quantity, minQuantity, infoTemplate }.
export async function getAllItemTypes() {
    return JSON.parse(await send("GET", "descriptors"));
}

// `changes` is { name, loanable, quantity, minQuantity, infoTemplate }, with null for fields that don't apply
export async function editItemType(barcode, changes) {
    return await send("PUT", descriptorPath(barcode), changes);
}

function loanableItemTypePath(descriptorId) {
    return "descriptors/id/" + descriptorId;
}

export async function editLoanableItemType(descriptorId, changes) {
    return await send("PUT", loanableItemTypePath(descriptorId), changes);
}

export async function deleteLoanableItemType(descriptorId) {
    return await send("DELETE", loanableItemTypePath(descriptorId));
}

function loanablePath(barcode) {
    return "loanables/" + encodeURIComponent(barcode);
}

// the office's loanables, as a list of { barcode, descriptorId, unitNumber, infoField }
export async function getAllLoanables() {
    return JSON.parse(await send("GET", "loanables"));
}

export async function editLoanable(barcode, newBarcode, infoField) {
    return await send("PUT", loanablePath(barcode), {
        barcode: newBarcode,
        infoField: infoField,
    });
}

export async function deleteLoanable(barcode) {
    return await send("DELETE", loanablePath(barcode));
}

// the office's IT staff, as a list of { username, firstName, lastName }
export async function getAllStaff() {
    return JSON.parse(await send("GET", "staff"));
}

// staff as { username, firstName, lastName }
export async function registerStaff(staff) {
    return await send("POST", "staff", staff);
}

export async function deleteStaff(username) {
    return await send("DELETE", "staff/" + encodeURIComponent(username));
}

export async function updateStaff(username, firstName, lastName) {
    return await send("PUT", "staff/" + encodeURIComponent(username), {
        firstName: firstName,
        lastName: lastName,
    });
}
