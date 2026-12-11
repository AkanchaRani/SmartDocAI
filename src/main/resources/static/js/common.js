let sessionRequest;

function requireLogin() {
    if (!sessionRequest) {
        sessionRequest = apiGet("/auth/session").then(result => {
            if (!result.success) return null;
            const name = document.getElementById("loggedInUserName");
            if (name) name.textContent = result.data.name;
            return result.data;
        });
    }
    return sessionRequest;
}

async function logout() {
    const result = await apiPost("/auth/logout");
    if (result.success) {
        location.assign("/login.html");
    } else {
        alert(result.message);
    }
}

async function apiRequest(path, method = "GET", body, signal) {
    try {
        const headers = {};
        if (method !== "GET") {
            const tokenResponse = await fetch("/auth/csrf", { cache: "no-store", signal });
            if (!tokenResponse.ok) throw new Error("Session check failed");
            const csrf = await tokenResponse.json();
            headers[csrf.headerName] = csrf.token;
        }
        if (body !== undefined) headers["Content-Type"] = "application/json";

        const response = await fetch(path, { method, headers, signal, body: JSON.stringify(body) });
        if (response.status === 401 && path !== "/auth/login") {
            location.assign("/login.html");
        }
        const result = await response.json().catch(() => null);
        return {
            success: response.ok && result?.success !== false,
            message: result?.message || result?.detail || (response.ok ? "" : "The request could not be completed."),
            data: result?.data
        };
    } catch {
        return { success: false, message: "Could not reach the server. Please try again." };
    }
}

const apiGet = path => apiRequest(path);
const apiPost = (path, body) => apiRequest(path, "POST", body);
const apiPut = (path, body) => apiRequest(path, "PUT", body);
const apiDelete = path => apiRequest(path, "DELETE");

function escapeHtml(value) {
    const element = document.createElement("span");
    element.textContent = value ?? "";
    return element.innerHTML;
}

function fillProjectDropdown(select, projects) {
    select.replaceChildren(new Option("-- Select Project --", ""));
    for (const project of projects) {
        select.add(new Option(project.projectName, project.id));
    }
}
