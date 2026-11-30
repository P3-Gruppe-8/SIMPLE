// Alerts
import { getAlerts } from "./api.js";
import { hideById, showById, showView } from "./navigation.js";

let showNewAlerts = false;
let currentAlertsArray = [];

let date = new Date();
let time = date.getTime();

let dummyAlertArray = [
    {
        alertType: "stock",
        urgency: "info",
        alertTextContent: "Printer Catridge quantity low (20)",
        isNewAlert: "true",
        activationTime: time,
    },
    {
        alertType: "stock",
        urgency: "warning",
        alertTextContent: "Printer Catridge quantity very low (10)",
        isNewAlert: "true",
        activationTime: time + 100,
    },
    {
        alertType: "stock",
        urgency: "critical",
        alertTextContent: "Printer Catridge quantity too low (5)",
        isNewAlert: "true",
        activationTime: time + 200,
    },
    {
        alertType: "loan",
        urgency: "info",
        alertTextContent: "Loan by LTB of Laptop 5 ends tomorrow",
        isNewAlert: "false",
        activationTime: time + 300,
    },
    {
        alertType: "loan",
        urgency: "warning",
        alertTextContent:
            "Loan by LTB of Laptop 5 has not been returned, loan ended yesterday",
        isNewAlert: "false",
        activationTime: time + 400,
    },
    {
        alertType: "loan",
        urgency: "critical",
        alertTextContent:
            "Loan by LTB of Laptop 5 has not been returned, loan ended 1 week ago",
        isNewAlert: "false",
        activationTime: time + 500,
    },
    {
        alertType: "inactivity",
        urgency: "info",
        alertTextContent: "Write off has not been used in 1 day(s)",
        isNewAlert: "false",
        activationTime: time + 600,
    },
    {
        alertType: "inactivity",
        urgency: "warning",
        alertTextContent: "Write off has not been used in 3 day(s)",
        isNewAlert: "false",
        activationTime: time + 700,
    },
    {
        alertType: "inactivity",
        urgency: "critical",
        alertTextContent: "Write off has not been used in 1 week(s)",
        isNewAlert: "false",
        activationTime: time + 800,
    },
];

currentAlertsArray = await getActiveAlerts();

updateAlerts(currentAlertsArray);

export function showAlertView(alertView) {
    updateAlerts(currentAlertsArray);

    showView(alertView);

    hideById("navbar");
    showById("alertHeader");

    hideById("alertButton");
    hideById("modeSwitch");
    hideById("newAlertsHeader");
    hideById("newAlertsRow");
    hideById("oldAlertsHeader");
    hideById("oldAlertsRow");

    const headerLabel = document.getElementById("newAlertsHeaderLabel");
    if (currentAlertsArray.length === 0) {
        showById("newAlertsHeader");
        headerLabel.textContent = "NO CURRENT ALERTS";
        return;
    }

    headerLabel.textContent = "NEW";

    hasNewAlerts();
    let hasOldAlerts = hasOlderAlerts();

    if (hasOldAlerts) {
        showById("oldAlertsRow");
    }

    if (!showNewAlerts) {
        document.getElementById("oldAlertsRow").style.paddingTop = "0.8em";
        return;
    }
    document.getElementById("oldAlertsRow").style.paddingTop = "0em";

    showById("newAlertsHeader");
    showById("newAlertsRow");

    if (!hasOldAlerts) {
        showNewAlerts = false;
        return;
    }

    showById("oldAlertsHeader");
    ageAlerts();
    showNewAlerts = false;
}

function hasNewAlerts() {
    /* 
    checks if new alerts exist and then shows them
    next time the alerts page is opened.
    */
    for (let alert in currentAlertsArray) {
        const isNewAlert = currentAlertsArray[alert].isNewAlert;

        if (isNewAlert === "true") {
            showNewAlerts = true;
            return;
        }
    }
    showNewAlerts = false;
}

function hasOlderAlerts() {
    let hasOldAlerts = false;

    for (let alert in currentAlertsArray) {
        const isOldAlert = currentAlertsArray[alert].isNewAlert;

        if (isOldAlert === "false") {
            hasOldAlerts = true;
            return hasOldAlerts;
        }
    }
    return hasOldAlerts;
}

function ageAlerts() {
    // ages alerts when they have been viewed
    for (let alert in currentAlertsArray) {
        const isNewAlert = currentAlertsArray[alert].isNewAlert;

        if (isNewAlert === "true") {
            currentAlertsArray[alert].isNewAlert = "false";
        }
    }
}

