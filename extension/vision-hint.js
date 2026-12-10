// The toolbar action grants activeTab. Never capture or upload from a page automatically.
(() => {
    function addHint() {
        const root = document.getElementById('centsible-overlay')?.shadowRoot;
        if (!root || root.getElementById('visionHint')) return;
        const assess = root.getElementById('assessButton');
        if (!assess) return;
        const hint = document.createElement('details');
        hint.id = 'visionHint';
        hint.style.cssText = 'margin-top:12px;padding:10px;border:1px solid #568b76;border-radius:8px;color:#a6cbb9;font-size:13px;';
        const summary = document.createElement('summary');
        summary.textContent = '✦ Price in an image? Scan with ILMU';
        summary.style.cursor = 'pointer';
        const text = document.createElement('p');
        text.textContent = 'Close this overlay if it covers the price. Scroll to the final total, click CentsibleSpends in the Chrome toolbar, then choose Capture visible checkout. Review the preview and approve the scan. No screenshot is sent automatically.';
        hint.append(summary, text);
        assess.after(hint);
    }
    addHint();
    // The detector creates its overlay as a direct child of body.
    new MutationObserver(addHint).observe(document.body, {childList: true});
})();
