// CentsibleSpends Universal Checkout Detector

console.log("[CentsibleSpends] Detector loaded");

const checkoutKeywords = [
    "checkout",
    "payment details",
    "order summary",
    "review order",
    "complete purchase",
    "place order",
    "pay now",
    "total payment",
    "grand total",
    "amount due",
    "jumlah bayaran",
    "buat pesanan",
    "bayar sekarang"
];

const paymentKeywords = [
    "place order",
    "pay now",
    "complete purchase",
    "confirm order",
    "submit order",
    "make payment",
    "buat pesanan",
    "bayar sekarang"
];

const totalKeywords = [
    "grand total",
    "order total",
    "total payment",
    "amount due",
    "total payable",
    "total amount",
    "payment total",
    "amount payable",
    "estimated total",
    "total to pay",
    "order amount",
    "payable amount",
    "jumlah bayaran",
    "jumlah keseluruhan",
    "jumlah pembayaran",
    "total pembayaran",
    "total pesanan"
];

let lastResult = "";


// Check whether text contains any matching keyword

function containsKeyword(text, keywords) {

    for (let i = 0; i < keywords.length; i++) {

        if (text.includes(keywords[i])) {
            return true;
        }

    }

    return false;

}


// Check whether an element is visible

function isVisible(element) {

    const style = window.getComputedStyle(element);

    return element.getClientRects().length > 0
        && style.visibility === "visible"
        && style.display !== "none";

}


// Extract checkout-related signals

function detectCheckout() {

    if (!document.body) {
        return;
    }

    const url = window.location.pathname.toLowerCase();

    const signals = {

        checkoutURL:
            /checkout|payment|place.order|review.order/
                .test(url),

        checkoutHeading: false,

        paymentButton: false,

        totalLabel: false

    };


    // Look for visible checkout headings

    const headings = document.querySelectorAll(
        "h1, h2, h3, h4, [role='heading']"
    );

    for (let i = 0; i < headings.length; i++) {

        if (!isVisible(headings[i])) {
            continue;
        }

        const text =
            headings[i].innerText.toLowerCase();

        if (containsKeyword(text, checkoutKeywords)) {

            signals.checkoutHeading = true;
            break;

        }

    }


    // Look for payment-related buttons

    const buttons = document.querySelectorAll(
        "button, [role='button'], input[type='submit'], a"
    );

    for (let i = 0; i < buttons.length; i++) {

        if (!isVisible(buttons[i])) {
            continue;
        }

        const text = (
            buttons[i].innerText ||
            buttons[i].value ||
            buttons[i].getAttribute("aria-label") ||
            ""
        ).trim().toLowerCase();

        if (text.length <= 100 &&
            containsKeyword(text, paymentKeywords)) {

            signals.paymentButton = true;
            break;

        }

    }


    // Look for visible final-payment labels

    const labels = document.querySelectorAll(
        "span, label, strong, td, th, p, div"
    );

    for (let i = 0; i < labels.length; i++) {

        const text = labels[i].textContent
            .trim().toLowerCase();

        if (text.length > 80) {
            continue;
        }

        if (containsKeyword(text, totalKeywords)
            && isVisible(labels[i])) {

            signals.totalLabel = true;
            break;

        }

    }


    // Temporary detection test
    // Final detection scoring will be handled by Java

    const possibleCheckout =
        (signals.checkoutURL ||
         signals.checkoutHeading ||
         signals.paymentButton)

        &&

        (signals.totalLabel ||
         signals.paymentButton);


     // Extract payment amount only on possible checkout pages

if (possibleCheckout) {

    const amounts = extractCheckoutAmount();

    showCheckoutOverlay(amounts);

} else {

    lastAmountResult = "";

    dismissedPage = null;

    removeCheckoutOverlay();

}  
    // Only report when the detected signals change

    const result = JSON.stringify(signals);

    if (result !== lastResult) {

        console.log("[CentsibleSpends] Checkout signals");

        console.table(signals);

        console.log(
            "[CentsibleSpends] Possible checkout:",
            possibleCheckout
        );

        lastResult = result;

    }

}

// Universal checkout amount extraction

let lastAmountResult = "";

