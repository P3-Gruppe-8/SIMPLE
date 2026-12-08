export function setUpFilledList(element) {
    // Declare variables
    const list = element.querySelector(".search-result");
    if (!list) return;

    // Get list items (Change to actual data)
    const source = list.querySelector("li a");
    if (!source) return;

    // Split list items by semicolon
    const fields = source.textContent
        .split(";")
        .map((field) => field.trim().replace(/\s+/g, " "))
        .filter(Boolean);

    const container = document.createElement("div");
    container.className = "filled-fields";

    // Create list items as html elements
    fields.forEach((fieldName) => {
        const wrapper = document.createElement("div");
        wrapper.className = "filled-field";

        const label = document.createElement("span");
        label.textContent = fieldName;

        wrapper.append(label);
        container.append(wrapper);
    });

    // Insert new html
    list.replaceWith(container);
}
