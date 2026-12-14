import {
    createOffice,
    deleteBarcode,
    deleteLoanableDescriptor,
    deleteStaff,
    endLoan,
    getAllDescriptors,
    getAllLoanables,
    getAllLoans,
    getAllStaff,
    getBarcodes,
    getLogPage,
    getOffices,
    registerLoanableDescriptor,
    registerStaff,
} from "./api.js";
import { showToast } from "./toast.js";
import { startSession } from "./session.js";
import { getOfficeId } from "./office.js";
import { clearAdminLogin, getAdminLogin } from "./adminSession.js";

const staffId = getAdminLogin();
const loggedIn = staffId !== null && getOfficeId() !== null;
if (!loggedIn) {
    window.location.replace("login.html");
} else {
    startSession(staffId);
    document.getElementById("loggedInAs").textContent = staffId;
}

document.getElementById("adminLogoutButton").addEventListener("click", () => {
    clearAdminLogin();
    window.location.replace("login.html");
});

const confirmDialog = document.getElementById("confirmDialog");

// shows the message in the confirm dialog, resolves to true if Delete was pressed
function askToConfirm(message) {
    confirmDialog.querySelector(".confirm-message").textContent = message;
    confirmDialog.returnValue = "";
    confirmDialog.showModal();
    return new Promise((resolve) => {
        confirmDialog.addEventListener(
            "close",
            () => resolve(confirmDialog.returnValue === "delete"),
            { once: true },
        );
    });
}

const tabs = document.querySelectorAll(".admin-tab");
for (const tab of tabs) {
    tab.addEventListener("click", () => {
        for (const other of tabs) {
            other.classList.remove("active");
            document
                .getElementById(other.dataset.tab)
                .classList.add("invisible");
        }
        tab.classList.add("active");
        document.getElementById(tab.dataset.tab).classList.remove("invisible");
        if (tab.dataset.tab === "logTab") {
            loadLogStaff(); // staff may have been added or deleted
            loadLog();
        }
    });
}

const consumableList = document.getElementById("consumableList");
const consumableListEmpty = document.getElementById("consumableListEmpty");
const loanableDescriptorList = document.getElementById(
    "loanableDescriptorList",
);
const loanableListEmpty = document.getElementById("loanableListEmpty");

async function loadInventory() {
    let descriptors;
    let loanables;
    try {
        descriptors = await getAllDescriptors();
        loanables = await getAllLoanables();
    } catch (error) {
        showToast(error.message, true);
        return;
    }

    consumableList.replaceChildren();
    loanableDescriptorList.replaceChildren();
    let consumableCount = 0;
    let loanableDescriptorCount = 0;
    for (const descriptor of descriptors) {
        if (descriptor.loanable) {
            const units = loanables.filter(
                (loanable) => loanable.descriptorId === descriptor.id,
            );
            loanableDescriptorList.append(
                createLoanableDescriptor(descriptor, units),
            );
            loanableDescriptorCount++;
        } else {
            consumableList.append(createConsumable(descriptor));
            consumableCount++;
        }
    }
    consumableListEmpty.classList.toggle("invisible", consumableCount > 0);
    loanableListEmpty.classList.toggle(
        "invisible",
        loanableDescriptorCount > 0,
    );
}

function createRow(...values) {
    const row = document.createElement("tr");
    for (const value of values) {
        const cell = document.createElement("td");
        cell.textContent = value;
        row.append(cell);
    }
    return row;
}

function createLoanableDescriptor(loanableDescriptor, units) {
    const name = document.createElement("span");
    name.className = "descriptor-accordion-name";
    name.textContent = loanableDescriptor.name;

    const count = document.createElement("span");
    count.className = "descriptor-accordion-count";
    count.textContent = units.length === 1 ? "1 unit" : units.length + " units";

    const deleteButton = document.createElement("button");
    deleteButton.type = "button";
    deleteButton.className = "raised red";
    deleteButton.textContent = "Delete";
    deleteButton.addEventListener("click", (event) => {
        // keep the accordion from toggling
        event.preventDefault();
        removeLoanableDescriptor(loanableDescriptor, units.length);
    });

    const summary = document.createElement("summary");
    summary.append(name, count, deleteButton);

    const table = document.createElement("table");
    table.className = "admin-table";
    table.innerHTML =
        "<thead><tr><th>Unit</th><th>Barcode</th><th>Info</th></tr></thead>";
    const body = document.createElement("tbody");
    for (const unit of units) {
        body.append(
            createRow(unit.unitNumber, unit.barcode, unit.infoField ?? ""),
        );
    }
    table.append(body);

    const accordion = document.createElement("details");
    accordion.className = "descriptor-accordion";
    accordion.append(summary, table);
    return accordion;
}

