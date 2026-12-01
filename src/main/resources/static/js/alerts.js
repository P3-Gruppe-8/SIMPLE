// Alerts
import { getAlerts } from "./api.js";
import { hideById, showById, showView } from "./navigation.js";

let showNewAlerts = false;

let date = new Date();
let time = date.getTime();

const dummyAlertArray = [
    {
        id: 1,
        urgency: "INFO",
        active: true,
        muted: false,
        minQuantity: 10,
        alertType: "stock",
        isNewAlert: true,
        descriptor: {
            id: 1,
            name: "Printer_Cartridge",
            is_loanable: false,
            quantity: 15,
            info_field: "info_fields",
            info_template: "info_templates",
            office_id: 1,
        },
    },
    {
        id: 3,
        urgency: "CRITICAL",
        active: true,
        muted: false,
        minQuantity: 10,
        alertType: "stock",
        isNewAlert: true,
        descriptor: {
            id: 3,
            name: "3D_Fillament",
            is_loanable: false,
            quantity: 0,
            info_field: "info_fields",
            info_template: "info_templates",
            office_id: 1,
        },
    },
    {
        id: 4,
        urgency: "WARNING",
        active: true,
        muted: false,
        minQuantity: 5,
        alertType: "stock",
        isNewAlert: true,
        descriptor: {
            id: 4,
            name: "Stapler_Refill",
            is_loanable: true,
            quantity: 3,
            info_field: "info_fields",
            info_template: "info_templates",
            office_id: 1,
        },
    },
    {
        id: 5,
        urgency: "INFO",
        active: true,
        muted: false,
        minQuantity: 20,
        alertType: "stock",
        isNewAlert: true,
        descriptor: {
            id: 5,
            name: "Whiteboard_Marker",
            is_loanable: false,
            quantity: 25,
            info_field: "info_fields",
            info_template: "info_templates",
            office_id: 1,
        },
    },
];

let currentAlertsArray = dummyAlertArray; // the clients alert array

updateAlerts();

export function showAlertView(alertView) {
    updateAlerts();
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
        document.getElementById("newAlertsRow").style.paddingBottom = "0.8em";
        showNewAlerts = false;
        return;
    }
    document.getElementById("newAlertsRow").style.paddingBottom = "0em";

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

        if (isNewAlert) {
            showNewAlerts = true;
            return;
        }
    }
    showNewAlerts = false;
}

