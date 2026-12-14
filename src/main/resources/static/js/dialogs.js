// Submit handlers and behaviour for the menu dialogs.
import {
    deregisterItemType,
    getAllDescriptors,
    getBarcodes,
    getItemDetails,
    registerItemType,
    restock,
    writeOff,
    newLoan,
    endLoan,
    getAllLoanables,
    getAllLoans,
    registerLoanableItem,
    changeAgreedReturnDate,
    deleteLoanableItem,
    getOneLoan,
} from "./api.js";
import { hide, show } from "./navigation.js";
import { showErrorToast, showToast } from "./toast.js";
import {
    getReceiptItems,
    removeReceiptLine,
    showReceiptResults,
    showStockChange,
} from "./receipt.js";
import { setUpSearchableList } from "./searchableList.js";
import { unitName } from "./unitName.js";
import { setUpFillableList } from "./fillableList.js";
import { setUpFilledList } from "./filledList.js";

export function setUpDialogs() {
    resetFormsOnClose();
    setUpRegisterDialog();
    setUpWriteOffDialog();
    setUpRestockDialog();
    setUpDeregisterDialog();
    setUpItemDetailsDialog();
    setUpNewLoanDialog();
    setUpReturnLoanDialog();
    setUpRegisterNewLoanable();
    setUpExtendLoan();
    setUpDeleteLoanable();
    setUpCountDialog();
    setUpCountResultDialog();
    setUpLoanableDetails();
    setUpLoanableCountDialog();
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
            event.preventDefault(); // only close once it worked, so a failed request keeps what was typed
            const itemType = {
                name: document.getElementById("item-type-name").value,
                barcode: document.getElementById("item-id").value,
                minQuantity: Number(
                    document.getElementById("item-type-min-quantity").value,
                ),
            };
            registerItemType(itemType)
                .then((text) => {
                    showToast(text);
                    document
                        .getElementById("register-consumable-dialog")
                        .close();
                })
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
            showReceiptResults(
                "Write Off",
                getReceiptItems(receipt),
                (item) => writeOff(item.barcode, item.amount),
                -1,
            );
        });
}

