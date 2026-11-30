const STAFF_ID_KEY = "adminStaffId";

export function saveAdminLogin(staffId) {
    try {
        sessionStorage.setItem(STAFF_ID_KEY, staffId);
    } catch (error) {
        console.error("Could not save the login", error);
    }
}

export function getAdminLogin() {
    try {
        return sessionStorage.getItem(STAFF_ID_KEY);
    } catch (error) {
        return null;
    }
}

export function clearAdminLogin() {
    try {
        sessionStorage.removeItem(STAFF_ID_KEY);
    } catch (error) {
        console.error("Could not clear the login", error);
    }
}