export function updateAlerts(alertArray) {
    console.log("updating alerts");
    removeAlerts();

    const sortedAlertArray = sortAlerts(alertArray);
    buildAlerts(sortedAlertArray);

    currentAlertsArray = sortedAlertArray;
    hasNewAlerts();
}

function removeAlerts() {
    // removes all alertboxes in order to rebuild them
    const newAlertsRow = document.getElementById("newAlertsRow");
    const oldAlertsRow = document.getElementById("oldAlertsRow");

    while (newAlertsRow.hasChildNodes()) {
        newAlertsRow.removeChild(newAlertsRow.firstChild);
    }

    while (oldAlertsRow.hasChildNodes()) {
        oldAlertsRow.removeChild(oldAlertsRow.firstChild);
    }
}

async function getActiveAlerts() {
    let splitAlertArray = []; // an array of three arrays: stock, loan and inactivity

    try {
        let JSONResponse = await getAlerts();
        console.log(JSONResponse);
        splitAlertArray = JSON.parse(JSONResponse);
    } catch (error) {
        console.log(error);
        return;
    }

    console.log(splitAlertArray);

    const preparedAlertArray = prepareAlertArray(splitAlertArray);
    return preparedAlertArray;
}

function prepareAlertArray(splitAlertArray) {
    let newAlertArray = [];

    for (let array in splitAlertArray) {
        addAlertType(splitAlertArray[array], array);
        console.log(splitAlertArray[array]);
        newAlertArray.concat(splitAlertArray[array]);
    }

    addIsNewAlert(newAlertArray);
    console.log(newAlertArray);
    return newAlertArray;
}

function addAlertType(alertArray, arrayNumber) {
    // arrayNumber determines the alert type
    const alertTypeArray = ["stock", "loan", "inactivity"];

    for (let alert in alertArray) {
        alertArray[alert].alertType = alertTypeArray[arrayNumber];
    }
}

function addIsNewAlert(alertArray) {
    for (let alert in alertArray) {
        alertArray[alert].isNewAlert = "true";
    }
}

function addAlertTextContent(alert) {
    const alertType = alert.alertType;
    const urgency = alert.urgency;

    switch (alertType) {
        case "stock":
            const descriptorName = alert.descriptor.name;
            const descriptorQuantity = "(" + alert.descriptor.quantity + ")";

            const urgencyText = getStockAlertUrgencyText(urgency);
            const stockAlertTextContent = descriptorName.concat(
                "",
                urgencyText,
                "",
                descriptorQuantity,
            );
            alert.textContent = stockAlertTextContent;

            break;
        case "loan":
            break;
        case "inactivity":
            break;
        default:
            throw new Error("Could not determine type of alert when building");
    }
}

function getStockAlertUrgencyText(urgency) {
    const infoTextString = "quantity low";
    const warningTextString = "quantity very low";
    const criticalTextString = "is out of stock";

    switch (urgency) {
        case "INFO":
            return infoTextString;
        case "WARNING":
            return warningTextString;
        case "CRITICAL":
            return criticalTextString;
        default:
            throw new Error(
                "Could not determine urgency of alert when building",
            );
    }
}

function calculateActivationTimeInMs() {
    // Alert Activation is saved by date but ms are needed
}

function sortAlerts(alertArray) {
    // sorts alerts each time alerts are updated;
    alertArray.sort(sortForTime);
    alertArray.sort(sortForUrgency);

    return alertArray;
}

function sortForTime(a, b) {
    // used with the native toSorted() function
    return b.activationTime - a.activationTime;
}

function sortForUrgency(a, b) {
    // used with the native toSorted() function
    let urgencyValue1 = 0;
    let urgencyValue2 = 0;

    switch (a.urgency) {
        case "INFO":
            break;
        case "WARNING":
            urgencyValue1 = 1;
            break;
        case "CRITICAL":
            urgencyValue1 = 2;
            break;
        default:
            throw new Error(
                "could not get urgency value of alert when sorting",
            );
    }

    switch (b.urgency) {
        case "INFO":
            break;
        case "WARNING":
            urgencyValue2 = 1;
            break;
        case "CRITICAL":
            urgencyValue2 = 2;
            break;
        default:
            throw new Error(
                "could not get urgency value of alert when sorting",
            );
    }

    return urgencyValue2 - urgencyValue1;
}

