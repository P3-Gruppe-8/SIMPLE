// TODO: only let admins log in
import { checkStaff, getOffices } from "./api.js";
import { getOfficeId, setOfficeId } from "./office.js";
import { saveAdminLogin } from "./adminSession.js";
import { showToast } from "./toast.js";

const loginForm = document.getElementById("loginForm");
const officeSelect = document.getElementById("loginOffice");

async function loadOffices() {
    try {
        for (const office of await getOffices()) {
            officeSelect.add(new Option(office.name, office.id));
        }
    } catch (error) {
        showToast(error.message, true);
        return;
    }
    officeSelect.value = getOfficeId() ?? "";
}

loadOffices();

loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const username = loginForm.elements.staffId.value.trim();
    setOfficeId(officeSelect.value);
    try {
        await checkStaff(username);
    } catch (error) {
        showToast(error.message, true);
        loginForm.elements.staffId.value = "";
        return;
    }
    saveAdminLogin(username);
    window.location.replace("admin.html");
});
