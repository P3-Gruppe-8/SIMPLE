export function setUpFilledList(element, maybeLoanable, maybeLoan) {
    const loanable = {
        name: maybeLoanable?.name ?? "UNKNOWN",
        barcode: maybeLoanable?.barcode ?? null,
        infoField: maybeLoanable?.infoField ?? null,
        agreedReturnDate: maybeLoan?.agreedReturnDate.slice(0, 10) ?? null,
        borrower: maybeLoan?.borrower ?? null,
        lender: maybeLoan?.lender ?? null,
        note: maybeLoan?.note ?? null,
    };



    // Split info into seperate lines
    const infoLines = (loanable.infoField ?? "")
        .split(";")
        .map((field) => field.trim().replace(/\s+/g, " "))
        .filter(Boolean);

    // In case some lines are null
    const line = (label, value) => (value != null ? [`${label}: ${value}`] : []);

    // Create lines
    const lines = [
        ...line("Name", loanable.name),
        ...line("Barcode", loanable.barcode),
        ...infoLines,
        ...line("Return Date", loanable.agreedReturnDate),
        ...line("Borrower", loanable.borrower),
        ...line("Lender", loanable.lender),
        ...line("Note", loanable.note),
    ];
    
    const container = document.createElement("div");
    container.className = "filled-fields";

    // Create HTML from lines
    for (const line of lines) {
        const wrapper = document.createElement("div");
        wrapper.className = "filled-field";

        const label = document.createElement("span");
        label.textContent = line;

        wrapper.append(label);
        container.append(wrapper);
    }

    // Replace previous fields if they exist
    const target =
        element.querySelector(".filled-fields") ??
        element.querySelector(".search-result");

    target?.replaceWith(container);
}