function extractCheckoutAmount() {

    const candidates = new Set();

    const labelPattern =
        /^(grand total|order total|total payment|amount due|total payable|total amount|payment total|amount payable|estimated total|total to pay|payable amount|jumlah bayaran|jumlah pembayaran|total pembayaran|total pesanan|total)\b\s*(?:\([^)]*\))?\s*:?\s*/i;

    const moneyPattern =
        /^(?:(?:MYR|RM|USD|SGD|EUR|GBP|AUD|CAD|IDR|CNY|JPY|HKD|INR|US\s*\$|S\$|A\$|Rp|[$\u20ac\u00a3\u00a5\u20b9])\s*\d[\d.,]*|\d[\d.,]*\s*(?:MYR|RM|USD|SGD|EUR|GBP|AUD|CAD|IDR|CNY|JPY|\u20ac|\u00a3))$/i;

    function cleanText(text) {

        return (text || "")
            .replace(/\s+/g, " ")
            .trim();

    }

    function addCandidate(text) {

        // Some checkout totals display both the MYR code and the RM symbol.
        text = cleanText(text).replace(/^MYR\s*(?=RM\s*\d)/i, "");

        if (moneyPattern.test(text)) {
            candidates.add(text);
        }

    }

    function checkCombinedText(element) {

        if (!element || !isVisible(element)) {
            return;
        }

        const text = cleanText(element.innerText);

        if (text.length > 150) {
            return;
        }

        const match = text.match(labelPattern);

        if (match) {
            addCandidate(text.slice(match[0].length));
        }

    }

    const elements = document.querySelectorAll(
        "span, div, label, strong, b, p, td, th, dt, dd, h2, h3, h4"
    );

    for (const element of elements) {

        if (!isVisible(element)) {
            continue;
        }

        const text = cleanText(element.innerText);

        if (text.length > 100) {
            continue;
        }

        const match = text.match(labelPattern);

        if (!match) {
            continue;
        }

        // Check label and price together

        checkCombinedText(element);

        // Check the next visible sibling

        const sibling = element.nextElementSibling;

        if (sibling && isVisible(sibling)) {

            addCandidate(sibling.innerText);

        }

        // Check nearby parent containers

        let parent = element.parentElement;

        for (let level = 0; level < 3; level++) {

            if (!parent) {
                break;
            }

            checkCombinedText(parent);

            parent = parent.parentElement;

        }

    }

    const amounts = Array.from(candidates);

    const result = JSON.stringify(amounts);

    if (result !== lastAmountResult) {

        console.log(
            "[CentsibleSpends] Amount extraction running"
        );

        if (amounts.length === 0) {

            console.log(
                "[CentsibleSpends] No payment amount found"
            );

        } else {

            console.log(
                "[CentsibleSpends] Possible payment amounts:",
                amounts
            );

        }

        lastAmountResult = result;

    }

    return amounts;

}
// CentsibleSpends checkout overlay

let overlayHost = null;
let overlayRoot = null;
let dismissedPage = null;
let overlayPage = "";
let revision = 0;
let timer;
function resetAssessment() {
    revision++;
    clearTimeout(timer);
    if (!overlayRoot) return;
    overlayRoot.getElementById("assessButton").disabled = false;
    overlayRoot.getElementById("result").textContent = "";
    overlayRoot.getElementById("details").replaceChildren();
}

function renderAssessment(data, root) {
    const status = root.getElementById("result");
    const details = root.getElementById("details");
    function number(value) {
        if (typeof value !== "number" && !(typeof value === "string" && value.trim())) return null;
        const n = Number(value);
        return Number.isFinite(n) ? n : null;
    }
    function money(value) {
        const n = number(value);
        if (n === null) return null;
        if (!/^[A-Z]{3}$/i.test(data.currency || "")) return String(n) + " (currency unavailable)";
        return new Intl.NumberFormat(undefined, {style: "currency", currency: data.currency,
            currencyDisplay: "code"}).format(n);
    }
    if (String(data.status).trim().toLowerCase() === "pending") {
        const amount = money(data.amount);
        status.textContent = (amount ? "Checkout amount verified · " + amount + ". " : "") +
            "Financial analysis pending.";
        return;
    }
    const score = number(data.affordabilityScore);
    if (score === null || score < 0 || score > 100) {
        status.textContent = "Assessment unavailable. Please try again.";
        return;
    }
    status.textContent = "Affordability score · " + score + " / 100";
    function add(parent, tag, value) {
        const el = document.createElement(tag);
        if (value != null) el.textContent = value;
        parent.appendChild(el);
        return el;
    }
    const gauge = add(details, "meter");
    gauge.max = 100;
    gauge.value = score;
    gauge.setAttribute("aria-label", "Affordability score out of 100");
    const rows = add(details, "dl");
    function row(label, value) {
        add(rows, "dt", label);
        add(rows, "dd", value ?? "Unavailable");
    }
    function label(value) {
        return typeof value === "string" && value.trim() ? value.trim() : null;
    }
    row("Risk level", label(data.riskLevel));
    if (data.amount != null) row("Purchase amount", money(data.amount));
    row("Unreserved funds", money(data.unreservedFunds));
    row("Predicted expenses", money(data.predictedExpenses));
    if (data.protectedSavings != null) row("Protected savings", money(data.protectedSavings));
    row("Projected balance", money(data.projectedBalance));
    row("Spending pattern", label(data.spendingPattern));
    row("Confidence", label(data.confidence));
    add(details, "strong", "ILMU explanation");
    add(details, "p", label(data.aiExplanation) ?? "No explanation provided.");
}

