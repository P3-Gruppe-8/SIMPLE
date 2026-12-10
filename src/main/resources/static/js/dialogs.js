// Submit handlers and behaviour for the menu dialogs.
import {
    deregisterItemType,
    getItemDetails,
    registerItemType,
    restock,
    writeOff,
    newLoan,
    endLoan,
    getAllDescriptors,
    getAllLoanables,
    getAllLoans,
} from "./api.js";
import { hide, show } from "./navigation.js";
import { showErrorToast, showToast } from "./toast.js";
import { getReceiptItems, showReceiptResults } from "./receipt.js";
import { setUpSearchableList } from "./searchableList.js";
import { setUpFillableList } from "./fillableList.js";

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
        .addEventListener("submit", () => {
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

function setUpNewLoanDialog() {
    const form = document.getElementById("create-loan-dialog-form");

    form.addEventListener("submit", (e) => {
        const loanDetails = {
            loanableBarcode: document.getElementById("create-loan-item-id").value,
            borrower: document.getElementById("create-loan-end-user").value,
            note: document.getAnimations("create-loan-note").value,
            agreedReturnDate: new Date(document.getElementById("create-loan-date").value).setUTCHours(25, 59, 59),
        };
        newLoan(loanDetails)
            .then((text) => showToast(text))
            .catch((error) => {
                console.error(error);
                showErrorToast(error.message);
            });
    });

}

function setUpReturnLoanDialog() {
    const form = document.getElementById("return-loanable-dialog");

    form.addEventListener("submit", (e) => {
        const barcode = document.getElementById("return-loanable-item-id").value;
        endLoan(barcode)
            .then((text) => showToast(text))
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
            const loanableDescriptors = descriptors.filter((descriptor) => descriptor.loanable);
            setUpSearchableList(form.querySelector(".searchable-list"), loanableDescriptors);

            form.querySelector(".next-button").addEventListener("click", () => {
                const input = form.querySelector(".searchable-list li.selected");
                const inputName = input.textContent;

                const selectedDescriptor = loanableDescriptors.filter((descriptor) => descriptor.name == inputName);

                setUpFillableList(form.querySelector(".fillable-list"), selectedDescriptor[0].infoTemplate);

                form.addEventListener("submit", (e) => {
                    const inputs = form.querySelectorAll(".fillable-fields input");

                    const newLoanable = {
                        barcode: document.getElementById("register-loanable-item-id").value,
                        descriptor: selectedDescriptor,
                        // Changing from seperate inputs to one string seperated by semicolon, semicolons in inputs replaced with colon
                        infoTemplate: [...inputs].map((input) => input.value.replaceAll(";", ":").trim()).join(";"),
                    }

                })
                
            });
        });
        
    }
    });

}

function setUpExtendLoan() {
    const form = document.getElementById("extend-loan-dialog");

    form.addEventListener("command", (event) => {
    if (event.command === "show-modal") {
        getAllLoanables().then((loanables) => {
            getAllLoans().then((loans) => {
                
                // Filter for Loanables with active Loans
                const activeLoanables = loanables.filter((loanable) =>
                    loans.some((loan) => loan.barcode === loanable.barcode)
                );

                // If no active loans return
                if (activeLoanables.length < 1) { return; };
                
                getAllDescriptors().then((descriptors) => {
                    
                    // Give names to loanables for display purposes 
                    const nameById = Object.fromEntries(descriptors.map((d) => [d.id, d.name]));
                    const loanablesWithNames = activeLoanables.map((loanable) => ({
                        ...loanable,
                        name: nameById[loanable.descriptorId] + " " + loanable.unitNumber,
                    }));

                    setUpSearchableList(form.querySelector(".searchable-list"), loanablesWithNames);

                    form.querySelector(".next-button").addEventListener("click", () => {
                        
                        // Find selected Loan
                        const inputId = form.querySelector(".searchable-list li.selected");
                        const inputName = inputId.textContent;
                        const selectedLoanable = loanablesWithNames.find((loanable) => loanable.name == inputName);
                        const selectedLoan = loans.find((loans) => loans.barcode === selectedLoanable?.barcode);

                        // Select input for date
                        const dateInput = form.querySelector(".date-input");

                        // Set date picker date to agreed return date of selected loan, slice to fit date format
                        dateInput.value = selectedLoan.agreedReturnDate.slice(0, 10);
            
                        form.addEventListener("submit", (e) => {
                            console.log(selectedLoan);
    
                        });
                    });
                });
            })
        });
        
    }
    });
}

function setUpDeleteLoanable() {
    const form = document.getElementById("delete-loanable-dialog");

    form.addEventListener("command", (event) => {
    if (event.command === "show-modal") {

        
        
        getAllLoanables().then((loanables) => {
            getAllLoans().then((loans) => {
                
                // Filter for Loanables without active Loans
                const nonActiveLoanables = loanables.filter((loanable) =>
                    !loans.some((loan) => loan.barcode === loanable.barcode)
                );

                // If no non-active loans return
                if (nonActiveLoanables.length < 1) { return; };
                
                getAllDescriptors().then((descriptors) => {
                    
                    // Give names to loanables for display purposes 
                    const nameById = Object.fromEntries(descriptors.map((d) => [d.id, d.name]));
                    const loanablesWithNames = nonActiveLoanables.map((loanable) => ({
                        ...loanable,
                        name: nameById[loanable.descriptorId] + " " + loanable.unitNumber,
                    }));

                    setUpSearchableList(form.querySelector(".searchable-list"), loanablesWithNames);

                    const inputSearch = form.querySelector("input-list-search li.selected");
                    const inputScan = document.getElementById("delete-loanable-item-id");

                    if (inputScan.value === "") {return;};

                    console.log("searchinout", inputSearch, "scannput", inputScan);

                    form.addEventListener("submit", (e) => {
                        console.log("searchinout", inputSearch, "scannput", inputScan.value);
                    });
                   
                });
            })
        });
        
    }
    });
}