function setUpRestockDialog() {
    document
        .getElementById("restock-dialog-form")
        .addEventListener("submit", () => {
            const receipt = document.getElementById("restock-receipt");
            showReceiptResults(
                "Restock",
                getReceiptItems(receipt),
                (item) => restock(item.barcode, item.amount),
                1,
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
            const verb = item.quantity === 1 ? "is" : "are";
            confirmDelete(
                "There " +
                    verb +
                    " " +
                    item.quantity +
                    " of " +
                    item.name +
                    " in stock. Are you sure you want to delete all of it?",
            ).then((confirmed) => {
                if (!confirmed) return;
                document.getElementById("deregister-dialog").close();
                deregisterItemType(item.barcode)
                    .then((text) => showToast(text))
                    .catch((error) => console.error(error));
            });
        });

    // form reset doesn't clear the looked-up item, so do it when the dialog closes
    document
        .getElementById("deregister-dialog")
        .addEventListener("close", () => {
            forgetItem();
            hide(document.getElementById("deregister-item-details"));
        });
}

// asks "Are You Sure?" with the message. resolves to true if the user picks Delete
function confirmDelete(message) {
    const prompt = document.getElementById("delete-confirm-dialog");
    prompt.querySelector(".delete-confirm-message").textContent = message;
    prompt.returnValue = "";
    return new Promise((resolve) => {
        prompt.addEventListener(
            "close",
            () => resolve(prompt.returnValue === "delete"),
            { once: true },
        );
        prompt.showModal();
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

function setUpNewLoanDialog() {
    const form = document.getElementById("create-loan-dialog-form");

    form.addEventListener("submit", (event) => {
        event.preventDefault(); // only close once it worked, so a failed request keeps what was typed
        const loanDetails = {
            loanableBarcode: document.getElementById("create-loan-item-id")
                .value,
            borrower: document.getElementById("create-loan-end-user").value,
            note: document.getElementById("create-loan-note").value,
            agreedReturnDate: new Date(
                document.getElementById("create-loan-date").value + "T23:59:59", // no Z: the end of the day in the tablet's time zone
            ).toISOString(),
        };
        newLoan(loanDetails)
            .then((text) => {
                showToast(text);
                form.closest("dialog").close();
            })
            .catch((error) => {
                console.error(error);
                showErrorToast(error.message);
            });
    });
}

function setUpReturnLoanDialog() {
    const form = document.getElementById("return-loanable-dialog");

    form.addEventListener("submit", (event) => {
        event.preventDefault(); // only close once it worked, so a failed request keeps what was typed
        const barcode = document.getElementById(
            "return-loanable-item-id",
        ).value;
        endLoan(barcode)
            .then((text) => {
                showToast(text);
                form.close();
            })
            .catch((error) => {
                console.error(error);
                showErrorToast(error.message);
            });
    });
}

function setUpRegisterNewLoanable() {
    const form = document.getElementById("register-loanable-dialog");

    form.addEventListener("command", (event) => {
        if (event.command === "show-modal") {
            getAllDescriptors().then((descriptors) => {
                const loanableDescriptors = descriptors.filter(
                    (descriptor) => descriptor.loanable,
                );
                setUpSearchableList(
                    form.querySelector(".searchable-list"),
                    loanableDescriptors,
                );

                // onclick, not addEventListener: this runs on every open
                form.querySelector(".next-button").onclick = () => {
                    const selected = form.querySelector(
                        ".searchable-list li.selected",
                    );
                    if (!selected) {
                        showErrorToast("Pick an item type first");
                        return;
                    }
                    const selectedDescriptor = loanableDescriptors.find(
                        (descriptor) =>
                            descriptor.id === Number(selected.dataset.id),
                    );

                    setUpFillableList(
                        form.querySelector(".fillable-list"),
                        selectedDescriptor.infoTemplate,
                    );

                    form.onsubmit = (event) => {
                        event.preventDefault(); // only close once it worked, so a failed request keeps what was typed
                        const inputs = form.querySelectorAll(
                            ".fillable-fields input",
                        );

                        const newLoanable = {
                            barcode: document.getElementById(
                                "register-loanable-item-id",
                            ).value,
                            descriptorId: selectedDescriptor.id,
                            // Changing from seperate inputs to one string seperated by semicolon, semicolons in inputs replaced with colon
                            infoField: [...inputs]
                                .map((input) => {
                                    const title = input.dataset.field;
                                    const label = title.endsWith(":")
                                        ? title
                                        : title + ":";
                                    return `${label} ${input.value.replaceAll(";", ":").trim()}`;
                                })
                                .join(";"),
                        };

                        registerLoanableItem(newLoanable)
                            .then((unitNumber) => {
                                showToast(
                                    "Created loanable " +
                                        unitName(
                                            selectedDescriptor.name,
                                            unitNumber,
                                        ),
                                );
                                form.close();
                            })
                            .catch((error) => {
                                console.error(error);
                                showErrorToast(error.message);
                            });
                    };
                };
            });
        }
    });
}

function setUpExtendLoan() {
    const form = document.getElementById("extend-loan-dialog");

    form.addEventListener("command", (event) => {
        if (event.command === "show-modal") {
            getAllLoans().then((loans) => {
                // Check if any loans
                if (loans.length < 1) {
                    return;
                }

                // Give names to loanables for display purposes. Name is descriptor name + unitnumber
                const loansWithNames = loans.map((loan) => ({
                    ...loan,
                    name: unitName(loan.descriptorName, loan.unitNumber),
                }));

                setUpSearchableList(
                    form.querySelector(".searchable-list"),
                    loansWithNames,
                );

                // onclick, not addEventListener: this runs on every open
                form.querySelector(".next-button").onclick = () => {
                    // Find selected Loan
                    const selected = form.querySelector(
                        ".searchable-list li.selected",
                    );
                    if (!selected) {
                        showErrorToast("Pick a loan first");
                        return;
                    }
                    const selectedLoan = loans.find(
                        (loan) => loan.id === Number(selected.dataset.id),
                    );
                    // Select input for date
                    const dateInput = form.querySelector(".date-input");

                    // Set date picker date to agreed return date of selected loan, slice to fit date format
                    dateInput.value = selectedLoan.agreedReturnDate.slice(
                        0,
                        10,
                    );

                    form.onsubmit = (event) => {
                        event.preventDefault(); // only close once it worked, so a failed request keeps what was typed
                        const newDate = dateInput.value;
                        changeAgreedReturnDate(selectedLoan.id, newDate)
                            .then(() => {
                                showToast(
                                    "Return date for " +
                                        unitName(
                                            selectedLoan.descriptorName,
                                            selectedLoan.unitNumber,
                                        ) +
                                        " updated to " +
                                        newDate,
                                );
                                form.close();
                            })
                            .catch((error) => {
                                console.error(error);
                                showErrorToast(error.message);
                            });
                    };
                };
            });
        }
    });
}

function setUpDeleteLoanable() {
    const form = document.getElementById("delete-loanable-dialog");
    // Listen for dialog openeing
    form.addEventListener("command", (event) => {
        if (event.command === "show-modal") {
            // Get input input fields for barcode and search list
            const searchableField = form.querySelector(
                ".form-field.searchable-list",
            );
            const scannableField = form.querySelector(
                ".form-field.barcode-scan",
            );

            const inputSearch =
                searchableField.querySelector(".input-list-search");
            const inputScan = scannableField.querySelector("input");

            // Show bot input fields if one was hidden prior
            show(scannableField);
            show(searchableField);
            getAllLoanables().then((loanables) => {
                // Give names to loanables for display purposes, name is descrittor name followed by unitnumber
                const loanablesWithNames = loanables.map((loanable) => ({
                    ...loanable,
                    name: unitName(
                        loanable.descriptorName,
                        loanable.unitNumber,
                    ),
                }));

                // Set up searchable list
                setUpSearchableList(
                    form.querySelector(".searchable-list"),
                    loanablesWithNames,
                );

                // Hide other input field if one is used
                searchableField.addEventListener("input", () => {
                    hide(scannableField);
                    show(searchableField);
                });
                scannableField.addEventListener("input", () => {
                    hide(searchableField);
                    show(scannableField);
                });
                scannableField.addEventListener("scan", () => {
                    hide(searchableField);
                    show(scannableField);
                });

                form.onsubmit = (event) => {
                    event.preventDefault(); // only close once the delete is confirmed
                    // Get inputs
                    const barcode = inputScan.value.trim().toLowerCase();
                    const name = inputSearch.value.trim();

                    // Get selected loan
                    const selectedLoanable = barcode
                        ? loanablesWithNames.find(
                              (loanable) => loanable.barcode === barcode,
                          )
                        : loanablesWithNames.find(
                              (loanable) => loanable.name === name,
                          );

                    if (!selectedLoanable) {
                        showErrorToast("No matching item found");
                        return;
                    }

                    confirmDelete(
                        "Delete " + selectedLoanable.name + " from stock?",
                    ).then((confirmed) => {
                        if (!confirmed) return;
                        form.close(); // closes on errors too, so the toast isn't hidden behind the dialog
                        deleteLoanableItem(selectedLoanable.id)
                            .then(() =>
                                showToast("Deleted " + selectedLoanable.name),
                            )
                            .catch((error) => {
                                console.error(error);
                                showErrorToast(error.message);
                            });
                    });
                };
            });
        }
    });
}

function setUpLoanableDetails() {
    const form = document.getElementById("loanable-details-dialog");
    // Listen for dialog openeing
    form.addEventListener("command", (event) => {
        if (event.command === "show-modal") {
            // Get input input fields for barcode and search list
            const searchableField = form.querySelector(
                ".form-field.searchable-list",
            );
            const scannableField = form.querySelector(
                ".form-field.barcode-scan",
            );

            const inputSearch =
                searchableField.querySelector(".input-list-search");
            const inputScan = scannableField.querySelector("input");

            // Show bot input fields if one was hidden prior
            show(scannableField);
            show(searchableField);
            getAllLoanables().then((loanables) => {
                // Give names to loanables for display purposes, name is descrittor name followed by unitnumber
                const loanablesWithNames = loanables.map((loanable) => ({
                    ...loanable,
                    name: unitName(
                        loanable.descriptorName,
                        loanable.unitNumber,
                    ),
                }));

                // Set up searchable list
                setUpSearchableList(
                    form.querySelector(".searchable-list"),
                    loanablesWithNames,
                );

                // Hide other input field if one is used
                searchableField.addEventListener("input", () => {
                    hide(scannableField);
                    show(searchableField);
                });
                scannableField.addEventListener("input", () => {
                    hide(searchableField);
                    show(scannableField);
                });
                scannableField.addEventListener("scan", () => {
                    hide(searchableField);
                    show(scannableField);
                });

                form.querySelector(".next-button").onclick = () => {
                    // Get inputs
                    const barcode = inputScan.value.trim().toLowerCase();
                    const name = inputSearch.value.trim();

                    // Get selected loan
                    const selectedLoanable = barcode
                        ? loanablesWithNames.find(
                              (loanable) => loanable.barcode === barcode,
                          )
                        : loanablesWithNames.find(
                              (loanable) => loanable.name === name,
                          );

                    const filledList = form.querySelector(".filled-list");

                    if (selectedLoanable) {
                        getOneLoan(selectedLoanable.barcode)
                            .then((loan) =>
                                setUpFilledList(
                                    filledList,
                                    selectedLoanable,
                                    loan,
                                ),
                            )
                            .catch(() =>
                                setUpFilledList(
                                    filledList,
                                    selectedLoanable,
                                    null,
                                ),
                            );
                    } else {
                        setUpFilledList(filledList, null, null);
                    }
                };
            });
        }
    });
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
            counted.set(item.name, (counted.get(item.name) ?? 0) + item.amount);
        }
        return counted;
    }

    // presses the hidden receipt line's own minus button, so the receipt removes the line at 0
    function removeOne(name) {
        for (const row of receipt.querySelector("tbody").children) {
            if (row.querySelector(".receipt-name").textContent === name) {
                row.querySelector(".receipt-step").click();
                return;
            }
        }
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
            // only scans add to the count, but a wrong scan can be taken back
            if (amount > 0) {
                amountCell.append(
                    createMinusButton(() => removeOne(descriptor.name)),
                );
            }
            amountCell.append(amount + " of " + descriptor.quantity);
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

// lists the units not scanned yet, so the list shrinks as the count goes on
function setUpLoanableCountDialog() {
    const dialog = document.getElementById("loanable-count-dialog");
    const receipt = document.getElementById("loanable-count-receipt");
    const rows = document.querySelector("#loanable-count-overview tbody");
    // the units that should be in the office: every unit that isn't lent out, named like "Laptop #3"
    let units = [];

    // fresh units and loans every time a count starts
    dialog.addEventListener("toggle", async (event) => {
        if (event.newState !== "open") return;
        units = [];
        render();
        try {
            const loans = await getAllLoans();
            for (const loanable of await getAllLoanables()) {
                const lentOut = loans.some(
                    (loan) => loan.barcode === loanable.barcode,
                );
                if (!lentOut) {
                    units.push({
                        ...loanable,
                        name: unitName(
                            loanable.descriptorName,
                            loanable.unitNumber,
                        ),
                    });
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
        .getElementById("loanable-count-dialog-form")
        .addEventListener("submit", () => {
            showLoanableCountResult(notScanned(), lentOutScans());
        });

    // the scanned barcodes, lowercase like the stored ones. a unit scanned twice still counts once
    function scannedBarcodes() {
        const scanned = new Set();
        for (const item of getReceiptItems(receipt)) {
            scanned.add(item.barcode.toLowerCase());
        }
        return scanned;
    }

    function notScanned() {
        const scanned = scannedBarcodes();
        return units.filter((unit) => !scanned.has(unit.barcode));
    }

    function findUnit(barcode) {
        return units.find((unit) => unit.barcode === barcode.toLowerCase());
    }

    // a scanned unit that isn't expected here is lent out. the receipt drops unknown barcodes,
    // and shows the barcode as the name until the lookup is done, so wait for the name
    function lentOutScans() {
        const lentOut = [];
        for (const item of getReceiptItems(receipt)) {
            const named = item.name !== item.barcode;
            if (named && findUnit(item.barcode) === undefined) {
                lentOut.push(item);
            }
        }
        return lentOut;
    }

    // one list: unexpected scans on top, then the units not scanned yet, then the scanned units
    function render() {
        const items = getReceiptItems(receipt); // the newest scan first
        rows.replaceChildren();

        for (const item of lentOutScans()) {
            addUnitRow(
                rows,
                item.name + " (lent out)",
                "lent-out",
                item.barcode,
                () => removeReceiptLine(receipt, item.barcode),
            );
        }

        for (const unit of notScanned()) {
            addUnitRow(rows, unit.name, "missing", unit.barcode, null);
        }

        // in the order they were scanned, so the latest is at the bottom
        for (let i = items.length - 1; i >= 0; i--) {
            const unit = findUnit(items[i].barcode);
            if (unit !== undefined) {
                addUnitRow(rows, unit.name, "found", items[i].barcode, () =>
                    removeReceiptLine(receipt, items[i].barcode),
                );
            }
        }

        // a lent-out scan goes on top, which may be scrolled away, so bring it into view.
        // green scans don't move the list, so the missing units stay where the user is looking
        if (items.length > 0) {
            for (const row of rows.children) {
                const isLatest = row.dataset.barcode === items[0].barcode;
                if (isLatest && row.classList.contains("lent-out")) {
                    row.scrollIntoView({ block: "nearest" });
                }
            }
        }
    }
}

// one unit in the loanable count. state is "missing", "found" or "lent-out", and removeScan is null for a missing unit
function addUnitRow(rows, name, state, barcode, removeScan) {
    const row = rows.insertRow();
    row.className = state;
    row.dataset.barcode = barcode;
    row.insertCell().textContent = name;
    const undoCell = row.insertCell();
    undoCell.className = "receipt-amount";
    if (removeScan !== null) {
        undoCell.append(createMinusButton(removeScan));
    }
    const statusCell = row.insertCell();
    statusCell.className = "receipt-status";
    if (state === "found") {
        statusCell.textContent = "✓";
    } else if (state === "lent-out") {
        statusCell.textContent = "!";
    }
}

function createMinusButton(onClick) {
    const button = document.createElement("button");
    button.type = "button"; // the default type would submit the form
    button.className = "receipt-step raised";
    const image = document.createElement("img");
    image.src = "images/minus-solid-full.svg";
    image.alt = "Remove one";
    button.append(image);
    button.addEventListener("click", onClick);
    return button;
}

// the latest count's differences from stock, as [{ id, name, amount }] where amount is +n or -n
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
        countDeltas.push({
            id: descriptor.id,
            name: descriptor.name,
            amount: delta,
        });
        const row = rows.insertRow();
        row.insertCell().textContent = descriptor.name;
        const deltaCell = row.insertCell();
        deltaCell.className = "receipt-amount";
        showStockChange(deltaCell, delta);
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
        .addEventListener("submit", (event) => {
            event.preventDefault(); // only close once the changes are confirmed
            const prompt = document.getElementById("count-confirm-dialog");
            const noun = countDeltas.length === 1 ? "item type" : "item types";
            prompt.querySelector(".count-confirm-message").textContent =
                "This changes the stock of " +
                countDeltas.length +
                " " +
                noun +
                " to match the count. Are you sure?";
            prompt.returnValue = "";
            prompt.addEventListener(
                "close",
                () => {
                    if (prompt.returnValue !== "apply") return;
                    document.getElementById("count-result-dialog").close();
                    showReceiptResults(
                        "Stock Changes",
                        countDeltas,
                        applyCountDelta,
                        1,
                    );
                },
                { once: true },
            );
            prompt.showModal();
        });
}

async function applyCountDelta(item) {
    // restock and write off go by barcode, and any of the item type's barcodes will do
    const barcodes = await getBarcodes(item.id);
    if (item.amount > 0) {
        return await restock(barcodes[0], item.amount);
    }
    return await writeOff(barcodes[0], -item.amount);
}

// what a loanable count found: units that weren't scanned, which can be deleted, and scanned units that are lent out,
// whose loans can be returned. each line has its own button, so nothing changes until the user picks it
function showLoanableCountResult(missing, lentOut) {
    const dialog = document.getElementById("loanable-count-result-dialog");
    const rows = dialog.querySelector("tbody");
    rows.replaceChildren();
    for (const unit of lentOut) {
        addReturnLoanRow(rows, unit);
    }
    for (const unit of missing) {
        addDeleteUnitRow(rows, unit);
    }
    const empty = rows.children.length === 0;
    dialog
        .querySelector(".loanable-count-result-empty")
        .classList.toggle("invisible", !empty);
    dialog.querySelector(".receipt").classList.toggle("invisible", empty);
    dialog.showModal();
}

// a unit that was scanned but is lent out. it is here, so its loan can be ended right away
function addReturnLoanRow(rows, unit) {
    const row = rows.insertRow();
    row.className = "lent-out";
    row.insertCell().textContent = unit.name + " (lent out)";
    const actionCell = row.insertCell();
    actionCell.className = "receipt-amount";
    actionCell.append(
        createRowButton(
            "Return Loan",
            "",
            () => endLoan(unit.barcode),
            () => {
                showToast("Returned " + unit.name);
                row.className = "found";
                row.cells[0].textContent = unit.name;
                actionCell.textContent = "Returned";
            },
        ),
    );
}

// a unit the count didn't find. deleting it takes it out of stock
function addDeleteUnitRow(rows, unit) {
    const row = rows.insertRow();
    row.insertCell().textContent = unit.name + " (not found)";
    const actionCell = row.insertCell();
    actionCell.className = "receipt-amount";
    actionCell.append(
        createRowButton(
            "Delete",
            "red",
            () => deleteLoanableItem(unit.id),
            () => {
                showToast("Deleted " + unit.name);
                row.className = "not-counted";
                row.cells[0].textContent = unit.name;
                actionCell.textContent = "Deleted";
            },
        ),
    );
}

// a button inside a receipt line that sends one request. onDone runs once the request succeeds
function createRowButton(label, colorClass, sendRequest, onDone) {
    const button = document.createElement("button");
    button.type = "button"; // the default type would submit the form
    button.className = "receipt-action raised " + colorClass;
    button.textContent = label;
    button.addEventListener("click", () => {
        button.disabled = true; // so a double tap doesn't send it twice
        sendRequest()
            .then(onDone)
            .catch((error) => {
                console.error(error);
                showErrorToast(error.message);
                button.disabled = false;
            });
    });
    return button;
}
