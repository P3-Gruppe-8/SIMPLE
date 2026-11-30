function toDateString(date) {
    const year = String(date.getFullYear()).padStart(4, "0");
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

export function setUpDatePicker(picker) {
    const dayUp = picker.querySelector(".date-up-day");
    const dayDown = picker.querySelector(".date-down-day");
    const weekUp = picker.querySelector(".date-up-week");
    const weekDown = picker.querySelector(".date-down-week");

    const input = picker.querySelector(".date-input");

    function setToday() {
        input.value = toDateString(new Date());
    }

    function changeDate(days) {
        // the time makes it local; a date alone would be read as UTC
        const date = input.value
            ? new Date(input.value + "T00:00")
            : new Date();
        date.setDate(date.getDate() + days);
        input.value = toDateString(date);
    }

    setToday();
    picker.closest("dialog")?.addEventListener("toggle", setToday);

    dayUp.addEventListener("click", () => changeDate(1));
    dayDown.addEventListener("click", () => changeDate(-1));
    weekUp.addEventListener("click", () => changeDate(7));
    weekDown.addEventListener("click", () => changeDate(-7));
}
