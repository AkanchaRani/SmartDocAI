const root = "/api/growthworker/businesses";
const el = id => document.getElementById(id);
const nav = document.querySelector("nav");
const tabs = {
    worker: ["Worker", "कार्यकर्ता"],
    overview: ["Overview", "सारांश"],
    customers: ["Customers", "ग्राहक"],
    products: ["Catalogue", "सामान"],
    transactions: ["Transactions", "बिक्री"],
    opportunities: ["Opportunities", "वापसी के अवसर"],
    goal: ["Goal", "लक्ष्य"],
    reports: ["Reports & Analytics", "रिपोर्ट और विश्लेषण"],
    policies: ["Store policies", "दुकान के नियम"]
};
const reasons = {
    NO_PURCHASE_HISTORY: ["No purchase history", "खरीद का रिकॉर्ड नहीं है"],
    CONTACT_NOT_AUTHORIZED: ["No permission to contact", "संपर्क की अनुमति नहीं है"],
    CONSENT_WITHOUT_CHANNEL: ["Permission recorded but no channel", "अनुमति है पर संपर्क का माध्यम नहीं है"],
    NO_CONTACT_CHANNEL: ["No channel selected", "संपर्क का माध्यम नहीं चुना"],
    IN_STORE_ONLY: ["In-store only", "केवल दुकान में"],
    ENQUIRY_WITHOUT_PRODUCT: ["Clarify which item", "सामान की जानकारी चाहिए"],
    STALE_ENQUIRY: ["Question over 30 days old", "सवाल 30 दिन से पुराना है"],
    PRODUCT_MISSING: ["Missing catalogue item", "सामान सूची में नहीं है"],
    MISSING_DETAILS: ["Missing stock or price", "स्टॉक या कीमत उपलब्ध नहीं"],
    CONTRADICTORY_DETAILS: ["Check catalogue details", "सामान की जानकारी जाँचें"],
    OUT_OF_STOCK: ["Out of stock", "स्टॉक खत्म"],
    STALE_STOCK: ["Stock check over 7 days old", "स्टॉक की जाँच 7 दिन से पुरानी है"],
    TARGET_MET: ["Target met", "लक्ष्य पूरा हुआ"],
    TARGET_NOT_MET: ["Target missed", "लक्ष्य पूरा नहीं हुआ"],
    NOT_STARTED: ["Upcoming", "जल्द शुरू होगा"],
    IN_PROGRESS: ["In progress", "जारी है"],
    INSUFFICIENT_DATA: ["Insufficient history", "रिकॉर्ड कम है"],
    ACTIVE: ["Active", "सक्रिय"],
    INACTIVE: ["Inactive", "निष्क्रिय"],
    GRANTED: ["Allowed", "अनुमति है"],
    DECLINED: ["Declined", "मना किया"],
    UNKNOWN: ["Unknown", "अज्ञात"],
    NONE: ["None", "कोई नहीं"],
    WHATSAPP: ["WhatsApp", "व्हाट्सऐप"],
    PHONE: ["Phone", "फ़ोन"],
    IN_STORE: ["In store", "दुकान में"]
};
let hindi = false;
let current = "overview";
const tabIcons = {reports:"▥",worker:"✦", overview:"▦", customers:"◎", products:"▤", transactions:"≡", opportunities:"◈", goal:"⊙", policies:"▧"};
let shops = [];
let state;
let busy = false;
let saveRecord;
const t = (en, hi) => hindi ? hi : en;
const label = key => reasons[key] ? t(...reasons[key]) : esc(key ?? "");
const esc = value => escapeHtml(value).replaceAll('"', "&quot;").replaceAll("'", "&#39;");
const money = value => new Intl.NumberFormat(hindi ? "hi-IN" : "en-IN", {
    style: "currency", currency: "INR", minimumFractionDigits: 0, maximumFractionDigits: 2
}).format(value);
const date = value => value ? new Date(value + "T00:00:00").toLocaleDateString(hindi ? "hi-IN" : "en-IN",
    {day: "numeric", month: "short", year: "numeric"}) : "—";
const percent = value => value == null ? "—" : value + "%";
const action = (key, text, id = "", primary = false) =>
    `<button type="button" class="${primary ? "primary" : ""}" data-action="${key}" data-id="${id}">${text}</button>`;
