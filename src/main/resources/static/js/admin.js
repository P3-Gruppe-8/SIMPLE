import {
    getAllStaff,
    registerStaff,
    updateStaff,
    deleteStaff,
    getAllItemTypes,
    getAllLoanables,
    editItemType,
    editLoanableItemType,
    deleteLoanableItemType,
    deregisterItemType,
    editLoanable,
    deleteLoanable,
    registerItemType,
    getShelves,
    getAllLoans,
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

const tabs = document.querySelectorAll(".admin-tab");
for (const tab of tabs) {
    tab.addEventListener("click", () => {
        for (const other of tabs) {
            other.classList.remove("active");
            document.getElementById(other.dataset.tab).classList.add("invisible");
        }
        tab.classList.add("active");
        document.getElementById(tab.dataset.tab).classList.remove("invisible");
        if (tab.dataset.tab === "inventoryTab") {
            loadInventory();
        }
        if (tab.dataset.tab === "loansTab") {
            loadLoans();
        }
    });
}

function createCell(value) {
    const cell = document.createElement("td");
    cell.textContent = value;
    return cell;
}

function createStaffIdCell(username) {
    const cell = createCell(username);
    cell.className = "staff-id";
    return cell;
}

function createButton(label, className, onClick) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = className;
    button.textContent = label;
    button.addEventListener("click", onClick);
    return button;
}

function createActionsCell(...buttons) {
    const wrapper = document.createElement("div");
    wrapper.className = "row-actions";
    wrapper.append(...buttons);
    const cell = document.createElement("td");
    cell.append(wrapper);
    return cell;
}

const staffList = document.getElementById("staffList");
const staffListEmpty = document.getElementById("staffListEmpty");
const staffDialog = document.getElementById("staffDialog");
const staffDialogTitle = document.getElementById("staffDialogTitle");
const staffForm = document.getElementById("staffForm");

// null when adding
let editingStaffId = null;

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
    const row = document.createElement("tr");
    row.append(
        createStaffIdCell(member.username),
        createCell(member.firstName),
        createCell(member.lastName),
        createActionsCell(
            createButton("Edit", "raised", () => openStaffDialog(member)),
            createButton("Delete", "raised red", () =>
                removeStaff(member),
            ),
        ),
    );
    return row;
}

function openStaffDialog(member) {
    staffForm.reset();
    const fields = staffForm.elements;
    if (member) {
        editingStaffId = member.id;
        staffDialogTitle.textContent = "Edit IT staff";
        fields.username.value = member.username;
        fields.firstName.value = member.firstName;
        fields.lastName.value = member.lastName;
    } else {
        editingStaffId = null;
        staffDialogTitle.textContent = "Add IT staff";
    }
    fields.username.disabled = member !== undefined;
    staffDialog.showModal();
}

document
    .getElementById("addStaffButton")
    .addEventListener("click", () => openStaffDialog());

staffForm.addEventListener("submit", async () => {
    const fields = staffForm.elements;
    const firstName = fields.firstName.value.trim();
    const lastName = fields.lastName.value.trim();
    try {
        if (editingStaffId === null) {
            const staff = {
                username: fields.username.value.trim(),
                firstName: firstName,
                lastName: lastName,
            };
            showToast(await registerStaff(staff));
        } else {
            showToast(await updateStaff(editingStaffId, firstName, lastName));
        }
        await loadStaff();
    } catch (error) {
        showToast(error.message, true);
    }
});

async function removeStaff(member) {
    if (!confirm("Delete " + member.username.toUpperCase() + " from IT staff?")) {
        return;
    }
    try {
        showToast(await deleteStaff(member.id));
        await loadStaff();
    } catch (error) {
        showToast(error.message, true);
    }
}

const consumableList = document.getElementById("consumableList");
const consumableListEmpty = document.getElementById("consumableListEmpty");
const loanableTypeList = document.getElementById("loanableTypeList");
const loanableListEmpty = document.getElementById("loanableListEmpty");
const descriptorDialog = document.getElementById("descriptorDialog");
const descriptorForm = document.getElementById("descriptorForm");
const loanableDialog = document.getElementById("loanableDialog");
const loanableDialogTitle = document.getElementById("loanableDialogTitle");
const loanableForm = document.getElementById("loanableForm");

let editingItemType = null;
let editingLoanableBarcode = null;

const openLoanableTypes = new Set();

