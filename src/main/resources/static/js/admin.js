import { getAllDescriptors, getAllLoanables } from "./api.js";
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

if (loggedIn) {
    loadInventory();
}