const pill = (text, warn = false) => `<span class="pill${warn ? " warn" : ""}">${text}</span>`;
const profile = () => state.overview.profile;
const shopUrl = () => root + "/" + profile().id;
const inactive = () => state.customers.filter(row => row.activity === "INACTIVE")
    .sort((a, b) => b.daysSincePurchase - a.daysSincePurchase);
const customerName = id => esc(state.customers.find(row => row.customer.id === id)?.customer.details.alias);
const productName = id => esc(state.products.find(product => product.id === id)?.details.name);

function notice(message = "", error = false) {
    el("notice").classList.toggle("error-state", error);
    el("message").textContent = message;
    el("notice").hidden = !message;
}

async function requestData(path, method = "GET", body) {
    const result = await apiRequest(path, method, body, AbortSignal.timeout(15000));
    if (!result.success || result.data == null) {
        throw new Error(result.message || t("Check your connection and refresh.", "कनेक्शन जाँचें और फिर लोड करें।"));
    }
    return result.data;
}

async function refresh(id, success = "") {
    busy = true;
    notice(t("Loading store records…", "रिकॉर्ड लोड हो रहे हैं…"));
    el("shops").disabled = true;
    el("page").setAttribute("aria-busy","true");
    try {
        const profiles = await requestData(root);
        const selected = profiles.find(shop => shop.id === id) || profiles[0];
        const next = selected ? await requestData(root + "/" + selected.id + "/snapshot") : null;
        shops = profiles;
        state = next;
        render();
        notice(success);
    } catch (error) {
        if (state) el("shops").value = profile().id;
        else el("page").textContent = t("Store data unavailable.", "दुकान का रिकॉर्ड उपलब्ध नहीं है।");
        notice([success, error.message, t("Displayed data may be outdated.", "दिखाया गया रिकॉर्ड पुराना हो सकता है।")].join(" "), true);
    } finally {
        busy = false;
        el("shops").disabled = false;
        el("page").setAttribute("aria-busy","false");
    }
}

function render() {
    document.documentElement.lang = hindi ? "hi" : "en";
    el("language").textContent = t("हिन्दी", "English");
    el("language").lang = hindi ? "en" : "hi";
    el("logout").textContent = t("Sign out", "लॉग आउट");
    el("switch").textContent = t("Switch workspace", "वर्कस्पेस बदलें");
    el("retry").textContent = t("Refresh", "फिर लोड करें");
    el("storeLabel").textContent = t("YOUR STORE", "आपकी दुकान");
    el("workspaceIntro").textContent = t("Manage your store and review growth opportunities.", "अपनी दुकान और विकास के अवसर देखें।");
    el("demo").textContent = t("Synthetic store records · No messages sent", "काल्पनिक रिकॉर्ड · संदेश नहीं भेजे जाते");
    el("shops").replaceChildren(...shops.map(shop => new Option(shop.name, shop.id)));
    el("shops").hidden = nav.hidden = !state;
    el("actions").innerHTML = action("newShop", t("Add store", "दुकान जोड़ें"));
    if (!state) {
        el("date").textContent = "";
        el("page").innerHTML = `<article class="card hero">
            <h1>${t("Explore a neighbourhood grocery store", "किराना दुकान का उदाहरण देखें")}</h1>
            <p>${t("Load a sample to see which shoppers returned, which items are available and who has stopped buying.",
            "जानें कौन से ग्राहक लौटे, कौन सा सामान उपलब्ध है और किसने खरीदारी बंद कर दी।")}</p>
            ${action("sample", t("Load sample store", "उदाहरण लोड करें"))}</article><div class="onboarding-grid"><article class="card"><h2>${t("Try the sample","नमूना आजमाएं")}</h2><p>${t("Explore fictional customers, purchases and a configured repeat-purchase goal.","काल्पनिक ग्राहक, खरीद और लक्ष्य देखें।")}</p></article><article class="card"><h2>${t("Create your own synthetic store","अपनी काल्पनिक दुकान बनाएं")}</h2><p>${t("Add a catalogue, customers and receipts. Configure a goal when ready.","सामान, ग्राहक और रसीदें जोड़ें। तैयार होने पर लक्ष्य तय करें।")}</p>${action("newShop",t("Add store","दुकान जोड़ें"))}</article></div>`;
        return;
    }
    el("shops").value = profile().id;
    el("date").textContent = profile().locality + " · " + t("Records through ", "रिकॉर्ड की तारीख ") + date(profile().dataAsOf);
    el("actions").innerHTML += action("sample", t("Load sample", "नमूना लोड करें")) + action("editShop", t("Store details", "दुकान की जानकारी")) + action("refresh", t("Refresh", "फिर लोड करें"));
    nav.innerHTML = Object.entries(tabs).map(([key, names]) => action(key, `<span class="nav-icon" aria-hidden="true">${tabIcons[key]}</span><span>${t(...names)}</span>`)).join("");
    nav.querySelector('[data-action="' + current + '"]').setAttribute("aria-current", "page");
    const views = {overview, customers, products, transactions, opportunities, goal, policies, worker: workerView, reports: reportView};
    el("page").innerHTML = views[current]();
    if (current === "worker") loadWorker();
    if (current === "overview" || current === "reports") loadReport();
}

