// TODO: only let admins log in
import { checkStaff } from "./api.js";
import { saveAdminLogin } from "./adminSession.js";
import { showToast } from "./toast.js";

const loginForm = document.getElementById("loginForm");

loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const username = loginForm.elements.staffId.value.trim();
    try {
        await checkStaff(username);
    } catch (error) {
        showToast(error.message, true);
        loginForm.reset();
        return;
    }
    saveAdminLogin(username);
    window.location.replace("admin.html");
});
