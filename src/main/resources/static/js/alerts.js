// Alerts
import { getAlerts } from "./api.js";
import { hideById, show, showById, showView } from "./navigation.js";

let testCount = 0;

let currentAlertsArray = []; // the clients alert array

await updateAlerts(); // get alerts on startup

export async function showAlertView(alertView) {
    await updateAlerts();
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
    const hasNewAlerts = hasNewerAlerts();

    const hasOldAlerts = hasOlderAlerts();

    if (hasOldAlerts) {
        showById("oldAlertsRow");
    }

    if (!hasNewAlerts) {
        document.getElementById("oldAlertsRow").style.paddingTop = "0.8em";
        return;
    }
    document.getElementById("oldAlertsRow").style.paddingTop = "0em";

    showById("newAlertsHeader");
    showById("newAlertsRow");

    ageAlerts();

    if (!hasOldAlerts) {
        document.getElementById("newAlertsRow").style.paddingBottom = "0.8em";
        return;
    }
    document.getElementById("newAlertsRow").style.paddingBottom = "0em";

    showById("oldAlertsHeader");
}

function hasNewerAlerts() {
    /* 
    checks if new alerts exist and then shows them
    next time the alerts page is opened.
    */
    let hasNewAlerts = false;

    for (let alert in currentAlertsArray) {
        const isNewAlert = currentAlertsArray[alert].isNewAlert;

        if (isNewAlert) {
            hasNewAlerts = true;
            return hasNewAlerts;
        }
    }
    return hasNewAlerts;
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
    removeHtmlAlerts();

    let dummyAlertArray1 = [
        [
            {
                id: 1,
                urgency: "INFO",
                active: true,
                muted: false,
                minQuantity: 10,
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
        ],
    ];

    let dummyAlertArray2 = [
        [
            {
                id: 1,
                urgency: "INFO",
                active: true,
                muted: false,
                minQuantity: 10,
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
        ],
    ];

    let rawAlertArray = [];

    if (testCount === 2) {
        rawAlertArray = dummyAlertArray1;
    } else if (testCount === 3) {
        rawAlertArray = dummyAlertArray2;
    } else {
        rawAlertArray = await getActiveAlerts();
    }

    testCount++;

    const isEmptyArray = rawAlertArray.length === 0 ? true : false;

    if (isEmptyArray) {
        currentAlertsArray = rawAlertArray;
        hideById("alertButtonIcon");
        hideById("alertHeaderIcon");
        return;
    }

    showById("alertButtonIcon");
    showById("alertHeaderIcon");

    //const splitAlertArray = await getActiveAlerts();
    const preparedAlertArray = prepareAlertArray(rawAlertArray);

    currentAlertsArray = preparedAlertArray;
    buildHtmlAlerts(currentAlertsArray);
}

function removeHtmlAlerts() {
    // removes all html alertboxes in order to rebuild them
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
    let rawAlertArray = []; // an array of three arrays: stock, loan and inactivity

    try {
        let JSONResponse = await getAlerts();
        console.log(JSONResponse);
        rawAlertArray = JSON.parse(JSONResponse);
        console.log(rawAlertArray);
    } catch (error) {
        console.log(error);
        return;
    }

    return rawAlertArray;
}

function prepareAlertArray(rawAlertArray) {
    let newAlertArray = [];

    let splitAlertArray = getSplitAlertArray(rawAlertArray);

    console.log(splitAlertArray);

    addAlertType(splitAlertArray);

    // index 0 are stock alerts
    setStockAlertUrgency(splitAlertArray[0]);

    // flattens the split array
    newAlertArray = splitAlertArray.flat();

    console.log(newAlertArray);

    addIsNewAlertAttribute(newAlertArray);

    console.log(newAlertArray);

    addAlertTextContent(newAlertArray);
    sortAlerts(newAlertArray);

    return newAlertArray;
}

function getSplitAlertArray(rawAlertArray) {
    let splitAlertArray = [];
    let index = 0;

    for (let arrayLists in rawAlertArray) {
        const arrayList = rawAlertArray[arrayLists];
        splitAlertArray[index] = arrayList;

        index++;
    }
    return splitAlertArray;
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
    console.log(splitAlertArray);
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
            changeFromMinQuantity < infoValue ||
            changeFromMinQuantity > warningValue
        ) {
            alertArray[alert].urgency = "INFO";
            continue;
        }

        throw new Error("could not set stock alert urgency");
    }
}

