document.getElementById("logoutButton").addEventListener("click", logout);

async function loadWorkspace() {
    const result = await apiGet("/api/growthworker/workspace");
    if (result.success) {
        document.getElementById("workspaceName").textContent = result.data.name;
    } else {
        document.getElementById("workspaceStatus").textContent = result.message;
    }
}

loadWorkspace();
