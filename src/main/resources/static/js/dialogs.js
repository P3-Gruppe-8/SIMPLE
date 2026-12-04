// Submit handlers and behaviour for the menu dialogs.
import {
    deregisterItemType,
    getAllDescriptors,
    getBarcodes,
    getItemDetails,
    registerItemType,
    restock,
    writeOff,
} from "./api.js";
import { hide, show } from "./navigation.js";
import { showErrorToast, showToast } from "./toast.js";
import { getReceiptItems, showReceiptResults } from "./receipt.js";

export function setUpDialogs() {
    resetFormsOnClose();
    setUpRegisterDialog();
    setUpWriteOffDialog();
    setUpRestockDialog();
    setUpDeregisterDialog();
    setUpItemDetailsDialog();
    setUpCountDialog();
    setUpCountResultDialog();
}

function resetFormsOnClose() {
    // so a cancelled dialog doesn't show the old values next time it opens
    document.querySelectorAll("dialog").forEach((dialog) => {
        dialog.addEventListener("close", () =>
            dialog.querySelector("form")?.reset(),
        );
    });
}

function setUpRegisterDialog() {
    document
        .getElementById("register-consumable-dialog-form")
        .addEventListener("submit", (event) => {
            const itemType = {
                name: document.getElementById("item-type-name").value,
                barcode: document.getElementById("item-id").value,
                minQuantity: Number(
                    document.getElementById("item-type-min-quantity").value,
                ),
            };
            registerItemType(itemType)
                .then((text) => showToast(text))
                .catch((error) => {
                    console.error(error);
                    showErrorToast(error.message);
                });
        });
}

function setUpWriteOffDialog() {
    document
        .getElementById("write-off-dialog-form")
        .addEventListener("submit", () => {
            const receipt = document.getElementById("write-off-receipt");
            showReceiptResults("Write Off", getReceiptItems(receipt), (item) =>
                writeOff(item.barcode, item.amount),
            );
        });
}

function setUpRestockDialog() {
    document
        .getElementById("restock-dialog-form")
        .addEventListener("submit", () => {
            const receipt = document.getElementById("restock-receipt");
            showReceiptResults("Restock", getReceiptItems(receipt), (item) =>
                restock(item.barcode, item.amount),
            );
        });
}

// shows an item type's details in `result` and returns them, or null if it couldn't be loaded
async function lookUpItem(barcode, result) {
    result.textContent = "Loading...";
    show(result);
    try {
        const details = await getItemDetails(barcode);
        // several barcodes go one per line under the label, so they're easy to tell apart
        let barcodeLines = "\nBarcode: " + details.barcodes[0];
        if (details.barcodes.length > 1) {
            barcodeLines = "\nBarcodes:\n" + details.barcodes.join("\n");
        }
        // stock first, so a long barcode list can't push it out of view
        result.textContent =
            details.name + "\nIn stock: " + details.quantity + barcodeLines;
        return details;
    } catch (error) {
        console.error(error);
        if (error.status === 404) {
            result.textContent = "No item type has this barcode";
        } else {
            result.textContent = "Couldn't load the details";
        }
        return null;
    }
}

function setUpDeregisterDialog() {
    const input = document.getElementById("deregister-item-id");
    let itemToDelete = null; // the item type shown in the delete dialog
    const deleteButton = document.querySelector(
        '#deregister-dialog-form button[type="submit"]',
    );

    // Delete is only allowed for an item type that was looked up and found
    function forgetItem() {
        itemToDelete = null;
        deleteButton.disabled = true;
    }
    forgetItem();

    // every scan (or pause in typing) looks the item up
    input.closest(".barcode-field").addEventListener("scan", async () => {
        const barcode = input.value;
        forgetItem();
        const item = await lookUpItem(
            barcode,
            document.getElementById("deregister-item-details"),
        );
        if (!item || input.value !== barcode) return; // not found, or another scan came in meanwhile
        itemToDelete = item;
        deleteButton.disabled = false;
    });

    // a changed barcode needs a new lookup before it can be deleted
    input.addEventListener("input", forgetItem);

    document
        .getElementById("deregister-dialog-form")
        .addEventListener("submit", (event) => {
            event.preventDefault(); // only close once the deletion is confirmed
            if (!itemToDelete) return;

            const item = itemToDelete;
            const prompt = document.getElementById("deregister-confirm-dialog");
            const verb = item.quantity === 1 ? "is" : "are";
            prompt.querySelector(".deregister-confirm-message").textContent =
                "There " +
                verb +
                " " +
                item.quantity +
                " of " +
                item.name +
                " in stock. Are you sure you want to delete all of it?";
            prompt.returnValue = "";
            prompt.addEventListener(
                "close",
                () => {
                    if (prompt.returnValue !== "delete") return;
                    document.getElementById("deregister-dialog").close();
                    deregisterItemType(item.barcode)
                        .then((text) => showToast(text))
                        .catch((error) => console.error(error));
                },
                { once: true },
            );
            prompt.showModal();
        });

    // form reset doesn't clear the looked-up item, so do it when the dialog closes
    document
        .getElementById("deregister-dialog")
        .addEventListener("close", () => {
            forgetItem();
            hide(document.getElementById("deregister-item-details"));
        });
}