function heading(button = "") {
    return `<div class="row heading"><h1>${t(...tabs[current])}</h1>${button}</div>`;
}

function table(headers, rows) {
    if (!rows.length) return `<p class="card empty-card">${t("No records yet.", "अभी कोई रिकॉर्ड नहीं है।")}</p>`;
    return `<div class="tablebox" tabindex="0"><table><thead><tr>${headers.map(h => `<th>${h}</th>`).join("")}</tr></thead>
        <tbody>${rows.map(cells => "<tr>" + cells.map(cell => "<td>" + cell + "</td>").join("") + "</tr>").join("")}</tbody></table></div>`;
}

function goalCard() {
    const {goal, metrics} = state.overview;
    if (!goal) return `<article class="card hero"><h2>${t("Track repeat purchases", "दोबारा खरीद का हिसाब रखें")}</h2>
        ${action("editGoal", t("Set goal", "लक्ष्य सेट करें"))}</article>`;
    const {measurement, baseline, status} = metrics;
    const counts = rate => rate.eligible ? ` (${rate.repeated}/${rate.eligible})` : "";
    return `<article class="card hero">
        <div class="row"><h2>${t("Repeat purchase rate", "दोबारा खरीद दर")}</h2>${pill(label(status), status !== "TARGET_MET")}</div>
        <p>${date(goal.startsOn)} – ${date(goal.endsOn)}</p>
        <div class="row"><strong>${percent(measurement.percent)}</strong><span>${t("Target", "लक्ष्य")} ${percent(goal.targetPercent)}</span></div>
        ${measurement.percent == null ? "" : `<progress aria-label="Repeat purchase rate" max="100" value="${measurement.percent}"></progress>`}
        <p>${measurement.eligible ? t(`${measurement.repeated} of ${measurement.eligible} previous buyers returned.`,
            `${measurement.eligible} पुराने ग्राहकों में से ${measurement.repeated} लौटे।`) : t("No measured group yet.", "मापने के लिए ग्राहक उपलब्ध नहीं हैं।")}</p>
        <div class="comparison-chart" aria-label="${t("Repeat purchase comparison", "दोबारा खरीद की तुलना")}">
            ${[[t("Baseline","आधार दर"), baseline.percent],[t("Current","वर्तमान"),measurement.percent],[t("Target","लक्ष्य"),goal.targetPercent]].map(([name,value]) =>
                `<div class="chart-row"><span>${name}</span><div class="chart-track"><i style="width:${Number.isFinite(Number(value)) && value!=null ? Math.min(100,Math.max(0,Number(value))) : 0}%"></i></div><b>${percent(value)}</b></div>`).join("")}
        </div>
        <p>${t("Baseline", "पिछली दर")} · ${date(baseline.startsOn)} – ${date(baseline.endsOn)}<br>
        ${percent(baseline.percent)}${counts(baseline)}</p>
        ${action("editGoal", t("Edit goal", "लक्ष्य बदलें"))}
    </article>`;
}

