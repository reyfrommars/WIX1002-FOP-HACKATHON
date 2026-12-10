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

// User-initiated visible-tab capture, preview, explicit consent and Vision extraction.
// No background capture, remote page access, disk writes or storage APIs.
(() => {
    const MAX_BYTES = 4_000_000;
    const panel = document.createElement('details');
    panel.style.cssText = 'margin-top:16px;padding:12px;border:1px solid #568b76;border-radius:10px;background:#192821;';
    // Constant markup only. All external values are assigned through textContent/value.
    panel.innerHTML = `
        <summary style="cursor:pointer;color:#a6cbb9;font-size:14px;font-weight:600">✦ Scan checkout with ILMU</summary>
        <p style="font-size:12px">Read a final total even if it is displayed inside an image. Scroll to the price before opening the extension. Close any overlay covering it.</p>
        <button type="button" id="visionCapture" class="primary">Capture visible checkout</button>
        <div id="visionPreviewBlock" hidden>
            <p style="font-size:12px">Review this capture. If it includes addresses, payment details or other private information, discard it and hide those details before trying again.</p>
            <img id="visionPreview" alt="Preview of captured checkout" style="width:100%;max-height:240px;object-fit:contain;border:1px solid #35483f;border-radius:8px;background:#101916">
            <label style="display:flex;align-items:flex-start;gap:8px;line-height:1.5"><input id="visionConsent" type="checkbox" style="width:16px;margin:2px 0 0;flex-shrink:0"> I reviewed the preview and agree to send this image to ILMU for extraction.</label>
            <button type="button" id="visionScan" class="primary" disabled>Scan with ILMU Vision</button>
            <button type="button" id="visionDiscard" style="width:100%;margin-top:8px;background:transparent;color:#a6cbb9;border:1px solid #35483f;border-radius:8px;padding:9px;cursor:pointer">Discard screenshot</button>
        </div>
        <p id="visionStatus" role="status" style="font-size:12px;overflow-wrap:anywhere"></p>
        <div id="visionReview" hidden>
            <p style="font-size:12px;color:#d4aa65">Compare the amount and currency against the screenshot. AI can misread decimal points. Correct any missing or inaccurate value.</p>
            <label for="visionCurrency">Confirmed currency</label>
            <select id="visionCurrency" style="width:100%;padding:10px;background:#101916;color:#e1eee7;border:1px solid #35483f;border-radius:8px"><option value="">Select currency</option></select>
            <label for="visionAmount">Confirmed final amount</label>
            <input id="visionAmount" type="text" inputmode="decimal" maxlength="12" placeholder="239.00" style="background:#101916;border:1px solid #35483f;border-radius:8px">
            <button type="button" id="visionApply" class="primary">Confirm &amp; use amount</button>
        </div>`;
    purchaseForm.before(panel);
    const el = id => panel.querySelector('#' + id);
    const capture = el('visionCapture'), scan = el('visionScan'), consent = el('visionConsent');
    const preview = el('visionPreview'), previewBlock = el('visionPreviewBlock'), review = el('visionReview');
    const status = el('visionStatus'), scanCurrency = el('visionCurrency'), scanAmount = el('visionAmount');
    for (const code of codes) {
        const option = document.createElement('option');
        option.value = code; option.textContent = code; scanCurrency.appendChild(option);
    }
    let image = null, previewUrl = null, generation = 0, controller = null, busy = false;
    function clearCapture() {
        generation++;
        controller?.abort(); controller = null;
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = null; image = null;
        preview.removeAttribute('src'); previewBlock.hidden = true; review.hidden = true;
        consent.checked = false; scan.disabled = true; scanCurrency.value = ''; scanAmount.value = '';
        busy = false; capture.disabled = false; status.textContent = '';
    }
    function updateScanButton() { scan.disabled = busy || !image || !consent.checked; }
    function validAmount(value) { return /^\d{1,9}(\.\d{1,2})?$/.test(value) && Number(value) > 0; }
    capture.addEventListener('click', async () => {
        clearCapture(); const current = generation;
        busy = true; capture.disabled = true; status.textContent = 'Capturing the visible tab…';
        try {
            const [tab] = await chrome.tabs.query({active:true,currentWindow:true});
            if (!tab || !/^https?:\/\//i.test(tab.url || '')) throw new Error('Open an ordinary website checkout first, then reopen the extension from the toolbar.');
            const dataUrl = await chrome.tabs.captureVisibleTab(tab.windowId, {format:'jpeg',quality:85});
            const [after] = await chrome.tabs.query({active:true,currentWindow:true});
            if (!after || after.id !== tab.id || after.url !== tab.url) throw new Error('The active tab changed. Capture again.');
            if (current !== generation) return;
            if (!dataUrl.startsWith('data:image/jpeg;base64,')) throw new Error('Unexpected screenshot format.');
            const encoded = dataUrl.slice('data:image/jpeg;base64,'.length);
            if (encoded.length > Math.ceil(MAX_BYTES / 3) * 4 + 4) throw new Error('Screenshot exceeds 4 MB. Reduce display resolution or use a smaller screenshot on the website.');
            const binary = atob(encoded);
            if (binary.length > MAX_BYTES) throw new Error('Screenshot exceeds 4 MB.');
            const bytes = new Uint8Array(binary.length);
            for (let i=0;i<binary.length;i++) bytes[i]=binary.charCodeAt(i);
            if (bytes.length < 4 || bytes[0] !== 255 || bytes[1] !== 216 || bytes[2] !== 255) throw new Error('Screenshot format is invalid.');
            image = new Blob([bytes],{type:'image/jpeg'});
            previewUrl = URL.createObjectURL(image); preview.src = previewUrl;
            previewBlock.hidden = false; status.textContent = 'Captured locally. Nothing has been uploaded.';
        } catch (error) {
            if (current === generation) status.textContent = 'Capture failed: ' + (error.message || 'Reopen the extension from the Chrome toolbar.');
        } finally {
            if (current === generation) {busy=false;capture.disabled=false;updateScanButton();}
        }
    });
    consent.addEventListener('change', updateScanButton);
    el('visionDiscard').addEventListener('click', () => {clearCapture();status.textContent='Local screenshot discarded.';});
    scan.addEventListener('click', async () => {
        if (busy || !image || !consent.checked) return;
        const current = generation;
        busy=true;capture.disabled=true;updateScanButton();review.hidden=true;
        scanCurrency.value='';scanAmount.value='';
        status.textContent='Requesting ILMU Vision…';
        const requestController = new AbortController();
        controller = requestController;
        const timeout=setTimeout(() => requestController.abort(),35000);
        try {
            const response=await fetch('http://127.0.0.1:8080/api/vision/checkout',{
                method:'POST',headers:{'Content-Type':'image/jpeg','X-Vision-Consent':'yes'},
                body:image,signal:requestController.signal,cache:'no-store'
            });
            const data=await response.json();
            if (current!==generation) return;
            if (!response.ok || data.status!=='review') throw new Error(data.message || 'Vision extraction failed.');
            scanCurrency.value=codes.includes(data.currency)?data.currency:'';
            const amount=typeof data.amount==='number' ? String(data.amount) : '';
            scanAmount.value=validAmount(amount)?amount:'';
            review.hidden=false;
            status.textContent=scanCurrency.value && scanAmount.value ? 'Extraction received. Verify both values before use.' : 'Some values are uncertain. Enter them from the visible checkout.';
        } catch (error) {
            if(current===generation) status.textContent=error.name==='AbortError'?'Vision request timed out. Try again or enter the price manually.':'Scan failed: '+(error.message||'Check the Java server and ILMU configuration.');
        } finally {
            clearTimeout(timeout);
            if(current===generation){controller=null;busy=false;capture.disabled=false;consent.checked=false;updateScanButton();}
        }
    });
    el('visionApply').addEventListener('click', () => {
        const amount=scanAmount.value.trim(), code=scanCurrency.value;
        if (busy || review.hidden || !validAmount(amount) || !codes.includes(code)) {
            status.textContent='Confirm a supported currency and positive final total.';return;
        }
        // Assessment still requires a separate explicit click on the existing form.
        currency.value=code;currency.dispatchEvent(new Event('change'));
        purchaseAmount.value=amount;purchaseAmount.dispatchEvent(new Event('input'));
        clearCapture(); panel.open=false;
        result.textContent='Screenshot total confirmed. Click Check affordability to evaluate.';
        assessButton.focus();
    });
    panel.addEventListener('toggle', () => {if(!panel.open) clearCapture();});
    window.addEventListener('pagehide',clearCapture);
})();