function setUpItemDetailsDialog() {
    const input = document.getElementById("item-details-item-id");

    // every scan looks the item up straight away
    input
        .closest(".barcode-field")
        .addEventListener("scan", () =>
            lookUpItem(
                input.value,
                document.getElementById("item-details-result"),
            ),
        );

    // form reset doesn't clear the details, so do it when the dialog closes
    document
        .getElementById("item-details-dialog")
        .addEventListener("close", () =>
            hide(document.getElementById("item-details-result")),
        );
}

// lists every consumable item type with how many were scanned of how many are in stock
function setUpCountDialog() {
    const dialog = document.getElementById("count-dialog");
    const receipt = document.getElementById("count-receipt");
    const rows = document.querySelector("#count-overview tbody");
    let consumables = [];

    // fresh stock numbers every time a count starts
    dialog.addEventListener("toggle", async (event) => {
        if (event.newState !== "open") return;
        consumables = [];
        render();
        try {
            for (const descriptor of await getAllDescriptors()) {
                if (!descriptor.loanable) {
                    consumables.push(descriptor);
                }
            }
        } catch (error) {
            console.error(error);
            showErrorToast(error.message);
        }
        render();
    });

    receipt.addEventListener("receipt-change", render);

    // read before the dialog closes, since closing clears the receipt
    document
        .getElementById("count-dialog-form")
        .addEventListener("submit", () =>
            showCountDeltas(consumables, countScans()),
        );

    // how many of each item type were scanned, by name
    function countScans() {
        // item type names are unique within an office, so a scan is matched by name
        const counted = new Map();
        for (const item of getReceiptItems(receipt)) {
            counted.set(
                item.name,
                (counted.get(item.name) ?? 0) + item.amount,
            );
        }
        return counted;
    }

    function render() {
        const counted = countScans();
        rows.replaceChildren();
        for (const descriptor of consumables) {
            const amount = counted.get(descriptor.name) ?? 0;
            const row = rows.insertRow();
            row.insertCell().textContent = descriptor.name;
            const amountCell = row.insertCell();
            amountCell.className = "receipt-amount";
            amountCell.textContent = amount + " of " + descriptor.quantity;
            const statusCell = row.insertCell();
            statusCell.className = "receipt-status";
            if (amount === descriptor.quantity) {
                statusCell.textContent = "✓";
                statusCell.classList.add("succeeded");
            } else if (amount === 0) {
                statusCell.textContent = "✗";
                row.classList.add("not-counted");
            } else if (amount > descriptor.quantity) {
                statusCell.textContent = "!";
                statusCell.classList.add("failed");
            } else {
                statusCell.textContent = "…";
            }
        }
    }
}

// the latest count's differences from stock, as [{ id, name, delta, amount }]
let countDeltas = [];

// shows how much each item type would be written off or restocked to match the count
function showCountDeltas(consumables, counted) {
    const dialog = document.getElementById("count-result-dialog");
    const rows = dialog.querySelector("tbody");
    rows.replaceChildren();
    countDeltas = [];
    for (const descriptor of consumables) {
        const delta = (counted.get(descriptor.name) ?? 0) - descriptor.quantity;
        if (delta === 0) {
            continue;
        }
        let label = "Write off " + -delta;
        if (delta > 0) {
            label = "Restock " + delta;
        }
        countDeltas.push({
            id: descriptor.id,
            name: descriptor.name,
            delta: delta,
            amount: label,
        });
        const row = rows.insertRow();
        row.insertCell().textContent = descriptor.name;
        const labelCell = row.insertCell();
        labelCell.className = "receipt-amount";
        labelCell.textContent = label;
    }
    const empty = countDeltas.length === 0;
    dialog
        .querySelector(".count-result-empty")
        .classList.toggle("invisible", !empty);
    dialog.querySelector(".receipt").classList.toggle("invisible", empty);
    dialog.querySelector('button[type="submit"]').disabled = empty;
    dialog.showModal();
}

function setUpCountResultDialog() {
    document
        .getElementById("count-result-dialog-form")
        .addEventListener("submit", () =>
            showReceiptResults("Inventory Count", countDeltas, applyCountDelta),
        );
}

async function applyCountDelta(item) {
    // restock and write off go by barcode, and any of the item type's barcodes will do
    const barcodes = await getBarcodes(item.id);
    if (item.delta > 0) {
        return await restock(barcodes[0], item.delta);
    }
    return await writeOff(barcodes[0], -item.delta);
}
