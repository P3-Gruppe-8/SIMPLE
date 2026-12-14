// A loanable unit's name, like "Loan laptop #3": the same in every dialog, toast and alert
export function unitName(descriptorName, unitNumber) {
    return descriptorName + " #" + unitNumber;
}