function overview() {
    const summary = state.overview;
    const receiptCents=state.transactions.reduce((total,receipt)=>total+Math.round(Number(receipt.total)*100),0);
    const receiptCount=state.transactions.length;
    const cards = [["customers", summary.customers], ["transactions", summary.transactions],
        ["products", summary.products], ["opportunities", summary.inactiveCustomers]];
    const rows = inactive().slice(0, 4).map(row => `<div class="line row">
        <div><b>${esc(row.customer.details.alias)}</b><p>${lastVisit(row)}</p></div>
        ${action("review", t("Review", "देखें"), row.customer.id)}</div>`).join("");
    return heading() + `<article class="worker-banner"><div><small>${t("AUTONOMOUS AI WORKER","स्वायत्त एआई कार्यकर्ता")}</small><h2>${t("Work toward your repeat-purchase goal","दोबारा खरीद के लक्ष्य पर काम करें")}</h2><p>${t("Review eligible customers, plan a follow-up and approve a simulated action.","पात्र ग्राहक देखें, संपर्क की योजना बनाएं और सिमुलेशन स्वीकृत करें।")}</p></div>${action("worker", t("Open AI Worker","एआई कार्यकर्ता खोलें"), "", true)}</article><div class="stats">${cards.map(([tab, count]) => `<button type="button" class="card metric-card" data-action="${tab}"><span class="metric-icon" aria-hidden="true">${tabIcons[tab]}</span><span>
        ${tab === "opportunities" ? label("INACTIVE") : t(...tabs[tab])}</span><b>${count}</b></button>`).join("")}</div>
        <div class="sales-summary"><div><span>${t("Recorded sales","दर्ज बिक्री")}</span><b>${money(receiptCents/100)}</b><small>${t("All recorded receipts","सभी दर्ज रसीदें")}</small></div><div><span>${t("Average receipt","औसत रसीद")}</span><b>${receiptCount ? money(receiptCents/100/receiptCount) : "—"}</b><small>${t("Sales divided by receipt count","बिक्री ÷ रसीदें")}</small></div><div><span>${t("Out of stock","स्टॉक खत्म")}</span><b>${state.products.filter(product=>Number(product.details.unitsInStock)===0).length}</b><small>${t("Catalogue items","कैटलॉग के सामान")}</small></div></div>
        <div class="grid">${goalCard()}<article class="card">
        <div class="row"><h2>${t("Away the longest", "सबसे लंबे समय से अनुपस्थित")}</h2>${action("opportunities", t("See all", "सभी देखें"))}</div>
        ${rows || t("No inactive customers.", "कोई निष्क्रिय ग्राहक नहीं है।")}</article></div>` + analyticsPanel(true);
}

function lastVisit(row) {
    return row.daysSincePurchase == null ? label(row.activity) :
        t(row.daysSincePurchase + " days since purchase", "खरीद के बाद " + row.daysSincePurchase + " दिन");
}

function customers() {
    return heading(action("customer", t("Add customer", "ग्राहक जोड़ें"), "", true)) +
        table([t("Name", "नाम"), t("Preference", "माध्यम"), t("Consent", "अनुमति"), t("Last purchase", "अंतिम खरीद"), ""],
            state.customers.map(row => {
                const {id, details} = row.customer;
                return [esc(details.alias), label(details.channel), label(details.consent),
                    date(row.lastPurchaseOn) + "<br>" + pill(label(row.activity), row.activity !== "ACTIVE"),
                    action("review", t("Details", "विवरण"), id) + " " + action("customer", t("Edit", "बदलें"), id)];
            }));
}

function products() {
    return heading(action("product", t("Add item", "सामान जोड़ें"), "", true)) +
        table([t("Item", "सामान"), t("Price", "कीमत"), t("Stock", "स्टॉक"), t("Checked", "जाँच"), ""],
            state.products.map(({id, details: item}) => {
                const stale = Date.parse(profile().dataAsOf) - Date.parse(item.observedOn) > 7 * 86400000;
                return [esc(item.name) + "<p>" + esc(item.sku) + "</p>", money(item.price),
                    item.unitsInStock || pill(label("OUT_OF_STOCK"), true),
                    date(item.observedOn) + (stale ? "<br>" + pill(label("STALE_STOCK"), true) : ""),
                    action("product", t("Edit", "बदलें"), id)];
            }));
}

