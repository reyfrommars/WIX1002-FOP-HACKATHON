// CentsibleSpends manual purchase assessment. Java converts currency and calculates the score.
const byId = id => document.getElementById(id);
const connection = byId("connection"), connectionStatus = byId("connectionStatus");
const testButton = byId("testButton"), assessButton = byId("assessButton");
const purchaseAmount = byId("purchaseAmount"), purchaseForm = byId("purchaseForm"), result = byId("result");
let requestId = 0, assessmentTimer;

// Add currency controls to the existing popup without changing its HTML file.
const codes = ["MYR", "USD", "SGD", "EUR", "GBP", "AUD", "CAD", "IDR", "CNY", "JPY", "HKD", "INR"];
const currency = document.createElement("select");
currency.id = "purchaseCurrency";
currency.style.cssText = "width:100%;padding:10px;background:#101916;color:#e1eee7;border:1px solid #35483f;border-radius:8px;";
for (const code of codes) {
    const option = document.createElement("option");
    option.value = code; option.textContent = code; currency.appendChild(option);
}
const currencyLabel = document.createElement("label");
currencyLabel.htmlFor = currency.id; currencyLabel.textContent = "Purchase currency";
purchaseForm.prepend(currencyLabel, currency);
const fxNote = document.createElement("p");
fxNote.textContent = "Foreign amounts use automatic Frankfurter reference rates; actual bank charges may differ.";
fxNote.style.cssText = "font-size:11px;color:#9eb8aa;line-height:1.5;";
purchaseForm.insertBefore(fxNote, assessButton);
currency.addEventListener("change", () => {
    purchaseForm.querySelector(".amount-field span").textContent = currency.value;
    resetAssessment();
});

async function checkBackend() {
    connection.className = "connection";
    connectionStatus.textContent = "Connecting..."; testButton.disabled = true;
    try {
        const response = await fetch("http://127.0.0.1:8080/health", {signal: AbortSignal.timeout(5000)});
        if (!response.ok || (await response.text()).trim() !== "CentsibleSpends backend is working!") throw new Error("Connection failed");
        connection.className = "connection connected"; connectionStatus.textContent = "Java backend connected";
    } catch (error) {
        connection.className = "connection disconnected"; connectionStatus.textContent = "Java backend offline";
    } finally { testButton.disabled = false; }
}
function readNumber(value) {
    if (typeof value !== "number" && !(typeof value === "string" && value.trim())) return null;
    const number = Number(value); return Number.isFinite(number) ? number : null;
}
function formatMoney(value, code = "MYR") {
    const number = readNumber(value);
    if (number === null || code !== "MYR") return "Unavailable";
    return new Intl.NumberFormat("en-MY", {style:"currency",currency:"MYR"}).format(number);
}
const moneyFields = ["unreservedFunds", "protectedSavings", "predictedExpenses", "projectedBalance"];
function displayText(id, value) { byId(id).textContent = typeof value === "string" && value.trim() ? value : "Unavailable"; }
function resetAssessment() {
    requestId++; clearTimeout(assessmentTimer);
    assessButton.disabled = false; assessButton.textContent = "Check affordability →"; result.textContent = "";
    byId("scoreValue").textContent = "—"; byId("scoreFill").style.width = "0%";
    byId("scoreMeter").removeAttribute("aria-valuenow"); byId("scoreDisplay").style.color = "#9eb8aa";
    byId("riskLabel").textContent = "Awaiting assessment"; byId("riskLabel").style.color = "#9eb8aa";
    for (const field of [...moneyFields,"spendingPattern","confidence"]) byId(field).textContent = "—";
    byId("projectedBalance").style.color = "";
    byId("aiExplanation").textContent = "Personalised explanations will appear when available.";
}
function renderAssessment(data) {
    if (String(data.status).toLowerCase() === "pending") {
        result.textContent = data.message || "Complete your financial profile on the website first.";
        byId("riskLabel").textContent = "Financial analysis pending"; return;
    }
    const score = readNumber(data.affordabilityScore);
    if (score === null || score < 0 || score > 100 || data.currency !== "MYR") {result.textContent = "Financial assessment unavailable."; return;}
    const risk = String(data.riskLevel || "").trim().toUpperCase();
    const color = {LOW:"#82c9ad", MEDIUM:"#d4aa65", HIGH:"#ed969a"}[risk] || "#9eb8aa";
    byId("scoreValue").textContent = score; byId("scoreDisplay").style.color = color;
    byId("scoreFill").style.width = score + "%"; byId("scoreFill").style.background = color;
    byId("scoreMeter").setAttribute("aria-valuenow",score);
    byId("riskLabel").textContent = ["LOW","MEDIUM","HIGH"].includes(risk) ? risk + " RISK" : "Risk classification unavailable";
    byId("riskLabel").style.color = color;
    for (const field of moneyFields) byId(field).textContent = formatMoney(data[field],data.currency);
    const projected = readNumber(data.projectedBalance);
    if (projected !== null) byId("projectedBalance").style.color = projected < 0 ? "#ed969a" : "#82c9ad";
    displayText("spendingPattern",data.spendingPattern); displayText("confidence",data.confidence);
    displayText("aiExplanation",data.aiExplanation || "AI explanation unavailable. Java assessment is still available.");
    result.textContent = data.originalCurrency && data.originalCurrency !== "MYR"
        ? data.originalCurrency + " " + data.originalAmount + " → " + formatMoney(data.convertedAmountMYR) + " (Frankfurter rate: " + data.exchangeRateToMYR + ", " + data.exchangeRateDate + (data.exchangeRateFallback ? "; cached fallback" : "") + "). Bank fees may differ."
        : "Assessment complete.";
}
purchaseForm.addEventListener("submit",event => {
    event.preventDefault(); if (assessButton.disabled) return; resetAssessment();
    const amount = purchaseAmount.value.trim(), code = currency.value;
    if (!/^\d{1,9}(\.\d{1,2})?$/.test(amount) || Number(amount) <= 0) { result.textContent = "Enter a valid positive amount, e.g. 200.00."; return; }
    const currentRequest = requestId;
    assessButton.disabled = true; assessButton.textContent = "Assessing purchase..."; result.textContent = "Requesting Java assessment...";
    function finish(callback) { if (currentRequest !== requestId) return; resetAssessment(); callback(); }
    assessmentTimer = setTimeout(() => finish(() => {result.textContent = "Assessment timed out. Please try again.";}),45000);
    try {
        chrome.runtime.sendMessage({type:"ASSESS_PURCHASE",amount:code + " " + amount},response => {
            const error = chrome.runtime.lastError;
            finish(() => {
                if (error) result.textContent = "Extension connection failed.";
                else if (!response?.success || !response.data) result.textContent = response?.message || "Assessment unavailable. Is Java running?";
                else renderAssessment(response.data);
            });
        });
    } catch (error) { finish(() => {result.textContent = "Extension unavailable. Please reload it.";}); }
});
purchaseAmount.addEventListener("input",resetAssessment);
testButton.addEventListener("click",checkBackend); checkBackend();
