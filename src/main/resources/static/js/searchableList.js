export function setUpSearchableList(element, list) {
    // Declare variables
    const input = element.querySelector(".input-list-search");
    const ul = element.querySelector(".search-result");

    ul.replaceChildren();
    input.value = "";

    // Create list of loanable descriptors
    for (const descriptor of list) {
        const li = document.createElement("li");
        li.dataset.id = descriptor.id;

        const a = document.createElement("a");
        a.href = "#";
        a.textContent = descriptor.name;

        li.append(a);
        ul.append(li);
    }

    // make sure event listeners are not created again
    if (element.dataset.searchableReady) return;
    element.dataset.searchableReady = "true";

    // On change of input in searchfield filter list items
    element.addEventListener("input", (e) => {
        const filter = input.value.toLowerCase();

        // Loop through all list items, and hide those who don't match the search query
        for (const li of ul.querySelectorAll("li")) {
            const matches = li.textContent.toLowerCase().includes(filter);
            li.style.display = matches ? "" : "none";
        }
    });

    // Make list items clickable
    ul.addEventListener("click", (e) => {
        input.dispatchEvent(new Event("input", { bubbles: true }));
        const li = e.target.closest("li");
        if (!li || !ul.contains(li)) return;

        e.preventDefault(); // Stop the <a href="#"> from jumping the page MAYBE DELETE IN FINAL

        // Clear previous selection
        clearSelection(ul);

        // Select new item
        li.classList.add("selected");
        li.setAttribute("aria-selected", "true");

        // Show choice in input field MAYBE REMOVE
        const value = li.textContent.trim();
        input.value = value;

        // Create event of selection
        element.dispatchEvent(
            new CustomEvent("itemsselected", {
                detail: { id: Number(li.dataset.id), value },
                bubbles: true,
            }),
        );
    });

    // Reset selected item on dialog close
    input.closest("dialog")?.addEventListener("toggle", () => {
        clearSelection(ul);
        input.value = "";
        for (const li of ul.querySelectorAll("li")) li.style.display = "";
    });
}

// Clear selection
function clearSelection(ul) {
    const selected = ul.querySelector(".selected");
    if (selected) {
        selected.classList.remove("selected");
        selected.removeAttribute("aria-selected");
    }
}