function transactions() {
    return heading(action("receipt", t("Record purchase", "बिक्री दर्ज करें"), "", true)) +
        table([t("Receipt", "रसीद"), t("Date", "तारीख"), t("Customer", "ग्राहक"), t("Items", "सामान"), t("Total", "कुल")],
            state.transactions.map(row => [esc(row.receipt), date(row.purchasedOn), esc(row.customerAlias),
                row.lines.map(line => `${esc(line.productName)} · ${line.quantity} × ${money(line.unitPrice)}`).join("<br>"),
                money(row.total)]));
}

function opportunities() {
    const rows = inactive();
    const days = state.overview.goal?.inactivityDays ?? 30;
    return heading(action("editGoal", t("Change period", "अवधि बदलें"))) +
        `<p>${t(`At least ${days} days since the last purchase. Review permissions and stock before any follow-up.`,
            `पिछली खरीद को कम से कम ${days} दिन हुए हैं। संपर्क की अनुमति और स्टॉक जाँचें।`)}</p>
        <div class="grid">${rows.map(row => `<article class="card">
            <h2>${esc(row.customer.details.alias)}</h2><p>${lastVisit(row)} · ${label(row.customer.details.channel)}</p>
            ${evidence(row)}${action("review", t("Review history", "रिकॉर्ड देखें"), row.customer.id)}</article>`).join("")
            || t("No inactive customers.", "कोई निष्क्रिय ग्राहक नहीं है।")}</div>`;
}

function evidence(row) {
    const matches = row.products.map(item => esc(item.details.name) + " · " + money(item.details.price));
    return (matches.length ? `<p><b>${t("Available items", "उपलब्ध सामान")}</b><br>${matches.join("<br>")}</p>` : "") +
        `<div class="tools">${row.issues.map(issue => pill(label(issue), true)).join("")}</div>`;
}

function goal() {
    return heading() + `<div class="grid">${goalCard()}<article class="card">
        <h2>${t("How the goal works", "लक्ष्य का हिसाब")}</h2>
        <p>${t("Of the customers who bought in the 30 days before the period, how many bought again during it? Each person counts once.",
            "अवधि से पहले के 30 दिनों में खरीदने वाले कितने ग्राहक फिर लौटे? हर ग्राहक एक बार गिना जाता है।")}</p>
        <p>${t("Success requires a completed period, a rate above the previous period and a rate at or above the target.",
            "सफलता के लिए अवधि पूरी हो, दर पिछली अवधि से अधिक हो और लक्ष्य तक पहुँचे।")}</p>
        <p>${t("Inactive after", "निष्क्रिय होने की अवधि")} · ${state.overview.goal?.inactivityDays ?? 30} ${t("days", "दिन")}</p>
        </article></div>`;
}

function policies() {
    return heading(action("policy", t("Add policy", "नियम जोड़ें"), "", true)) +
        `<div class="stack">${state.policies.map(policy => `<details class="card"><summary>${esc(policy.title)}</summary>
        <p>${date(policy.recordedOn)} · ${policy.sourceDocumentId ? "SmartDocAI #" + policy.sourceDocumentId : t("Store entry", "दुकान की प्रविष्टि")}</p>
        <p class="policy">${esc(policy.text)}</p></details>`).join("") || t("No policies yet.", "अभी कोई नियम नहीं है।")}</div>`;
}

function field(name, title, value = "", type = "text", attrs = "") {
    return `<label>${title}<input name="${name}" value="${esc(value)}" type="${type}" required ${attrs}></label>`;
}

function select(name, title, options, selected) {
    return `<label>${title}<select name="${name}">${options.map(([id, text]) =>
        `<option value="${id}" ${String(id) === String(selected) ? "selected" : ""}>${text}</option>`).join("")}</select></label>`;
}

function choices(name, title, values, selected) {
    return select(name, title, values.map(value => [value, label(value)]), selected);
}

function area(name, title, max = 500, required = true) {
    return `<label>${title}<textarea name="${name}" maxlength="${max}" ${required ? "required" : ""}></textarea></label>`;
}

function recordDate(name, title, value = profile().dataAsOf) {
    return field(name, title, value, "date", `min="2000-01-01" max="${profile().dataAsOf}"`);
}

