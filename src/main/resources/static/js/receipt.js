// A receipt: a table of scanned item types and how many of each
import {
    addBarcode,
    getAllDescriptors,
    getItemDetails,
    getOneLoanable,
} from "./api.js";
import { showErrorToast, showToast } from "./toast.js";
import { isLoggedIn } from "./session.js";
import { askForStaffId } from "./staffIdDialog.js";
import { claimScans } from "./scanning.js";
import { setUpSearchableList } from "./searchableList.js";
import { unitName } from "./unitName.js";

export function setUpReceipt(receipt) {
    const form = receipt.closest("form");
    const field = form.querySelector(".barcode-field");
    const input = field.querySelector("input");
    const rows = receipt.querySelector("tbody");
    const submitButton = form.querySelector('button[type="submit"]');

    field.addEventListener("scan", () => {
        const barcode = input.value.trim();
        input.value = ""; // ready for the next manual entry
        if (barcode) {
            addOne(barcode);
        }
    });

    // so a cancelled receipt isn't there next time the dialog opens
    form.closest("dialog").addEventListener("close", () => {
        rows.replaceChildren();
        linesChanged();
    });

    function addOne(barcode) {
        let row = findRow(barcode);
        if (row) {
            const amountInput = row.querySelector(".receipt-amount input");
            amountInput.value = Number(amountInput.value) + 1;
            linesChanged();
        } else {
            row = rows.insertRow();
            row.dataset.barcode = barcode;
            const nameCell = row.insertCell();
            nameCell.className = "receipt-name";
            nameCell.textContent = barcode; // until the name arrives, or if the barcode is unknown
            if ("loanables" in receipt.dataset) {
                nameLoanable(row, nameCell);
            } else {
                nameItemType(row, nameCell);
            }
            const amountCell = row.insertCell();
            amountCell.className = "receipt-amount";
            amountCell.append(...createAmountControls(row));
            linesChanged();
        }
        // the latest scan goes on top, so it's visible on a long receipt
        rows.prepend(row);
        receipt.scrollTop = 0;
        highlight(row);
    }

    function nameItemType(row, nameCell) {
        getItemDetails(row.dataset.barcode)
            .then((details) => {
                nameCell.textContent = details.name;
                linesChanged();
            })
            .catch((error) => {
                if (error.status === 404) {
                    row.classList.add("unknown");
                    unknownPrompts = unknownPrompts
                        .then(() => askAboutUnknown(row, nameCell))
                        .catch(console.error); // so one failed prompt won't stop every later prompt from opening
                } else {
                    console.error(error);
                }
            });
    }

    // a loanable receipt has a line per unit, named like "Laptop #3". there's nothing to register, so an unknown barcode is dropped
    function nameLoanable(row, nameCell) {
        getOneLoanable(row.dataset.barcode)
            .then((unit) => {
                nameCell.textContent = unitName(
                    unit.descriptorName,
                    unit.unitNumber,
                );
                linesChanged();
            })
            .catch((error) => {
                if (error.status === 404) {
                    showErrorToast(
                        "No loanable here has the barcode " +
                            row.dataset.barcode,
                    );
                    row.remove();
                    linesChanged();
                } else {
                    console.error(error);
                }
            });
    }

    // the user undoes the scan, attaches the barcode to an existing item type, or registers a new one
    async function askAboutUnknown(row, nameCell) {
        if (!row.isConnected) {
            return; // the receipt was closed or the line removed while this waited
        }
        const prompt = document.getElementById("unknown-barcode-dialog");
        prompt.querySelector(".unknown-barcode").textContent =
            row.dataset.barcode;
        // nothing to write off for an item type that isn't registered, so write-off only offers undo and attach
        const canRegister = !("noRegister" in receipt.dataset);
        let question = "Do you want to attach it to an existing item type?";
        if (canRegister) {
            question =
                "Do you want to attach it to an existing item type, or register a new one?";
        }
        prompt.querySelector(".unknown-barcode-question").textContent =
            question;
        prompt
            .querySelector('button[value="register"]')
            .classList.toggle("invisible", !canRegister);
        // attach fills the top row alone when register is hidden
        prompt
            .querySelector('button[value="attach"]')
            .classList.toggle("full-row", !canRegister);
        prompt.returnValue = "";
        prompt.showModal();
        // while we ask about this barcode, other scans are ignored, so the worker deals with one item at a time
        const releaseBlock = claimScans(() => {
            // tell them the scan was ignored, e.g. shake the dialog or show "answer this first"
        }, /.*/);
        try {
            await waitForClose(prompt);

            const answer = prompt.returnValue;
            // because of the way conditionals are evaluated, this only asks for a staff ID if they chose attach or register and aren't logged in
            if (
                (answer === "attach" || answer === "register") &&
                (isLoggedIn() ||
                    (await askForStaffId(
                        "Scan or type your staff ID to " +
                            answer +
                            " the barcode.",
                    )))
            ) {
                let name;
                if (answer === "attach") {
                    name = await attachUnknown(row.dataset.barcode);
                } else {
                    name = await registerUnknown(row.dataset.barcode);
                }
                if (name !== null) {
                    nameCell.textContent = name;
                    row.classList.remove("unknown");
                    linesChanged();
                    return;
                }
            }
            // this happens when they pressed "undo"
            row.remove();
            linesChanged();
        } finally {
            releaseBlock();
        }
    }

    // a minus button, the amount field and a plus button
    function createAmountControls(row) {
        // text, not type="number", so a scan into it can be taken back out (see scanning.js)
        // additionally, type="number" would not save you from accidental scans as barcodes usually consist of numbers
        // but since the inputMode is set to numeric you basically can't input letters from the iPad anyway
        const input = document.createElement("input");
        input.type = "text";
        input.inputMode = "numeric";
        input.autocomplete = "off";
        input.value = 1;
        input.addEventListener(
            "change",
            () => setAmount(Math.floor(Number(input.value))), // if the input value somehow contains text the whole line gets removed due to math.floor returning NaN (see the inside of setAmount). decimals get floored
        );

        const minus = createStepButton("images/minus-solid-full.svg");
        minus.addEventListener("click", () =>
            setAmount(Number(input.value) - 1),
        );
        const plus = createStepButton("images/plus-solid-full.svg");
        plus.addEventListener("click", () =>
            setAmount(Number(input.value) + 1),
        );

        // an amount below 1 (or a cleared field) removes the line
        function setAmount(amount) {
            if (amount >= 1) {
                input.value = amount;
            } else {
                row.remove();
            }
            linesChanged();
        }

        return [minus, input, plus];
    }

    function createStepButton(icon) {
        const button = document.createElement("button");
        button.type = "button"; // the default type would submit the form
        button.className = "receipt-step raised";
        const image = document.createElement("img");
        image.src = icon;
        image.alt = "";
        button.append(image);
        return button;
    }

    function findRow(barcode) {
        for (const row of rows.children) {
            if (row.dataset.barcode === barcode) {
                return row;
            }
        }
        return null;
    }

    function highlight(row) {
        row.classList.remove("scanned");
        void row.offsetWidth; // makes the browser notice the removal
        row.classList.add("scanned");
    }

    function updateSubmitButton() {
        submitButton.disabled = rows.children.length === 0;
    }

    // lets others, like the inventory count, follow the receipt's lines
    function linesChanged() {
        updateSubmitButton();
        receipt.dispatchEvent(new Event("receipt-change"));
    }

    updateSubmitButton();
}