// the barcodes are only fetched when the accordion is opened
function createConsumable(consumable) {
    const name = document.createElement("span");
    name.className = "descriptor-accordion-name";
    name.textContent = consumable.name;

    const count = document.createElement("span");
    count.className = "descriptor-accordion-count";
    count.textContent = consumable.quantity + " in stock";

    const summary = document.createElement("summary");
    summary.append(name, count);

    const table = document.createElement("table");
    table.className = "admin-table";
    table.innerHTML = "<thead><tr><th>Barcode</th><th></th></tr></thead>";
    const body = document.createElement("tbody");
    table.append(body);

    const accordion = document.createElement("details");
    accordion.className = "descriptor-accordion";
    accordion.append(summary, table);
    accordion.addEventListener("toggle", () => {
        if (accordion.open) {
            loadBarcodes(consumable, body);
        }
    });
    return accordion;
}

async function loadBarcodes(consumable, body) {
    let barcodes;
    try {
        barcodes = await getBarcodes(consumable.id);
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    body.replaceChildren();
    for (const barcode of barcodes) {
        body.append(createBarcodeRow(consumable, barcode, body));
    }
}

function createBarcodeRow(consumable, barcode, body) {
    const icon = document.createElement("img");
    icon.src = "images/trash-can-solid-full.svg";
    icon.alt = "";
    icon.className = "trash-icon";

    const deleteButton = document.createElement("button");
    deleteButton.type = "button";
    deleteButton.className = "raised red";
    deleteButton.title = "Delete barcode";
    deleteButton.setAttribute("aria-label", "Delete barcode");
    deleteButton.append(icon);
    deleteButton.addEventListener("click", () =>
        removeBarcode(consumable, barcode, body),
    );

    const actions = document.createElement("td");
    actions.className = "row-actions";
    actions.append(deleteButton);

    const row = createRow(barcode);
    row.append(actions);
    return row;
}

async function removeBarcode(consumable, barcode, body) {
    const message =
        "Delete the barcode " + barcode + " from " + consumable.name + "?";
    if (!(await askToConfirm(message))) {
        return;
    }
    try {
        showToast(await deleteBarcode(consumable.id, barcode));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadBarcodes(consumable, body);
}

async function removeLoanableDescriptor(descriptor, unitCount) {
    let message = "Delete the item type " + descriptor.name + "?";
    if (unitCount === 1) {
        message =
            "There is 1 loanable of " +
            descriptor.name +
            ". Do you really want to delete it and the item type?";
    } else if (unitCount > 1) {
        message =
            "There are " +
            unitCount +
            " loanables of " +
            descriptor.name +
            ". Do you really want to delete them and the item type?";
    }
    if (!(await askToConfirm(message))) {
        return;
    }
    try {
        showToast(await deleteLoanableDescriptor(descriptor.id));
    } catch (error) {
        // nothing was deleted, so keep the list as it is
        showToast(error.message, true);
        return;
    }
    await loadInventory();
}

const registerLoanableDescriptorDialog = document.getElementById(
    "registerLoanableDescriptorDialog",
);
const registerLoanableDescriptorForm = document.getElementById(
    "registerLoanableDescriptorForm",
);

document
    .getElementById("registerLoanableDescriptorButton")
    .addEventListener("click", () => {
        registerLoanableDescriptorForm.reset();
        registerLoanableDescriptorDialog.showModal();
    });

registerLoanableDescriptorForm.addEventListener("submit", async () => {
    const fields = registerLoanableDescriptorForm.elements;
    const descriptor = {
        name: fields.name.value.trim(),
        infoTemplate: fields.infoTemplate.value.trim(),
    };
    try {
        showToast(await registerLoanableDescriptor(descriptor));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadInventory();
});

const staffList = document.getElementById("staffList");
const staffListEmpty = document.getElementById("staffListEmpty");
const staffDialog = document.getElementById("staffDialog");
const staffForm = document.getElementById("staffForm");

async function loadStaff() {
    let staff;
    try {
        staff = await getAllStaff();
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    staffList.replaceChildren();
    for (const member of staff) {
        staffList.append(createStaffRow(member));
    }
    staffListEmpty.classList.toggle("invisible", staff.length > 0);
}

function createStaffRow(member) {
    const actions = document.createElement("td");
    actions.className = "row-actions";
    // usernames are stored trimmed and lowercase
    const isYou = member.username === staffId.trim().toLowerCase();
    if (!member.deletable) {
        // the default IT staff works in every office and can't be deleted
        actions.textContent = "All offices";
    } else if (isYou) {
        actions.textContent = "You"; // you can't delete yourself
    } else {
        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.className = "raised red";
        deleteButton.textContent = "Delete";
        deleteButton.addEventListener("click", () => removeStaff(member));
        actions.append(deleteButton);
    }

    const row = createRow(member.username, member.firstName, member.lastName);
    row.firstElementChild.className = "staff-id";
    row.append(actions);
    return row;
}

document.getElementById("addStaffButton").addEventListener("click", () => {
    staffForm.reset();
    staffDialog.showModal();
});

staffForm.addEventListener("submit", async () => {
    const fields = staffForm.elements;
    const staff = {
        username: fields.username.value.trim(),
        firstName: fields.firstName.value.trim(),
        lastName: fields.lastName.value.trim(),
    };
    try {
        showToast(await registerStaff(staff));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadStaff();
});

async function removeStaff(member) {
    const message =
        "Delete " + member.username.toUpperCase() + " from IT staff?";
    if (!(await askToConfirm(message))) {
        return;
    }
    try {
        showToast(await deleteStaff(member.id));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadStaff();
}

const officeList = document.getElementById("officeList");
const officeDialog = document.getElementById("officeDialog");
const officeForm = document.getElementById("officeForm");

async function loadOfficeList() {
    let offices;
    try {
        offices = await getOffices();
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    officeList.replaceChildren();
    for (const office of offices) {
        officeList.append(createRow(office.name));
    }
}

document.getElementById("createOfficeButton").addEventListener("click", () => {
    officeForm.reset();
    officeDialog.showModal();
});

officeForm.addEventListener("submit", async () => {
    const fields = officeForm.elements;
    const office = {
        name: fields.name.value.trim(),
        address: fields.address.value.trim(),
    };
    try {
        showToast(await createOffice(office));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadOfficeList();
    await loadLogOffices(); // so the new office can be picked in the Log tab
});

const loanList = document.getElementById("loanList");
const loanListEmpty = document.getElementById("loanListEmpty");

async function loadLoans() {
    let loans;
    try {
        loans = await getAllLoans();
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    loans.sort(
        (a, b) => new Date(a.agreedReturnDate) - new Date(b.agreedReturnDate),
    );
    loanList.replaceChildren();
    for (const loan of loans) {
        loanList.append(createLoanRow(loan));
    }
    loanListEmpty.classList.toggle("invisible", loans.length > 0);
}

function createLoanRow(loan) {
    const row = createRow(
        loan.descriptorName + " #" + loan.unitNumber,
        loan.barcode,
        loan.borrower,
        loan.lender,
        formatDate(loan.loanTime),
        formatDate(loan.agreedReturnDate),
        loan.note ?? "",
    );
    row.classList.toggle("overdue", loan.overdue);
    row.cells[2].className = "staff-id";
    row.cells[3].className = "staff-id";

    const icon = document.createElement("img");
    icon.src = "images/trash-can-solid-full.svg";
    icon.alt = "";
    icon.className = "trash-icon";

    const endButton = document.createElement("button");
    endButton.type = "button";
    endButton.className = "raised red";
    endButton.title = "End loan";
    endButton.setAttribute("aria-label", "End loan");
    endButton.append(icon);
    endButton.addEventListener("click", () => removeLoan(loan));

    const actions = document.createElement("td");
    actions.className = "row-actions";
    actions.append(endButton);
    row.append(actions);
    return row;
}

async function removeLoan(loan) {
    const item = loan.descriptorName + " #" + loan.unitNumber;
    const message =
        "Delete the loan of " +
        item +
        " to " +
        loan.borrower.toUpperCase() +
        "? It will count as returned.";
    if (!(await askToConfirm(message))) {
        return;
    }
    try {
        showToast(await endLoan(loan.barcode));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadLoans();
}

// e.g. "27 Nov 2026"
function formatDate(isoText) {
    return new Date(isoText).toLocaleDateString("en-GB", {
        day: "numeric",
        month: "short",
        year: "numeric",
    });
}

const logList = document.getElementById("logList");
const logListEmpty = document.getElementById("logListEmpty");
const logOfficeFilter = document.getElementById("logOfficeFilter");
const logEventFilter = document.getElementById("logEventFilter");
const logStaffFilter = document.getElementById("logStaffFilter");
const logPreviousPage = document.getElementById("logPreviousPage");
const logNextPage = document.getElementById("logNextPage");
const logPageNumber = document.getElementById("logPageNumber");

const logEventNames = {
    LOAN_CREATED: "Lent out",
    LOAN_RETURNED: "Returned",
    LOAN_EXTENDED: "Loan extended",
    LOANABLE_CREATED: "Unit added",
    LOANABLE_DELETED: "Unit deleted",
    WRITEOFF: "Written off",
    RESTOCK: "Restocked",
    CONSUMABLE_DESCRIPTOR_CREATED: "Consumable registered",
    CONSUMABLE_DESCRIPTOR_DELETED: "Consumable deleted",
    BARCODE_ADDED: "Barcode added",
    BARCODE_DELETED: "Barcode deleted",
    LOANABLE_DESCRIPTOR_CREATED: "Loanable type registered",
    LOANABLE_DESCRIPTOR_DELETED: "Loanable type deleted",
    IT_STAFF_ADDED: "Staff added",
    IT_STAFF_DELETED: "Staff deleted",
    OFFICE_CREATED: "Office created",
    RAISED_STOCK_ALERT: "Low stock alert",
    RAISED_LOAN_ALERT: "Overdue loan alert",
    CLEARED_STOCK_ALERT: "Low stock alert cleared",
    CLEARED_LOAN_ALERT: "Overdue loan alert cleared",
};

// one option per event, sorted by name, after the "All events" option
const sortedEventTypes = Object.keys(logEventNames).sort((a, b) =>
    logEventNames[a].localeCompare(logEventNames[b]),
);
for (const type of sortedEventTypes) {
    const option = document.createElement("option");
    option.value = type;
    option.textContent = logEventNames[type];
    logEventFilter.append(option);
}

// fills the office dropdown, starting on the office this browser is set to
async function loadLogOffices() {
    const chosen = logOfficeFilter.value;
    let offices;
    try {
        offices = await getOffices();
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    logOfficeFilter.replaceChildren();
    for (const office of offices) {
        const option = document.createElement("option");
        option.value = office.id;
        option.textContent = office.name;
        logOfficeFilter.append(option);
    }
    logOfficeFilter.value = chosen === "" ? getOfficeId() : chosen;
    if (logOfficeFilter.value === "" && offices.length > 0) {
        logOfficeFilter.value = offices[0].id; // this browser's office is gone
    }
}

// fills the staff dropdown with the chosen office's IT staff, keeping the choice if they're still there
async function loadLogStaff() {
    if (logOfficeFilter.value === "") {
        return; // the offices haven't loaded yet
    }
    let staff;
    try {
        staff = await getAllStaff(logOfficeFilter.value);
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    const chosen = logStaffFilter.value;
    logStaffFilter.replaceChildren(logStaffFilter.options[0]); // keeps "All staff"
    for (const member of staff) {
        const option = document.createElement("option");
        option.value = member.id;
        option.textContent =
            member.firstName +
            " " +
            member.lastName +
            " (" +
            member.username.toUpperCase() +
            ")";
        logStaffFilter.append(option);
    }
    logStaffFilter.value = chosen;
    if (logStaffFilter.selectedIndex === -1) {
        logStaffFilter.value = ""; // they were deleted, or belong to another office
    }
}

let logPage = 1;

async function loadLog() {
    const officeId = logOfficeFilter.value;
    if (officeId === "") {
        return; // the offices haven't loaded yet
    }
    let result;
    try {
        result = await getLogPage(
            officeId,
            logPage,
            logEventFilter.value,
            logStaffFilter.value,
        );
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    showLog(result.entries, result.hasMore);
}

function showLog(entries, hasMore) {
    logList.replaceChildren();
    for (const entry of entries) {
        const tableRow = createRow(
            formatDateTime(entry.time),
            logEventNames[entry.type] ?? entry.type,
            entry.staffUsername ?? "",
            describeLogEntry(entry),
        );
        tableRow.cells[2].className = "staff-id";
        // red like overdue loans on the Loans tab
        const lateReturn =
            entry.type === "LOAN_RETURNED" && daysLate(entry) > 0;
        tableRow.classList.toggle("overdue", lateReturn);
        logList.append(tableRow);
    }
    const filtered = logEventFilter.value !== "" || logStaffFilter.value !== "";
    logListEmpty.textContent = filtered
        ? "Nothing matches the filters"
        : "Nothing has been logged yet";
    logListEmpty.classList.toggle("invisible", entries.length > 0);

    logPageNumber.textContent = "Page " + logPage;
    logPreviousPage.disabled = logPage === 1;
    logNextPage.disabled = !hasMore;
}

// new filters start again from the first page
function loadFirstLogPage() {
    logPage = 1;
    loadLog();
}

logPreviousPage.addEventListener("click", () => {
    logPage--;
    loadLog();
});

logNextPage.addEventListener("click", () => {
    logPage++;
    loadLog();
});

// another office has other staff, so refill that dropdown before loading
logOfficeFilter.addEventListener("change", async () => {
    await loadLogStaff();
    loadFirstLogPage();
});
logEventFilter.addEventListener("change", loadFirstLogPage);
logStaffFilter.addEventListener("change", loadFirstLogPage);

// the tablets keep logging, so refetch while the log is on screen
const LOG_REFRESH_MS = 30 * 1000;
const logTab = document.getElementById("logTab");

function logIsOnScreen() {
    return (
        !logTab.classList.contains("invisible") &&
        document.visibilityState === "visible"
    );
}

setInterval(() => {
    if (loggedIn && logIsOnScreen()) {
        loadLog();
    }
}, LOG_REFRESH_MS);

// whole days between the due date (in info) and the return, rounded up,
// so returning an hour late counts as a day late. 0 or less means on time.
function daysLate(entry) {
    const lateBy = Date.parse(entry.time) - Date.parse(entry.info);
    return Math.ceil(lateBy / (24 * 60 * 60 * 1000));
}

// e.g. "on time (due 9 Dec 2026)" or "3 days late (due 1 Dec 2026)"
function describeReturn(entry) {
    const due = "(due " + formatDate(entry.info) + ")";
    const late = daysLate(entry);
    if (!(late > 0)) {
        return "on time " + due;
    }
    return (late === 1 ? "1 day" : late + " days") + " late " + due;
}

// e.g. "Laptop #3 to JOHN.DOE, due 9 Dec 2026"
function describeLogEntry(entry) {
    let item = entry.descriptorName ?? "";
    if (entry.unitNumber !== null) {
        item += " #" + entry.unitNumber;
    }
    const borrower =
        entry.borrower === null ? "" : entry.borrower.toUpperCase();

    switch (entry.type) {
        case "LOAN_CREATED":
            // info holds the due date the loan was made with
            return item + " to " + borrower + ", due " + formatDate(entry.info);
        case "LOAN_RETURNED":
            // info holds the due date
            return item + " from " + borrower + ", " + describeReturn(entry);
        case "LOAN_EXTENDED":
            // info holds the new due date
            return (
                item +
                " for " +
                borrower +
                ", now due " +
                formatDate(entry.info)
            );
        case "WRITEOFF":
        case "RESTOCK":
            return Math.abs(entry.quantityDelta) + " × " + item;
        case "BARCODE_ADDED":
        case "BARCODE_DELETED":
            return entry.info + " on " + item;
        case "RAISED_STOCK_ALERT":
        case "CLEARED_STOCK_ALERT":
            // info holds the alert's minimum
            return item + " (minimum " + entry.info + ")";
        case "RAISED_LOAN_ALERT":
        case "CLEARED_LOAN_ALERT":
            return item + " lent to " + borrower;
        case "IT_STAFF_ADDED":
        case "IT_STAFF_DELETED":
            // info holds who was added or deleted; the Staff column is who did it
            return (entry.info ?? "").toUpperCase();
        default:
            return [item, entry.info].filter((part) => part).join(", ");
    }
}

// e.g. "27 Nov 2026, 14:05"
function formatDateTime(isoText) {
    return new Date(isoText).toLocaleString("en-GB", {
        day: "numeric",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
    });
}

if (loggedIn) {
    loadInventory();
    loadStaff();
    loadOfficeList();
    loadLoans();
    loadLogOffices().then(loadLogStaff).then(loadLog);
}