function show(title, content, callback, hint = "") {
    el("formTitle").textContent = title;
    el("hint").textContent = hint;
    el("fields").innerHTML = content;
    el("error").textContent = "";
    el("save").hidden = !callback;
    el("save").textContent = t("Save", "सहेजें");
    saveRecord = callback;
    if (!el("editor").open) el("editor").showModal();
}

function editStore(create) {
    const shop = create ? {} : profile();
    show(t("Store details", "दुकान की जानकारी"),
        field("name", t("Store name", "दुकान का नाम"), shop.name, "text", "maxlength=100") +
        field("locality", t("Locality", "इलाका"), shop.locality, "text", "maxlength=100") +
        field("dataAsOf", t("Records through", "रिकॉर्ड की तारीख"), shop.dataAsOf || new Date().toLocaleDateString("sv-SE"), "date",
            `min="${shop.dataAsOf || "2000-01-01"}" max="${new Date().toLocaleDateString("sv-SE")}"`),
        values => requestData(create ? root : shopUrl(), create ? "POST" : "PUT", values),
        t("Synthetic data only. The record date sets the clock for inactivity and stock checks.",
            "केवल काल्पनिक रिकॉर्ड। इसी तारीख से निष्क्रियता और स्टॉक की गणना होगी।"));
}

function editGoal() {
    const goal = state.overview.goal;
    show(t("Repeat purchase goal", "दोबारा खरीद का लक्ष्य"),
        field("startsOn", t("Start date", "शुरू"), goal?.startsOn, "date", "min=2000-01-01 max=2100-12-31") +
        field("endsOn", t("End date", "अंत"), goal?.endsOn, "date", "min=2000-01-01 max=2100-12-31") +
        field("targetPercent", t("Target (%)", "लक्ष्य (%)"), goal?.targetPercent, "number", "min=.01 max=100 step=.01") +
        field("inactivityDays", t("Inactive after (days)", "निष्क्रियता (दिन)"), goal?.inactivityDays ?? 30, "number", "min=1 max=365"),
        values => requestData(shopUrl() + "/goal", "PUT", values),
        t("Choose 1 to 366 days. The baseline uses the previous period of equal length.",
            "1 से 366 दिन चुनें। पिछली उतनी ही अवधि से तुलना होगी।"));
}

function editCustomer(id) {
    const details = state.customers.find(row => row.customer.id === id)?.customer.details;
    show(t("Customer", "ग्राहक"),
        field("alias", t("Synthetic name", "काल्पनिक नाम"), details?.alias, "text", "maxlength=100") +
        choices("channel", t("Preferred channel", "संपर्क माध्यम"), ["NONE", "IN_STORE", "PHONE", "WHATSAPP"], details?.channel) +
        choices("consent", t("Contact permission", "संपर्क अनुमति"), ["UNKNOWN", "GRANTED", "DECLINED"], details?.consent),
        values => requestData(shopUrl() + "/customers" + (id ? "/" + id : ""), id ? "PUT" : "POST", values));
}

function editProduct(id) {
    const item = state.products.find(row => row.id === id)?.details;
    show(t("Catalogue item", "सामान"),
        field("sku", t("Item code", "कोड"), item?.sku, "text", "maxlength=45") +
        field("name", t("Name and pack size", "नाम और आकार"), item?.name, "text", "maxlength=120") +
        field("price", t("Price (₹)", "कीमत (₹)"), item?.price, "number", "min=.01 step=.01 max=999999999.99") +
        field("unitsInStock", t("Units in stock", "उपलब्ध मात्रा"), item?.unitsInStock, "number", "min=0 max=1000000") +
        recordDate("observedOn", t("Stock and price checked on", "स्टॉक और कीमत जाँचने की तारीख"), item?.observedOn),
        values => requestData(shopUrl() + "/products" + (id ? "/" + id : ""), id ? "PUT" : "POST", values));
}

function catalogueOptions() {
    return state.products.map(item => [item.id, esc(item.details.name) + " · " + esc(item.details.sku)]);
}

