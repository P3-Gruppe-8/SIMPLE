// Asks which office the tablet is in, the first time the kiosk is opened on it.
import { getOffices } from "./api.js";
import { getOfficeId, setOfficeId } from "./office.js";

const dialog = document.getElementById("office-dialog");
const officeSelect = document.getElementById("office-choice");

export async function askForOfficeIfMissing() {
    if (getOfficeId() !== null) {
        return;
    }

    // the tablet can't do anything without an office, so the dialog can't be cancelled
    dialog.addEventListener("cancel", (event) => event.preventDefault());
    dialog.querySelector("form").addEventListener("submit", () => {
        setOfficeId(officeSelect.value);
        window.location.reload(); // so everything loads again for the chosen office
    });
    dialog.showModal();

    try {
        const placeholder = new Option("Choose an office...", "", true, true);
        placeholder.disabled = true;
        officeSelect.replaceChildren(placeholder);
        for (const office of await getOffices()) {
            officeSelect.add(new Option(office.name, office.id));
        }
    } catch (error) {
        console.error(error);
        officeSelect.options[0].textContent = "Couldn't load offices";
    }
}
