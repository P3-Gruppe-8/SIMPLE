export function setUpFillableList(element, list) {
    
    if (!list) {
        //if no descriptor
        console.log("no list")
        return;
    }

    // Create html list elements
    const li = document.createElement("li");
    const a = document.createElement("a");
    li.append(a);

    // Split list by semi-colon and trim
    const fields = list
        .split(";")
        .map(field => field.trim().replace(/\s+/g, " "))
        .filter(Boolean)

    // Create html div element to later be filled
    const container = document.createElement("div");
    container.className = "fillable-fields";

    // Fill div element with titles and input fields
    fields.forEach((fieldName, index) => {
        const id = `fillable-field-${index}`;

        const wrapper = document.createElement("div");
        wrapper.className = "fillable-field";

        const label = document.createElement("label");
        label.htmlFor = id;
        label.textContent = (fieldName + ":");

        const input = document.createElement("input");
        input.type = "text";
        input.id = id;
        input.required = true;
        input.name = fieldName;
        input.dataset.field = fieldName;
        input.placeholder = `Enter ${fieldName.toLowerCase()}...`;

        wrapper.append(label, input);
        container.append(wrapper);

    });

    // Replace the previous fields, if they dont exits replace the placeholder <ul>
    const target =
        element.querySelector(".fillable-fields") ??
        element.querySelector(".search-result");

    target.replaceWith(container);
}