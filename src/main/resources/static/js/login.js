const form = document.getElementById("authForm");
const message = document.getElementById("authMessage");

form.addEventListener("submit", async event => {
    event.preventDefault();
    const button = form.querySelector("button");
    button.disabled = true;
    message.textContent = "";

    const result = await apiPost("/auth/login", {
        email: form.querySelector("#email").value,
        password: form.querySelector("#password").value
    });
    if (result.success) {
        location.assign("/workspaces.html");
        return;
    }
    message.textContent = result.message;
    button.disabled = false;
});