// a queue of "unknown barcode" prompts, so they open one at a time.
// it always holds the last prompt in line; each new prompt chains onto it with .then,
// so it opens only once the one before it is closed.
// it starts as an already-finished promise so the first prompt opens right away.
let unknownPrompts = Promise.resolve();

// opens the register dialog with the barcode filled in. returns the entered name, or null if cancelled.
async function registerUnknown(barcode) {
    const dialog = document.getElementById("register-consumable-dialog");
    const form = dialog.querySelector("form");
    let name = null;
    // script.js does the registering; this only notices that it happened
    const onSubmit = () =>
        (name = document.getElementById("item-type-name").value);
    form.addEventListener("submit", onSubmit);
    document
        .getElementById("item-id")
        .closest(".barcode-field").dataset.prefill = barcode;
    dialog.showModal();
    await waitForClose(dialog);
    form.removeEventListener("submit", onSubmit);
    return name;
}

// lets the user pick an existing consumable item type for the barcode. returns its name, or null if cancelled.
async function attachUnknown(barcode) {
    const dialog = document.getElementById("attach-barcode-dialog");
    const form = dialog.querySelector("form");
    const message = dialog.querySelector(".attach-barcode-message");
    const list = dialog.querySelector(".search-result");
    const submitButton = form.querySelector('button[type="submit"]');

    let descriptors;
    try {
        descriptors = await getAllDescriptors();
    } catch (error) {
        console.error(error);
        showErrorToast(error.message);
        return null;
    }
    const consumables = [];
    for (const descriptor of descriptors) {
        if (!descriptor.loanable) {
            consumables.push(descriptor); // loanable item types have no barcodes
        }
    }
    // the shared list makes the items searchable and selectable
    setUpSearchableList(dialog.querySelector(".searchable-list"), consumables);

    const intro = "Choose the item type that has the barcode " + barcode + ".";
    message.textContent = intro;
    let name = null;

    // the dialog stays open on an error, so they can pick another item type or cancel
    async function onSubmit(event) {
        event.preventDefault();
        const selected = list.querySelector("li.selected");
        if (selected === null) {
            message.textContent = intro + " Pick one from the list.";
            return;
        }
        submitButton.disabled = true; // so a double tap doesn't send it twice
        try {
            showToast(await addBarcode(selected.dataset.id, barcode));
            name = selected.textContent.trim();
            dialog.close();
        } catch (error) {
            console.error(error);
            message.textContent = error.message + ". Try again.";
        } finally {
            submitButton.disabled = false;
        }
    }

    form.addEventListener("submit", onSubmit);
    dialog.showModal();
    await waitForClose(dialog);
    form.removeEventListener("submit", onSubmit);
    return name;
}