function hasOlderAlerts() {
    let hasOldAlerts = false;

    for (let alert in currentAlertsArray) {
        const isNewAlert = currentAlertsArray[alert].isNewAlert;

        if (!isNewAlert) {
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

        if (isNewAlert === true) {
            currentAlertsArray[alert].isNewAlert = false;
        }
    }
}

export async function updateAlerts() {
    console.log("updating alerts");
    removeAlerts();

    const splitAlertArray = await getActiveAlerts();

    const preparedAlertArray = prepareAlertArray(splitAlertArray);

    updateCurrentAlertArray(preparedAlertArray);

    const sortedAlertArray = sortAlerts(currentAlertsArray);

    currentAlertsArray = sortedAlertArray;

    buildAlerts(sortedAlertArray);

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

async function updateCurrentAlertArray(alertArray) {
    /**
     * Checks and updates the current alert array
     * with the alert array from the server.
     */

    removeDeactivatedAlerts(alertArray);
    addNewAlerts(alertArray);
    console.log(currentAlertsArray);
}

function removeDeactivatedAlerts(alertArray) {
    // removing from current alert array
    for (let alert in currentAlertsArray) {
        const hasAlert = alertArray
            .map((alert) => alert.id)
            .includes(currentAlertsArray[alert].id);

        if (!hasAlert) {
            currentAlertsArray.splice(alert, 1);
        }
    }
}

function addNewAlerts(alertArray) {
    // adding to current alert array
    for (let alert in alertArray) {
        const hasAlert = currentAlertsArray
            .map((alert) => alert.id)
            .includes(alertArray[alert].id);

        if (!hasAlert) {
            currentAlertsArray.push(alertArray[alert]);
        }
    }
}

function hasAlertId() {}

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

    return splitAlertArray;
}

function prepareAlertArray(splitAlertArray) {
    let newAlertArray = [];
    addAlertType(splitAlertArray);

    // flattens the split array
    newAlertArray = splitAlertArray.flat();

    setStockAlertUrgency(newAlertArray);
    addIsNewAlert(newAlertArray);

    addAlertTextContent(newAlertArray);
    console.log(newAlertArray);

    return newAlertArray;
}

function addAlertType(splitAlertArray) {
    // array number determines the alert type
    const alertTypeArray = ["stock", "loan", "inactivity"];

    for (let array in splitAlertArray) {
        for (let alert in splitAlertArray[array]) {
            const subArray = splitAlertArray[array];
            subArray[alert].alertType = alertTypeArray[array];
        }
    }
}

function setStockAlertUrgency(alertArray) {
    /**
     * This function is used to modify stock alert urgency
     * in relation to the difference between current quantity
     * and minimum quantity of the descriptor.
     */

    // percentages from minQuantity
    const infoValue = 0;
    const warningValue = -100;
    const criticalValue = null;

    for (let alert in alertArray) {
        const minQuantity = alertArray[alert].minQuantity;
        const currentQuantity = alertArray[alert].descriptor.quantity;

        const changeFromMinQuantity = Math.ceil(
            ((currentQuantity - minQuantity) / minQuantity) * 100,
        ); // result in percent

        if (currentQuantity === 0) {
            alertArray[alert].urgency = "WARNING";
            continue;
        }

        if (
            changeFromMinQuantity <= infoValue ||
            changeFromMinQuantity > warningValue
        ) {
            alertArray[alert].urgency = "INFO";
            continue;
        }

        throw new Error("could not set stock alert urgency");
    }
}

function addIsNewAlert(alertArray) {
    for (let alert in alertArray) {
        alertArray[alert].isNewAlert = true;
    }
}

function addAlertTextContent(alertArray) {
    for (let alert in alertArray) {
        const alertType = alertArray[alert].alertType;
        const urgency = alertArray[alert].urgency;

        switch (alertType) {
            case "stock":
                const descriptorName = alertArray[alert].descriptor.name;
                const descriptorQuantity =
                    " (" + alertArray[alert].descriptor.quantity + ")";

                const urgencyText = getStockAlertUrgencyText(urgency);
                const stockAlertTextContent = descriptorName.concat(
                    "",
                    urgencyText,
                    "",
                    descriptorQuantity,
                );

                alertArray[alert].textContent = stockAlertTextContent;
                break;
            case "loan":
                break;
            case "inactivity":
                break;
            default:
                throw new Error(
                    "Could not determine type of alert when building",
                );
        }
    }
}

function getStockAlertUrgencyText(urgency) {
    const infoTextString = " quantity low";
    const warningTextString = " is out of stock";

    switch (urgency) {
        case "INFO":
            return infoTextString;
        case "WARNING":
            return warningTextString;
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
        createAlert(sortedAlertArray[alert], alert);
    }
}

function createAlert(alert, alertNumber) {
    // creates html elements and appends them dynamically
    const alertType = alert.alertType;
    const urgencyValue = alert.urgency;

    // first create icon element
    const newIconElement = createIcon(alertType, urgencyValue);

    // create alert element
    const newAlertElement = document.createElement("div");
    const newAlertElementId = "alertBox" + alertNumber;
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
    const labelTextContent = alert.textContent;

    newAlertLabel.setAttribute("class", "alert-label");
    newAlertLabel.textContent = labelTextContent;

    newAlertElement.appendChild(newAlertLabel);

    // append icon and alert to new or old alert rows
    const isNewAlert = alert.isNewAlert;

    if (isNewAlert === true) {
        const newAlertsRow = document.getElementById("newAlertsRow");

        newAlertsRow.appendChild(newIconElement);
        newAlertsRow.appendChild(newAlertElement);
        return;
    }

    if (isNewAlert !== true) {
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