function receiptLine() {
    const line = document.createElement("fieldset");
    line.innerHTML = select("productId", t("Item", "सामान"), catalogueOptions()) +
        field("quantity", t("Quantity", "मात्रा"), 1, "number", "min=1 max=1000") +
        field("unitPrice", t("Price paid per unit (₹)", "एक की कीमत (₹)"), "", "number", "min=.01 step=.01 max=999999999.99") +
        action("removeLine", t("Remove line", "हटाएँ"));
    el("lines").append(line);
}

function receipt() {
    if (!state.products.length || !state.customers.length) {
        notice(t("Add a customer and a catalogue item first.", "पहले ग्राहक और सामान जोड़ें।"));
        return;
    }
    show(t("Record purchase", "बिक्री दर्ज करें"),
        field("receipt", t("Unique receipt number", "रसीद नंबर"), "", "text", "maxlength=60") +
        select("customerId", t("Customer", "ग्राहक"), state.customers.map(row =>
            [row.customer.id, esc(row.customer.details.alias) + " #" + row.customer.id])) +
        recordDate("purchasedOn", t("Purchase date", "तारीख")) +
        '<div id="lines"></div>' + action("addLine", t("Add another item", "और सामान जोड़ें")),
        ({receipt, customerId, purchasedOn}) => {
            const lines = Array.from(el("lines").children, line => ({
                productId: line.querySelector("select").value,
                quantity: line.querySelector('[name="quantity"]').value,
                unitPrice: line.querySelector('[name="unitPrice"]').value
            }));
            return requestData(shopUrl() + "/transactions", "POST", {receipt, customerId, purchasedOn, lines});
        }, t("Enter the historical price. Record current stock separately in Catalogue.",
            "बिक्री के समय की कीमत भरें। वर्तमान स्टॉक सामान की सूची में दर्ज करें।"));
    receiptLine();
}

function review(id) {
    const row = state.customers.find(row => row.customer.id === id);
    const details = row.customer.details;
    const questions = state.enquiries.filter(item => item.details.customerId === id).map(({id, details: item}) =>
        `<div class="line"><p>${date(item.recordedOn)} · ${productName(item.productId)}</p>${esc(item.question)}
            ${item.status === "OPEN" ? action("resolve", t("Resolve", "हल हुआ"), id) : pill(t("Resolved", "हल हुआ"))}</div>`);
    const notes = state.interactions.filter(item => item.details.customerId === id).map(({details: item}) =>
        `<div class="line"><p>${date(item.recordedOn)} · ${label(item.channel)}</p>${esc(item.note)}</div>`);
    const receipts = state.transactions.filter(item => item.customerId === id).map(item =>
        `<div class="line"><p>${date(item.purchasedOn)} · ${esc(item.receipt)} · ${money(item.total)}</p>
            ${item.lines.map(line => esc(line.productName) + " × " + line.quantity).join(", ")}</div>`);
    show(details.alias + " #" + id, `<div class="stack"><p>${lastVisit(row)} · ${label(details.channel)} · ${label(details.consent)}</p>
        ${evidence(row)}<div class="tools">${action("customer", t("Edit preferences", "पसंद बदलें"), id)}
        ${action("question", t("Add enquiry", "सवाल जोड़ें"), id)}
        ${action("note", t("Log interaction", "बातचीत दर्ज करें"), id)}</div>
        <h3>${t("Enquiries", "सवाल")}</h3>${questions.join("") || "—"}
        <h3>${t("Interactions", "बातचीत")}</h3>${notes.join("") || "—"}
        <h3>${t("Purchases", "खरीद")}</h3>${receipts.join("") || "—"}</div>`);
}

function recordContact(id, question) {
    const fields = question ? select("productId", t("Item", "सामान"), [["", t("Unspecified", "अज्ञात")], ...catalogueOptions()]) +
        area("question", t("Question", "सवाल")) :
        choices("channel", t("Channel", "माध्यम"), ["IN_STORE", "PHONE", "WHATSAPP"]) + area("note", t("Note", "विवरण"));
    show(question ? t("Add enquiry", "सवाल जोड़ें") : t("Log interaction", "बातचीत दर्ज करें"),
        recordDate("recordedOn", t("Date", "तारीख")) + fields,
        values => {
            if (question) {
                values.status = "OPEN";
                values.productId = values.productId || null;
            }
            return requestData(shopUrl() + (question ? "/enquiries" : "/interactions"), "POST", {customerId: id, ...values});
        }, t("Use fictional examples only. No messages are sent.", "केवल काल्पनिक जानकारी भरें। कोई संदेश नहीं भेजा जाएगा।"));
}

