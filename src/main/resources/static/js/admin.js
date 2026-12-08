import {
    deleteBarcode,
    deleteLoanableDescriptor,
    deleteStaff,
    endLoan,
    getAllDescriptors,
    getAllLoanables,
    getAllLoans,
    getAllStaff,
    getBarcodes,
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
    const deleteButton = document.createElement("button");
    deleteButton.type = "button";
    deleteButton.className = "raised red";
    deleteButton.textContent = "Delete";
    deleteButton.addEventListener("click", () => removeStaff(member));

    const actions = document.createElement("td");
    actions.className = "row-actions";
    actions.append(deleteButton);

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

if (loggedIn) {
    loadInventory();
    loadStaff();
    loadLoans();
}