async function loadInventory() {
    let itemTypes;
    let loanables;
    try {
        itemTypes = await getAllItemTypes();
        loanables = await getAllLoanables();
    } catch (error) {
        showToast(error.message, true);
        return;
    }

    consumableList.replaceChildren();
    loanableTypeList.replaceChildren();
    let consumableCount = 0;
    let loanableTypeCount = 0;
    for (const itemType of itemTypes) {
        if (itemType.loanable) {
            const units = loanables.filter(
                (loanable) => loanable.descriptorId === itemType.id,
            );
            loanableTypeList.append(createLoanableType(itemType, units));
            loanableTypeCount++;
        } else {
            consumableList.append(createConsumableRow(itemType));
            consumableCount++;
        }
    }
    consumableListEmpty.classList.toggle("invisible", consumableCount > 0);
    loanableListEmpty.classList.toggle("invisible", loanableTypeCount > 0);
}

function createConsumableRow(consumable) {
    const row = document.createElement("tr");
    row.append(
        createCell(consumable.name),
        createCell(consumable.barcode ?? ""),
        createCell(consumable.quantity),
        createActionsCell(
            createButton("Edit", "raised", () =>
                openDescriptorDialog(consumable),
            ),
            createButton("Delete", "raised red", () =>
                removeItemType(consumable),
            ),
        ),
    );
    return row;
}

function createLoanableType(loanableType, units) {
    const accordion = document.createElement("details");
    accordion.className = "loanable-type";
    accordion.open = openLoanableTypes.has(loanableType.id);
    accordion.addEventListener("toggle", () => {
        if (accordion.open) {
            openLoanableTypes.add(loanableType.id);
        } else {
            openLoanableTypes.delete(loanableType.id);
        }
    });

    const name = document.createElement("span");
    name.className = "loanable-type-name";
    name.textContent = loanableType.name;

    const count = document.createElement("span");
    count.className = "loanable-type-count";
    count.textContent =
        units.length === 1 ? "1 unit" : units.length + " units";

    // keeps the click from toggling the accordion
    const editButton = createButton("Edit", "raised", (event) => {
        event.preventDefault();
        openDescriptorDialog(loanableType);
    });
    const deleteButton = createButton("Delete", "raised red", (event) => {
        event.preventDefault();
        removeLoanableType(loanableType, units.length);
    });
    const actions = document.createElement("div");
    actions.className = "row-actions";
    actions.append(editButton, deleteButton);

    const summary = document.createElement("summary");
    summary.append(name, count, actions);

    const table = document.createElement("table");
    table.className = "admin-table";
    table.innerHTML =
        "<thead><tr><th>Unit</th><th>Barcode</th><th>Info</th><th></th></tr></thead>";
    const body = document.createElement("tbody");
    for (const unit of units) {
        body.append(createLoanableRow(loanableType, unit));
    }
    table.append(body);

    accordion.append(summary, table);
    return accordion;
}

function createLoanableRow(loanableType, unit) {
    const row = document.createElement("tr");
    row.append(
        createCell(unit.unitNumber),
        createCell(unit.barcode),
        createCell(unit.infoField ?? ""),
        createActionsCell(
            createButton("Edit", "raised", () =>
                openLoanableDialog(loanableType, unit),
            ),
            createButton("Delete", "raised red", () =>
                removeLoanable(loanableType, unit),
            ),
        ),
    );
    return row;
}

function openDescriptorDialog(itemType) {
    editingItemType = itemType;
    const editingConsumable = !itemType.loanable;
    descriptorForm.reset();
    const fields = descriptorForm.elements;
    fields.name.value = itemType.name;
    if (editingConsumable) {
        fields.quantity.value = itemType.quantity;
        fields.minQuantity.value = itemType.minQuantity ?? "";
    } else {
        fields.infoTemplate.value = itemType.infoTemplate ?? "";
    }
    showFields(descriptorForm, ".consumable-only", editingConsumable);
    showFields(descriptorForm, ".loanable-only", !editingConsumable);
    descriptorDialog.showModal();
}

// disabled, or a hidden required field would block saving
function showFields(form, selector, visible) {
    for (const field of form.querySelectorAll(selector)) {
        field.classList.toggle("invisible", !visible);
        field.querySelector("input, select").disabled = !visible;
    }
}

