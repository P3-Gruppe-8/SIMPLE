import {
    deleteStaff,
    getAllDescriptors,
    getAllLoanables,
    getAllStaff,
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

const tabs = document.querySelectorAll(".admin-tab");
for (const tab of tabs) {
    tab.addEventListener("click", () => {
        for (const other of tabs) {
            other.classList.remove("active");
            document.getElementById(other.dataset.tab).classList.add("invisible");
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
            consumableList.append(
                createRow(descriptor.name, descriptor.quantity),
            );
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
    name.className = "loanable-descriptor-name";
    name.textContent = loanableDescriptor.name;

    const count = document.createElement("span");
    count.className = "loanable-descriptor-count";
    count.textContent =
        units.length === 1 ? "1 unit" : units.length + " units";

    const summary = document.createElement("summary");
    summary.append(name, count);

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
    accordion.className = "loanable-descriptor";
    accordion.append(summary, table);
    return accordion;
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
    if (!confirm("Delete " + member.username.toUpperCase() + " from IT staff?")) {
        return;
    }
    try {
        showToast(await deleteStaff(member.id));
    } catch (error) {
        showToast(error.message, true);
    }
    await loadStaff();
}

if (loggedIn) {
    loadInventory();
    loadStaff();
}