let previousAmounts = "";

function showCheckoutOverlay(amounts) {

    const page = window.location.href;

    if (overlayHost && !overlayHost.isConnected) removeCheckoutOverlay();
    if (dismissedPage !== page) dismissedPage = null;
    if (dismissedPage === page) {
        return;
    }

    if (overlayPage !== page) {
        removeCheckoutOverlay();
        overlayPage = page;
    }

    // Create the overlay only once

    if (!overlayHost) {

        overlayHost = document.createElement("div");

        overlayHost.id = "centsible-overlay";

        // Isolate our design from the shopping website

        overlayRoot = overlayHost.attachShadow({
            mode: "open"
        });

        overlayRoot.innerHTML = `
            <style>

                :host {
                    all: initial;
                    position: fixed;
                    bottom: 24px;
                    right: 24px;
                    width: 350px;
                    max-width: calc(100vw - 48px);
                    z-index: 2147483647;
                    font-family: "Segoe UI", Arial, sans-serif;
                    color: #e1eee7;
                    color-scheme: dark;
                }

                * {
                    box-sizing: border-box;
                }

                .panel {
                    background: #192821;
                    border: 1px solid #568b76;
                    border-radius: 18px;
                    padding: 16px;
                    max-height: calc(100dvh - 48px);
                    overflow: auto;
                    box-shadow: 0 12px 45px rgba(0,0,0,0.35);
                }

                .header {
                    display: flex;
                    justify-content: space-between;
                    align-items: center;
                }

                .brand {
                    font-size: 19px;
                    font-weight: 700;
                    letter-spacing: -0.7px;
                }

                .close {
                    background: transparent;
                    border: none;
                    color: #9eb8aa;
                    font-size: 24px;
                    cursor: pointer;
                }

                .eyebrow {
                    color: #a6cbb9;
                    font-size: 10px;
                    letter-spacing: 1.5px;
                    margin-top: 22px;
                }

                h2 {
                    font-size: 25px;
                    letter-spacing: -0.8px;
                    margin: 10px 0;
                }

                p {
                    color: #9eb8aa;
                    font-size: 13px;
                    line-height: 1.6;
                }

                label {
                    display: block;
                    font-size: 12px;
                    margin-top: 20px;
                    margin-bottom: 8px;
                }

                input, select {
                    width: 100%;
                    padding: 13px;
                    background: #101916;
                    color: #e1eee7;
                    border: 1px solid #35483f;
                    border-radius: 8px;
                    font: inherit;
                    font-size: 14px;
                }

                input:focus, select:focus {
                    outline: 1px solid #a6cbb9;
                }

                .assess {
                    width: 100%;
                    margin-top: 16px;
                    padding: 14px;
                    background: #a6cbb9;
                    color: #101916;
                    border: none;
                    border-radius: 8px;
                    font: inherit;
                    font-size: 14px;
                    font-weight: 600;
                    cursor: pointer;
                }

                .assess:hover {
                    background: #c3ded0;
                }

                .footer {
                    text-align: center;
                    font-size: 10px;
                    margin-bottom: 0;
                }

                #result {
                    color: #a6cbb9;
                }

                [hidden] {
                    display: none !important;
                }

                @media (max-height: 550px) {
                    .panel {
                        max-height: 85vh;
                        overflow-y: auto;
                    }
                }

                meter { width:100%; height:16px; accent-color:#a6cbb9; }
                dl { display:grid; grid-template-columns:1fr 1fr; gap:6px 12px; padding:12px 0; border-block:1px solid #456053; }
                dd { margin:0; text-align:right; font-weight:600; }
                #details { font-size:13px; overflow-wrap:anywhere; }
                #result { font-weight:600; }
                button:focus-visible { outline:2px solid white; outline-offset:2px; }
                button:disabled { opacity:.7; cursor:wait; }
                @media(max-width:480px) { :host { right:8px; bottom:8px; max-width:calc(100vw - 16px); } }
            </style>

            <section class="panel" aria-label="Checkout affordability">

                <div class="header">
                    <div class="brand">CentsibleSpends.</div>

                    <button class="close" id="closeOverlay"
                            aria-label="Dismiss assessment">
                        &times;
                    </button>
                </div>

                <div class="eyebrow">
                    CHECKOUT DETECTED
                </div>

                <h2>Know before you spend.</h2>

                <p>
                    Understand the financial impact
                    of your purchase.
                </p>

                <div id="candidateSection" hidden>
                    <label for="candidateSelect">
                        Select the correct total
                    </label>

                    <select id="candidateSelect"></select>
                </div>

                <label for="checkoutAmount">
                    Confirm your checkout total
                </label>

                <input
                    type="text"
                    id="checkoutAmount" aria-describedby="amountNote"
                    placeholder="e.g. RM 194.00"
                >

                <p id="amountNote"></p>

                <button class="assess" id="assessButton">
                    Check affordability &rarr;
                </button>

                <p id="result" role="status"></p>

                <div id="details"></div>
                <p class="footer">
                    Your money. Your decisions.
                </p>

            </section>
        `;

        document.body.appendChild(overlayHost);

        // Close the overlay

        overlayRoot.getElementById("closeOverlay")
            .addEventListener("click", function() {

                dismissedPage = window.location.href;

                removeCheckoutOverlay();

            });

        // Select a detected payment amount

        overlayRoot.getElementById("candidateSelect")
            .addEventListener("change", function() {

                overlayRoot.getElementById("checkoutAmount")
                    .value = this.value;

                resetAssessment();

            });

        overlayRoot.getElementById("checkoutAmount")
            .addEventListener("input", function() {

                resetAssessment();

            });

        overlayRoot.getElementById("assessButton").addEventListener("click", () => {
            const root = overlayRoot;
            const button = root.getElementById("assessButton");
            if (button.disabled) return;
            resetAssessment();
            const amount = root.getElementById("checkoutAmount").value.trim();
            const result = root.getElementById("result");
            if (!amount) {
                result.textContent = "Please enter your final checkout total.";
                return;
            }
            const request = revision;
            const url = location.href;
            button.disabled = true;
            result.textContent = "Assessing your purchase…";
            function finish(render) {
                if (request !== revision || root !== overlayRoot || !overlayHost?.isConnected ||
                    location.href !== url) return;
                resetAssessment();
                if (root.getElementById("checkoutAmount").value.trim() === amount) render();
            }
            timer = setTimeout(() => finish(() => {
                result.textContent = "Assessment timed out. Please try again.";
            }), 30000);
            try {
                chrome.runtime.sendMessage({ type: "ASSESS_PURCHASE", amount }, response => {
                    const error = chrome.runtime.lastError;
                    finish(() => {
                        if (error) result.textContent = "Extension connection failed. Please try again.";
                        else if (!response?.success || !response.data) {
                            result.textContent = typeof response?.message === "string" && response.message ||
                                "Assessment unavailable. Please try again.";
                        } else if (response.data.affordabilityScore !== undefined) {
                            renderAssessment(response.data, root);
                        } else {
                            result.textContent = "Java verified your checkout amount: RM" +
                                Number(response.data.amount).toFixed(2) + ". " +
                                (response.data.message || "Financial analysis pending.");
                        }
                    });
                });
            } catch {
                finish(() => { result.textContent = "Extension unavailable. Reload the page to retry."; });
            }
        });

    }

    // Update only when detected amounts change

    const signature = JSON.stringify(amounts);

    if (signature === previousAmounts) {
        return;
    }

    previousAmounts = signature;

    const amountInput =
        overlayRoot.getElementById("checkoutAmount");

    const amountNote =
        overlayRoot.getElementById("amountNote");

    const candidateSection =
        overlayRoot.getElementById("candidateSection");

    const candidateSelect =
        overlayRoot.getElementById("candidateSelect");

    resetAssessment();

    candidateSelect.replaceChildren();

    candidateSection.hidden = true;

    if (amounts.length === 1) {

        amountInput.value = amounts[0];

        amountNote.textContent =
            "Please verify the detected amount and currency.";

    } else if (amounts.length > 1) {

        candidateSection.hidden = false;

        amountInput.value = "";

        const placeholder =
            document.createElement("option");

        placeholder.value = "";
        placeholder.textContent = "Choose the final total";

        candidateSelect.appendChild(placeholder);

        for (const amount of amounts) {

            const option =
                document.createElement("option");

            option.value = amount;
            option.textContent = amount;

            candidateSelect.appendChild(option);

        }

        amountNote.textContent =
            "Multiple amounts detected. Select or enter " +
            "your final payment amount.";

    } else {

        amountInput.value = "";

        amountNote.textContent =
            "We couldn't detect the total automatically. " +
            "Please enter it with its currency.";

    }

}


// Remove the overlay

function removeCheckoutOverlay() {
    resetAssessment();

    if (overlayHost) {

        overlayHost.remove();

        overlayHost = null;
        overlayRoot = null;

    }

    previousAmounts = "";

}
// Perform initial detection

detectCheckout();


// Recheck because modern shopping websites
// can update their pages without refreshing

window.addEventListener("popstate", detectCheckout);
window.addEventListener("hashchange", detectCheckout);
window.addEventListener("pagehide", removeCheckoutOverlay);
window.addEventListener("pageshow", detectCheckout);
window.navigation?.addEventListener("currententrychange", () => detectCheckout());
setInterval(detectCheckout, 3000);