function openLoanableDialog(loanableType, unit) {
    editingLoanableBarcode = unit.barcode;
    loanableForm.reset();
    loanableDialogTitle.textContent =
        "Edit " + loanableType.name + " #" + unit.unitNumber;
    loanableForm.elements.barcode.value = unit.barcode;
    if (unit.infoField) {
        loanableForm.elements.infoField.value = unit.infoField;
    } else {
        loanableForm.elements.infoField.value = loanableType.infoTemplate ?? "";
    }
    loanableDialog.showModal();
}

descriptorForm.addEventListener("submit", async () => {
    const fields = descriptorForm.elements;
    const changes = {
        name: fields.name.value.trim(),
        loanable: editingItemType.loanable,
        quantity: null,
        minQuantity: null,
        infoTemplate: null,
    };
    try {
        if (editingItemType.loanable) {
            changes.infoTemplate = fields.infoTemplate.value.trim();
            showToast(await editLoanableItemType(editingItemType.id, changes));
        } else {
            changes.quantity = Number(fields.quantity.value);
            if (fields.minQuantity.value !== "") {
                changes.minQuantity = Number(fields.minQuantity.value);
            }
            showToast(await editItemType(editingItemType.barcode, changes));
        }
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
});

loanableForm.addEventListener("submit", async () => {
    const barcode = loanableForm.elements.barcode.value.trim();
    const infoField = loanableForm.elements.infoField.value.trim();
    try {
        showToast(
            await editLoanable(editingLoanableBarcode, barcode, infoField),
        );
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
});

async function removeItemType(consumable) {
    if (!confirm("Delete the item type " + consumable.name + "?")) {
        return;
    }
    try {
        showToast(await deregisterItemType(consumable.barcode));
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
}

async function removeLoanableType(loanableType, unitCount) {
    let question = "Delete the item type " + loanableType.name + "?";
    if (unitCount > 0) {
        question += " Its " + unitCount + " units go with it.";
    }
    if (!confirm(question)) {
        return;
    }
    try {
        showToast(await deleteLoanableItemType(loanableType.id));
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
}

async function removeLoanable(loanableType, unit) {
    if (!confirm("Delete " + loanableType.name + " #" + unit.unitNumber + "?")) {
        return;
    }
    try {
        showToast(await deleteLoanable(unit.barcode));
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
}

const registerDialog = document.getElementById("registerDialog");
const registerForm = document.getElementById("registerForm");
const shelfSelect = document.getElementById("registerShelf");

document.getElementById("registerButton").addEventListener("click", async () => {
    registerForm.reset();
    registerDialog.showModal();
    await loadShelfOptions();
});

async function loadShelfOptions() {
    let shelves;
    try {
        shelves = await getShelves();
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    while (shelfSelect.options.length > 1) {
        shelfSelect.remove(1);
    }
    for (const shelf of shelves) {
        shelfSelect.add(new Option(shelf, shelf));
    }
}

registerForm.addEventListener("submit", async () => {
    const fields = registerForm.elements;
    const itemType = {
        name: fields.name.value.trim(),
        barcode: fields.barcode.value.trim(),
        shelf: fields.shelf.value,
        minQuantity: Number(fields.minQuantity.value),
    };
    try {
        showToast(await registerItemType(itemType));
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
});

const registerLoanableTypeDialog = document.getElementById(
    "registerLoanableTypeDialog",
);
const registerLoanableTypeForm = document.getElementById(
    "registerLoanableTypeForm",
);

document
    .getElementById("registerLoanableTypeButton")
    .addEventListener("click", () => {
        registerLoanableTypeForm.reset();
        registerLoanableTypeDialog.showModal();
    });

registerLoanableTypeForm.addEventListener("submit", async () => {
    const fields = registerLoanableTypeForm.elements;
    const itemType = {
        name: fields.name.value.trim(),
        loanable: true,
        infoTemplate: fields.infoTemplate.value.trim(),
    };
    try {
        showToast(await registerItemType(itemType));
        await loadInventory();
    } catch (error) {
        showToast(error.message, true);
    }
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
    const row = document.createElement("tr");
    row.classList.toggle("overdue", loan.overdue);
    row.append(
        createCell(loan.itemType + " #" + loan.unitNumber),
        createCell(loan.barcode),
        createStaffIdCell(loan.borrower),
        createStaffIdCell(loan.lender),
        createCell(formatDate(loan.loanTime)),
        createCell(formatDate(loan.agreedReturnDate)),
        createCell(loan.note ?? ""),
    );
    return row;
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
}
