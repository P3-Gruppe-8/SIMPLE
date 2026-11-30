export function setUpFilledList(element) {
    const list = element.querySelector(".search-result");
    if (!list) return;

    const source = list.querySelector("li a")
    if (!source) return;

    const fields = source.textContent
        .split(";")
        .map(field => field.trim().replace(/\s+/g, " "))
        .filter(Boolean)

    const container = document.createElement("div");
    container.className = "filled-fields";

    fields.forEach((fieldName) => {
        const wrapper = document.createElement("div");
        wrapper.className = "filled-field";

        const label = document.createElement("span");
        label.textContent = fieldName;

        wrapper.append(label);
        container.append(wrapper);

    });

    list.replaceWith(container);

}