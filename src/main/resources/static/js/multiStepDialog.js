import { show, hide } from "./navigation.js";

export function setUpMultiStepDialog(dialog) {
    // Declare variables
    const form = dialog.querySelector("form");
    const steps = [...form.querySelectorAll(".form-step")];
    const cancelButton = form.querySelector(".cancel-button");
    const backButton = form.querySelector(".back-button");
    const nextButton = form.querySelector(".next-button");
    const submitButton = form.querySelector(".submit-button");

    let current = 0;

    // Hide all steps only show current step
    function showStep(index) {
        current = index;

        // Hide and show forms
        steps.forEach((step, i) => {
            if (i === current) {
                show(step);
            } else {
                hide(step);
            }
        });

        const isFirst = current === 0;
        const isLast = current === steps.length - 1;

        // Hide and show appropriate buttons
        if (isFirst) {
            hide(backButton);
            show(cancelButton);
        } else {
            show(backButton);
            hide(cancelButton);
        }
        if (isLast) {
            hide(nextButton);
            show(submitButton);
        } else {
            show(nextButton);
            hide(submitButton);
        }
    }

    //Check if step is valid
    function validateStep(index) {
        const fields = steps[index].querySelectorAll("input, select, textarea");

        for (const field of fields) {
            if (!field.reportValidity()) {
                return false;
            }
        }
        return true;
    }

    // Go to next step if current step is valid
    nextButton.addEventListener("click", () => {
        if (!validateStep(current)) return;
        showStep(current + 1);
    });

    // Go to previous step
    backButton.addEventListener("click", () => {
        showStep(current - 1);
    });

    // On close go to first step
    dialog.addEventListener("close", () => {
        showStep(0);
    });

    // Go to first step when site is opened
    showStep(0);
}