function waitForClose(dialog) {
    return new Promise((resolve) =>
        dialog.addEventListener("close", resolve, { once: true }),
    );
}

// shows a change to stock as a green +n or a red -n
export function showStockChange(cell, change) {
    if (change > 0) {
        cell.textContent = "+" + change;
        cell.classList.add("added");
    } else {
        cell.textContent = String(change);
        cell.classList.add("removed");
    }
}

// shows every line with a ✓ or ✗ once its request is done.
// sign is 1 if the amounts are added to stock and -1 if they're removed
export function showReceiptResults(title, items, applyItem, sign) {
    const dialog = document.getElementById("receipt-results-dialog"); // this one is not specific to any receipt, and lives outside the views and modes in the HTML, which is why we use getElementById just this once
    const rows = dialog.querySelector("tbody");
    dialog.querySelector("h2").textContent = title;
    rows.replaceChildren();
    for (const item of items) {
        const row = rows.insertRow();
        row.insertCell().textContent = item.name;
        const amountCell = row.insertCell();
        amountCell.className = "receipt-amount";
        showStockChange(amountCell, sign * item.amount);
        const statusCell = row.insertCell();
        statusCell.className = "receipt-status";
        statusCell.textContent = "…";
        applyItem(item)
            .then(() => {
                statusCell.textContent = "✓";
                statusCell.classList.add("succeeded");
            })
            .catch((error) => {
                console.error(error);
                statusCell.textContent = "✗";
                statusCell.classList.add("failed");
            });
    }
    dialog.showModal();
}

// takes a line off the receipt, as if its amount was cleared
export function removeReceiptLine(receipt, barcode) {
    for (const row of receipt.querySelector("tbody").children) {
        if (row.dataset.barcode === barcode) {
            const input = row.querySelector(".receipt-amount input");
            input.value = 0;
            input.dispatchEvent(new Event("change"));
            return;
        }
    }
}

// the receipt's lines as [{ barcode, name, amount }]
export function getReceiptItems(receipt) {
    const items = [];
    for (const row of receipt.querySelector("tbody").children) {
        const amount = Number(row.querySelector(".receipt-amount input").value);
        const name = row.querySelector(".receipt-name").textContent;
        items.push({
            barcode: row.dataset.barcode,
            name: name,
            amount: amount,
        });
    }
    return items;
}