function addPolicy() {
    show(t("Add policy", "नियम जोड़ें"),
        field("title", t("Title", "शीर्षक"), "", "text", "maxlength=120") +
        area("text", t("Policy text", "नियम का विवरण"), 12000, false) +
        `<label>${t("Or copy your SmartDocAI project by ID", "या अपने SmartDocAI प्रोजेक्ट की आईडी डालें")}
        <input type="number" name="smartDocProjectId" min="1"></label>`,
        values => {
            if (!!values.text.trim() === !!values.smartDocProjectId) {
                throw new Error(t("Choose one source.", "एक स्रोत चुनें।"));
            }
            values.smartDocProjectId ||= null;
            return requestData(shopUrl() + "/policies", "POST", values);
        }, t("Copy only a relevant synthetic policy. The latest generated document will be copied in full.",
            "केवल प्रासंगिक काल्पनिक नियम चुनें। पूरा नवीनतम दस्तावेज़ कॉपी होगा।"));
}

async function submit(callback, selectShop = false) {
    if (busy) return;
    busy = true;
    el("save").disabled = true;
    el("save").textContent = t("Saving…", "सहेजा जा रहा है…");
    el("error").textContent = "";
    try {
        const saved = await callback();
        el("editor").close();
        if (selectShop) current = "overview";
        await refresh(selectShop ? saved.id : profile().id, t("Saved.", "सहेज लिया।"));
    } catch (error) {
        const message = error.message + t(" Refresh before retrying.", " फिर से प्रयास करने से पहले रिकॉर्ड जाँचें।");
        if (el("editor").open) el("error").textContent = message;
        else notice(message, true);
    } finally {
        busy = false;
        el("save").disabled = false;
        el("save").textContent = t("Save", "सहेजें");
    }
}

el("form").onsubmit = event => {
    event.preventDefault();
    if (!saveRecord) return;
    const values = Object.fromEntries(new FormData(event.target));
    submit(() => saveRecord(values), Object.hasOwn(values, "locality"));
};
el("close").onclick = () => el("editor").close();
el("logout").onclick = logout;
el("retry").onclick = () => { if (!busy) refresh(state?.overview.profile.id); };
el("shops").onchange = event => { if (!busy) refresh(Number(event.target.value)); };
el("language").onclick = () => {
    if (busy) return;
    hindi = !hindi;
    render();
};
window.addEventListener("offline", () => notice(t("Offline. Showing the last loaded records.", "ऑफ़लाइन। पिछला रिकॉर्ड दिख रहा है।")));
window.addEventListener("online", () => notice(t("Back online. Refresh to check for updates.", "कनेक्शन वापस आ गया है। रिकॉर्ड फिर लोड करें।")));
document.addEventListener("click", event => {
    const button = event.target.closest("[data-action]");
    if (!button || busy) return;
    const key = button.dataset.action;
    const id = Number(button.dataset.id);
    if (Object.hasOwn(tabs, key)) {
        current = key;
        if(!el("notice").classList.contains("error-state")) notice("");
        render();
        return;
    }
    switch (key) {
        case "sample": submit(() => requestData(root + "/sample", "POST"), true); break;
        case "refresh": refresh(profile().id); break;
        case "newShop": editStore(true); break;
        case "editShop": editStore(false); break;
        case "editGoal": editGoal(); break;
        case "customer": editCustomer(id); break;
        case "product": editProduct(id); break;
        case "receipt": receipt(); break;
        case "addLine": if (el("lines").childElementCount < 50) receiptLine(); break;
        case "removeLine": if (el("lines").childElementCount > 1) button.closest("fieldset").remove(); break;
        case "review": review(id); break;
        case "question": recordContact(id, true); break;
        case "note": recordContact(id, false); break;
        case "resolve": submit(() => requestData(shopUrl() + "/enquiries/" + id + "/resolve", "PUT")); break;
        case "policy": addPolicy(); break;
    }
});

refresh();
