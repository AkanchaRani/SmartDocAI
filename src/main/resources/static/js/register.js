const form = document.getElementById("authForm");
const message = document.getElementById("authMessage");

form.addEventListener("submit", async event => {
    event.preventDefault();
    const password = form.querySelector("#password").value;
    if (password !== form.querySelector("#confirmPassword").value) {
        message.textContent = "Passwords do not match.";
        return;
    }

    const button = form.querySelector("button");
    button.disabled = true;
    message.textContent = "";
    const result = await apiPost("/users", {
        name: form.querySelector("#name").value,
        email: form.querySelector("#email").value,
        password
    });
    if (result.success) {
        location.assign("/login.html");
        return;
    }
    message.textContent = result.message;
    button.disabled = false;
});