function addIsNewAlertAttribute(alertArray) {
    for (let alert in alertArray) {
        alertArray[alert].isNewAlert = true;
    }
    console.log(currentAlertsArray);

    if (currentAlertsArray.length === 0) {
        // return if no alerts to compare
        return;
    }

    /**
     * Makes sure old alerts do not show as new
     */
    for (let alerts in alertArray) {
        // checks if the alert already exists and gets the index
        let alertIndex = -1;
        for (let i = 0; i < currentAlertsArray.length; i++) {
            alertIndex = currentAlertsArray
                .map((alert) => alert.id)
                .indexOf(alertArray[alerts].id, alertIndex + 1);

            if (alertIndex === -1) {
                // no alert with the same id
                break;
            }

            const newAlertType = alertArray[alerts].alertType;
            const currentAlertType = currentAlertsArray[alertIndex].alertType;

            // check if the alert type is the same
            const isSameAlertType =
                newAlertType === currentAlertType ? true : false;

            if (!isSameAlertType) {
                continue;
            }

            // alert already exists
            break;
        }
        console.log(alertIndex);

        if (alertIndex === -1) {
            // no alert with the same id
            continue;
        }

        const isNewAlert = currentAlertsArray[alertIndex].isNewAlert;

        if (!isNewAlert) {
            alertArray[alerts].isNewAlert = false;
            continue;
        }

        // alert is not made old if it is still new
    }
}

function addAlertTextContent(alertArray) {
    for (let alerts in alertArray) {
        const alert = alertArray[alerts];
        const alertType = alert.alertType;
        const urgency = alert.urgency;

        switch (alertType) {
            case "stock":
                const descriptorName = alert.descriptor.name;
                const descriptorQuantity =
                    " (" + alert.descriptor.quantity + ")";

                const stockUrgencyText = getStockAlertUrgencyText(urgency);
                const stockAlertTextContent = descriptorName.concat(
                    "",
                    stockUrgencyText,
                    "",
                    descriptorQuantity,
                );

                alert.textContent = stockAlertTextContent;
                break;
            case "loan":
                const loanableNameString =
                    alert.loanAgreement.loanable.descriptor.name +
                    " " +
                    alert.loanAgreement.loanable.unitNumber;
                const borrowerNameString = alert.loanAgreement.borrower;
                const borrowString = "loaned to";

                const loanUrgencyTextString = getLoanAlertUrgencyText(urgency);
                const timeTextString = getLoanAlertTimeText(alert);

                const loanAlertTextContent = loanableNameString.concat(
                    " ",
                    borrowString,
                    " ",
                    borrowerNameString,
                    " ",
                    loanUrgencyTextString,
                    " ",
                    timeTextString,
                );

                alert.textContent = loanAlertTextContent;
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

function getLoanAlertUrgencyText(urgency) {
    const infoTextString = "is due";
    const warningTextString = "was due";
    const criticalTextString = "was due";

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

function getLoanAlertTimeText(loanAlert) {
    let timeTextString = "";

    const isoAgreedReturnTime = loanAlert.loanAgreement.agreedReturnDate * 1000;
    const agreedReturnTime = new Date(isoAgreedReturnTime);

    const minute = 1000 * 60;
    const hour = minute * 60;
    const day = hour * 24;

    let currentDay1 = new Date();
    let currentDay2 = new Date();

    const currentDayEndTime = currentDay1.setHours(23, 59, 59, 99);
    const currentDayBeginningTime = new Date(currentDay2.setHours(0, 0, 0, 0));

    const returnDateIsAfterToday = agreedReturnTime > currentDayEndTime;

    if (returnDateIsAfterToday) {
        const startString = "in";
        const daysUntilReturnDate = Math.ceil(
            (agreedReturnTime - currentDayEndTime) / day,
        );

        const isSeveralDays = daysUntilReturnDate > 1;
        const dayString = isSeveralDays ? "days" : "tomorrow";

        if (isSeveralDays) {
            timeTextString = timeTextString.concat(
                " ",
                startString,
                " ",
                String(daysUntilReturnDate),
                " ",
                dayString,
            );
            return timeTextString;
        }

        timeTextString = timeTextString.concat(" ", dayString);
        return timeTextString;
    }

    const returnDateWasBeforeToday = agreedReturnTime < currentDayBeginningTime;

    if (returnDateWasBeforeToday) {
        const daysSinceReturnDate = Math.ceil(
            (-1 * (agreedReturnTime - currentDayBeginningTime)) / day,
        );

        const isSeveralDays = daysSinceReturnDate > 1;
        const dayString = isSeveralDays ? "days ago" : "yesterday";

        if (isSeveralDays) {
            timeTextString = timeTextString.concat(
                " ",
                String(daysSinceReturnDate),
                " ",
                dayString,
            );
            return timeTextString;
        }

        timeTextString = timeTextString.concat(" ", dayString);
        return timeTextString;
    }

    // return date is today
    const todayString = "today";

    timeTextString = timeTextString.concat(" ", todayString);
    return timeTextString;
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

function buildHtmlAlerts(currentAlertsArray) {
    for (let alert in currentAlertsArray) {
        createAlert(currentAlertsArray[alert], alert);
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
