// CentsibleSpends manual purchase assessment

const connection = document.getElementById("connection");
const connectionStatus =
    document.getElementById("connectionStatus");

const testButton = document.getElementById("testButton");
const assessButton = document.getElementById("assessButton");
const purchaseAmount = document.getElementById("purchaseAmount");
const purchaseForm = document.getElementById("purchaseForm");
const result = document.getElementById("result");

let requestId = 0;
let assessmentTimer;


// Check whether the Java server is running

async function checkBackend() {

    connection.className = "connection";
    connectionStatus.textContent = "Connecting...";
    testButton.disabled = true;

    try {

        const response = await fetch(
            "http://127.0.0.1:8080/health",
            {
                signal: AbortSignal.timeout(5000)
            }
        );

        if (!response.ok) {
            throw new Error("Connection failed");
        }

        const message = await response.text();

        if (message.trim() !==
            "CentsibleSpends backend is working!") {

            throw new Error("Unexpected server response");
        }

        connection.className = "connection connected";

        connectionStatus.textContent =
            "Java backend connected";

    } catch (error) {

        connection.className = "connection disconnected";

        connectionStatus.textContent =
            "Java backend offline";

    } finally {

        testButton.disabled = false;

    }

}


// Convert a server-provided number safely

function readNumber(value) {

    if (typeof value !== "number" &&
        !(typeof value === "string" && value.trim())) {

        return null;

    }

    const number = Number(value);

    return Number.isFinite(number) ? number : null;

}


// Format money for display only

function formatMoney(value, currency) {

    const number = readNumber(value);

    if (number === null) {
        return "Unavailable";
    }

    if (currency !== "MYR") {
        return "Unsupported currency";
    }

    return new Intl.NumberFormat("en-MY", {
        style: "currency",
        currency: "MYR"
    }).format(number);

}


// Safely display text provided by Java

function displayText(id, value) {

    document.getElementById(id).textContent =
        typeof value === "string" && value.trim()
            ? value
            : "Unavailable";

}


// Clear previous assessment results

function resetAssessment() {

    requestId++;

    clearTimeout(assessmentTimer);

    assessButton.disabled = false;

    assessButton.textContent = "Check affordability →";

    result.textContent = "";

    document.getElementById("scoreValue")
        .textContent = "—";

    document.getElementById("scoreFill")
        .style.width = "0%";

    document.getElementById("scoreMeter")
        .removeAttribute("aria-valuenow");

    document.getElementById("scoreDisplay")
        .style.color = "#9eb8aa";

    document.getElementById("riskLabel")
        .textContent = "Awaiting assessment";

    document.getElementById("riskLabel")
        .style.color = "#9eb8aa";

    const fields = [
        "unreservedFunds",
        "protectedSavings",
        "predictedExpenses",
        "projectedBalance",
        "spendingPattern",
        "confidence"
    ];

    for (const field of fields) {

        document.getElementById(field)
            .textContent = "—";

    }

    document.getElementById("projectedBalance")
        .style.color = "";

    document.getElementById("aiExplanation")
        .textContent =
            "Personalised explanations will appear when available.";

}


// Display actual Java assessment results

function renderAssessment(data) {

    // Current temporary Java endpoint

    if (String(data.status).toLowerCase() === "pending") {

        result.textContent =
            "Purchase amount verified by Java.";

        document.getElementById("riskLabel")
            .textContent = "Financial analysis pending";

        document.getElementById("riskLabel")
            .style.color = "#d4aa65";

        return;

    }

    const score = readNumber(data.affordabilityScore);

    if (score === null || score < 0 || score > 100) {

        result.textContent =
            "Financial assessment unavailable.";

        return;

    }

    // Use Java's risk classification

    const risk =
        String(data.riskLevel || "").trim().toUpperCase();

    let color = "#9eb8aa";

    if (risk === "LOW") {
        color = "#82c9ad";
    } else if (risk === "MEDIUM") {
        color = "#d4aa65";
    } else if (risk === "HIGH") {
        color = "#ed969a";
    }

    document.getElementById("scoreValue")
        .textContent = score;

    document.getElementById("scoreDisplay")
        .style.color = color;

    const scoreFill = document.getElementById("scoreFill");

    scoreFill.style.width = score + "%";
    scoreFill.style.background = color;

    document.getElementById("scoreMeter")
        .setAttribute("aria-valuenow", score);

    const riskLabel = document.getElementById("riskLabel");

    riskLabel.textContent =
        ["LOW", "MEDIUM", "HIGH"].includes(risk)
            ? risk + " RISK"
            : "Risk classification unavailable";

    riskLabel.style.color = color;

    const moneyFields = [
        "unreservedFunds",
        "protectedSavings",
        "predictedExpenses",
        "projectedBalance"
    ];

    for (const field of moneyFields) {

        document.getElementById(field).textContent =
            formatMoney(data[field], data.currency);

    }

    const projected = readNumber(data.projectedBalance);

    if (projected !== null) {

        document.getElementById("projectedBalance")
            .style.color =
                projected < 0 ? "#ed969a" : "#82c9ad";

    }

    displayText("spendingPattern", data.spendingPattern);
    displayText("confidence", data.confidence);

    document.getElementById("aiExplanation").textContent =
        typeof data.aiExplanation === "string" &&
        data.aiExplanation.trim()
            ? data.aiExplanation
            : "AI explanation unavailable. Java assessment is still available.";

    result.textContent = "Assessment complete.";

}


// Send the proposed purchase to the background worker

purchaseForm.addEventListener("submit", function (event) {

    event.preventDefault();

    if (assessButton.disabled) {
        return;
    }

    resetAssessment();

    const amount = purchaseAmount.value.trim();

    if (!/^\d{1,9}(\.\d{1,2})?$/.test(amount) ||
        Number(amount) <= 0) {

        result.textContent =
            "Enter a valid positive amount, e.g. 200.00.";

        return;

    }

    const currentRequest = requestId;

    assessButton.disabled = true;

    assessButton.textContent = "Assessing purchase...";

    result.textContent = "Requesting Java assessment...";

    function finish(callback) {

        if (currentRequest !== requestId) {
            return;
        }

        resetAssessment();

        callback();

    }

    assessmentTimer = setTimeout(function () {

        finish(function () {

            result.textContent =
                "Assessment timed out. Please try again.";

        });

    }, 30000);

    try {

        chrome.runtime.sendMessage(
            {
                type: "ASSESS_PURCHASE",
                amount: "RM " + amount
            },

            function (response) {

                const error = chrome.runtime.lastError;

                finish(function () {

                    if (error) {

                        result.textContent =
                            "Extension connection failed.";

                        return;

                    }

                    if (!response?.success || !response.data) {

                        result.textContent =
                            typeof response?.message === "string"
                                ? response.message
                                : "Assessment unavailable. Is Java running?";

                        return;

                    }

                    renderAssessment(response.data);

                });

            }
        );

    } catch (error) {

        finish(function () {

            result.textContent =
                "Extension unavailable. Please reload it.";

        });

    }

});


// Remove outdated results when the amount changes

purchaseAmount.addEventListener("input", resetAssessment);


// Allow manual connection refresh

testButton.addEventListener("click", checkBackend);


// Automatically check connection when the popup opens

checkBackend();