function buildAlerts(sortedAlertArray) {
    for (let alert in sortedAlertArray) {
        const alertObject = sortedAlertArray[alert];
        createAlert(alertObject, alert);
    }
}

function createAlert(alertObject, alert) {
    // creates html elements and appends them dynamically
    const alertType = alertObject.alertType;
    const urgencyValue = alertObject.urgency;

    // first create icon element
    const newIconElement = createIcon(alertType, urgencyValue);

    // create alert element
    const newAlertElement = document.createElement("div");
    const newAlertElementId = "alertBox" + alert;
    newAlertElement.id = newAlertElementId;

    let classString = "alert-box";
    const stockString = "stock";
    const loanString = "loan";
    const inactivityString = "inactivity";

    switch (alertType) {
        case "stock":
            classString = classString.concat(" ", stockString);
            break;
        case "loan":
            classString = classString.concat(" ", loanString);
            break;
        case "inactivity":
            classString = classString.concat(" ", inactivityString);
            break;
        default:
            throw new Error("Could not determine type of alert when building");
    }

    const infoString = "info";
    const warningString = "warning";
    const criticalString = "critical";

    switch (urgencyValue) {
        case "INFO":
            classString = classString.concat(" ", infoString);
            break;
        case "WARNING":
            classString = classString.concat(" ", warningString);
            break;
        case "CRITICAL":
            classString = classString.concat(" ", criticalString);
            break;
        default:
            throw new Error(
                "Could not determine urgency of alert when building",
            );
    }

    newAlertElement.setAttribute("class", classString);

    // create label
    const newAlertLabel = document.createElement("p");
    const labelTextContent = alertObject.alertTextContent;

    newAlertLabel.setAttribute("class", "alert-label");
    newAlertLabel.textContent = labelTextContent;

    newAlertElement.appendChild(newAlertLabel);

    // append icon and alert to new or old alert rows
    const isNewAlert = alertObject.isNewAlert;

    if (isNewAlert === "true") {
        const newAlertsRow = document.getElementById("newAlertsRow");

        newAlertsRow.appendChild(newIconElement);
        newAlertsRow.appendChild(newAlertElement);
        return;
    }

    if (isNewAlert !== "true") {
        const oldAlertsRow = document.getElementById("oldAlertsRow");

        oldAlertsRow.appendChild(newIconElement);
        oldAlertsRow.appendChild(newAlertElement);
        return;
    }

    throw new Error("Could not determine if alert is new when building");
}

function createIcon(alertType, urgencyValue) {
    const newIconElement = document.createElement("div");
    const newImageElement = document.createElement("img");

    let classString = "alert-box-icon";

    const stockString = "stock-icon";
    const stockImageClassString = "stock-img";
    const stockImagePathString = "images/box-open-solid-full.svg";

    const loanString = "loan-icon";
    const loanImageClassString = "loan-img";
    const loanImagePathString = "images/address-book.svg";

    const inactivityString = "inactivity-icon";
    const inactivityImageClassString = "inactivity-img";
    const inactivityImagePathString = "images/activity.svg";

    switch (alertType) {
        case "stock":
            classString = classString.concat(" ", stockString);
            newImageElement.setAttribute("class", stockImageClassString);
            newImageElement.setAttribute("src", stockImagePathString);
            break;
        case "loan":
            classString = classString.concat(" ", loanString);
            newImageElement.setAttribute("class", loanImageClassString);
            newImageElement.setAttribute("src", loanImagePathString);
            break;
        case "inactivity":
            classString = classString.concat(" ", inactivityString);
            newImageElement.setAttribute("class", inactivityImageClassString);
            newImageElement.setAttribute("src", inactivityImagePathString);
            break;
        default:
            throw new Error("Could not determine type of alert when building");
    }

    const infoString = "info";
    const warningString = "warning";
    const criticalString = "critical";

    switch (urgencyValue) {
        case "INFO":
            classString = classString.concat(" ", infoString);
            break;
        case "WARNING":
            classString = classString.concat(" ", warningString);
            break;
        case "CRITICAL":
            classString = classString.concat(" ", criticalString);
            break;
        default:
            throw new Error(
                "Could not determine urgency of alert when building",
            );
    }

    newIconElement.setAttribute("class", classString);
    newIconElement.appendChild(newImageElement);

    return newIconElement;
}
