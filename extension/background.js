// CentsibleSpends background service worker
const JAVA_SERVER = "http://127.0.0.1:8080";
chrome.runtime.onMessage.addListener(function(message, sender, sendResponse) {
    if (message.type === "CHECK_BACKEND") { checkBackend().then(sendResponse); return true; }
    if (message.type === "ASSESS_PURCHASE") { assessPurchase(message.amount).then(sendResponse); return true; }
});
async function checkBackend() {
    try {
        const response = await fetch(JAVA_SERVER + "/health", {signal: AbortSignal.timeout(5000)});
        if (!response.ok || (await response.text()).trim() !== "CentsibleSpends backend is working!") throw new Error("Unavailable");
        return {success:true,message:"CentsibleSpends backend is working!"};
    } catch { return {success:false,message:"Unable to connect to Java backend."}; }
}
async function assessPurchase(amount) {
    try {
        const response = await fetch(JAVA_SERVER + "/api/assess", {
            method:"POST", headers:{"Content-Type":"text/plain; charset=UTF-8"}, body:amount,
            signal:AbortSignal.timeout(28000)
        });
        const data = await response.json();
        if (!response.ok) return {success:false,message:data.message || "Unable to assess this purchase."};
        return {success:true,data};
    } catch { return {success:false,message:"Assessment service unavailable. Please check your Java server and connection."}; }
}
