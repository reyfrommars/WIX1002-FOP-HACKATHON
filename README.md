<div align="center">

<img src="assets/readme/hero.png" alt="CentsibleSpends — Know before you spend. Learn, Predict, Evaluate." width="100%">

### Your balance tells you what you have. Your habits reveal what you might need.

**A student-focused financial assistant that learns spending habits, anticipates financial pressure and evaluates purchases before payment.**

![Java](https://img.shields.io/badge/Java-25-244d40?style=flat-square) ![ILMU](https://img.shields.io/badge/ILMU-AI%20%2B%20Vision-244d40?style=flat-square) ![Chrome](https://img.shields.io/badge/Chrome-Manifest%20V3-244d40?style=flat-square) ![FX](https://img.shields.io/badge/FX-12%20currencies-244d40?style=flat-square)

[The difference](#what-makes-us-different) · [Adaptive intelligence](#adaptive-spending-intelligence) · [Features](#core-features) · [Get started](#getting-started) · [Team](#team)

<sub>Universiti Malaya · WIX1002 Fundamentals of Programming Hackathon · 2026/2027 · Track 08 — Fintech &amp; Personal Finance</sub>

</div>

---

## What makes us different

**A spending tracker tells you where your money went. CentsibleSpends helps you anticipate where it may go next.**

<table>
<tr>
<td width="33%" valign="top" align="center"><h3>🧠 LEARN</h3><b>Your habits, not just totals.</b><p>Build an evolving spending profile from dated expense records.</p></td>
<td width="33%" valign="top" align="center"><h3>📈 PREDICT</h3><b>Warnings before shortfalls.</b><p>Forecast remaining optional expenses and protect essential commitments.</p></td>
<td width="33%" valign="top" align="center"><h3>🛒 EVALUATE</h3><b>Affordability beyond price.</b><p>Get a personalised score before buying, even at an online checkout.</p></td>
</tr>
</table>

| A tracking-only workflow | CentsibleSpends |
| :--- | :--- |
| Records spending after payment | Evaluates a proposed purchase before payment |
| Shows the balance today | Forecasts a month-end financial position |
| Uses a fixed budget alone | Adapts predictions to the student's spending pattern |
| Tracks savings separately | Protects multiple savings goals when scoring purchases |
| Requires manual price entry | Detects checkout totals or extracts them from screenshots |

<sub>Comparison of design approaches, not a claim that all other financial applications lack these capabilities.</sub>

---

## Adaptive spending intelligence

### 01 · Learn — A profile that grows with you

CentsibleSpends starts with a questionnaire and refines the student's profile using dated optional spending records from completed months. Four behavioural subclasses represent early-month, mid-month, late-month and consistent spending. More recent months receive greater weight.

<div align="center">
<img src="assets/readme/spending-patterns.png" alt="Illustrative comparison of different spending patterns and projected balances." width="100%">
</div>

<sub>Concept illustration; the graphic uses different fictional figures from the Java test below.</sub>

### Same funds. Same purchase. Different outcomes.

Actual results from `FarihinScenarioTest` using its fixed simulation date:

| | Early-month spender | Late-month spender |
| :--- | ---: | ---: |
| Funds after savings and essentials | RM600.00 | RM600.00 |
| Proposed purchase | RM200.00 | RM200.00 |
| Predicted remaining optional expenses | RM216.00 | RM456.00 |
| Projected balance after purchase | RM184.00 | −RM56.00 |
| **Affordability score** | **90/100** | **23/100** |
| **Risk** | **🟢 LOW** | **🔴 HIGH** |

Both profiles have LOW prediction confidence because they initially use questionnaire estimates. A separate scenario with three months of historical records identifies a late-month pattern, forecasts RM340 of remaining expenses and produces a score of 43/100 (MEDIUM risk) with HIGH confidence.

<details>
<summary><b>How adaptive learning works</b></summary>

- The questionnaire establishes a starting pattern and optional expense estimate.
- Dated records are grouped into days 1–10, 11–20 and 21–end of the month.
- Completed months are weighted towards more recent records. Historical patterns can override the initial questionnaire.
- Confidence reflects available historical months; incomplete records can reduce accuracy.

Java adapts its financial forecasting model; the ILMU language model is not retrained.

</details>

---

## Predictive financial insights

### 02 · Predict — Be warned while there's still time to act

The dashboard displays current funds, protected savings, unpaid essentials, predicted optional expenses, estimated spending budget, projected month-end balance and warnings. Its weekly spending chart displays actual recorded expenses for the current month (days 1–7, 8–14, 15–21 and 22–end), separately from forecast expenses. Income is excluded, and future weeks are left blank. ILMU explains the outlook when available.

| Java calculation | Purpose |
| :--- | :--- |
| Current funds − protected savings − remaining essentials | Unreserved funds |
| Unreserved funds − predicted optional expenses | Projected month-end position without a purchase |
| Unreserved funds − predicted optional expenses − purchase price | Projected position after a purchase |

Protected savings are not discretionary money. Essential payments counted towards the current balance also reduce the outstanding essential commitment, avoiding a second deduction for that payment.

### 03 · Evaluate — You can buy it. But can you afford it?

Assess a purchase through the website, Chrome extension popup, checkout overlay or screenshot. Java produces a personalised **0–100 affordability score**, projected balance and risk classification.

| Score | Risk |
| :--- | :--- |
| 70–100 | 🟢 LOW |
| 40–69 | 🟡 MEDIUM |
| 0–39 | 🔴 HIGH |

A negative projected balance is always HIGH risk. The score is a prototype decision aid, not a credit score or guarantee.

> **Java calculates. ILMU explains. The student decides.**

A purchase assessment is a what-if operation. It does not create a transaction or execute payment. Record an actual expense separately.

---

## Core features

<table>
<tr>
<td width="50%" valign="top"><b>💻 Financial management dashboard</b><br><br>Record income and expenses, view and delete transactions, restore saved profiles, monitor current balances and view weekly spending totals calculated by Java.</td>
<td width="50%" valign="top"><b>🎯 Multiple savings goals</b><br><br>Add, edit and remove goals, monitor progress and reserve saved funds before scoring purchases.</td>
</tr>
<tr>
<td valign="top"><b>🧠 Adaptive spending intelligence</b><br><br>Recognise spending patterns, estimate future expenses and surface proactive warnings.</td>
<td valign="top"><b>🛒 Chrome checkout assistant</b><br><br>Detect candidate totals on supported checkout pages or capture a visible checkout with ILMU Vision when a price is inside an image. Confirm the final price before assessment.</td>
</tr>
<tr>
<td valign="top"><b>🌍 Automatic currency conversion</b><br><br>Retrieve dated Frankfurter reference rates and convert supported foreign prices into MYR in Java.</td>
<td valign="top"><b>✦ ILMU Vision smart setup</b><br><br>Scan a financial screenshot, review extracted fields and use a confirmed MYR balance to assist onboarding.</td>
</tr>
<tr>
<td valign="top"><b>📷 AI checkout scanner</b><br><br>Extract a visible final payable amount and currency from a website upload or a user-initiated browser capture, then review and assess the purchase.</td>
<td valign="top"><b>📁 Local records and monthly reports</b><br><br>Restore financial records on restart; generate, preview and download monthly TXT reports.</td>
</tr>
</table>

### International checkout, one consistent financial ledger

**MYR · USD · SGD · EUR · GBP · AUD · CAD · IDR · CNY · JPY · HKD · INR**

All ledger balances, savings goals and budgets remain in MYR. Foreign purchase prices are automatically converted with the latest available [Frankfurter](https://frankfurter.dev/) reference rate. The assessment includes original price, converted amount and rate date. Rates are cached, with a bounded cached fallback where available. No additional FX API key is required.

Reference rates may differ from the rates and fees charged by payment providers. The application does not invent rates when a valid rate is unavailable.

### Screenshot-assisted financial decisions

ILMU Vision accepts PNG and JPEG screenshots up to 4 MB. The financial scanner extracts a visible balance and money-in/out totals for review; it does not automatically interpret these totals as monthly income or unpaid essential expenses. Only a confirmed MYR balance can prefill the financial setup.

The checkout scanner extracts the final payable amount and currency. Java checks consistency between transcribed and normalized prices to reduce decimal-point errors. **Always compare the extraction with the original screenshot before confirming.** AI may misread both fields consistently. Unknown values remain blank rather than being guessed. Both the website and extension require consent before sending screenshots to ILMU.

### Two ways to read checkout prices

| Normal checkout detection | AI-assisted visual scanning |
| :--- | :--- |
| Reads visible HTML and text on recognised checkout layouts | Reads a user-captured image of the visible tab, including prices rendered as pictures |
| Works without ILMU Vision | Requires a configured ILMU key and connection |
| Confirm the detected total | Preview the screenshot, consent, and confirm the extracted total and currency |

If the price is inside a picture or the normal detector cannot find it, open the CentsibleSpends toolbar popup and select **Scan checkout with ILMU**. Capture the visible checkout, review the preview, and approve the scan. Correct the amount/currency if needed, choose **Confirm & use amount**, then click **Check affordability**. Java handles currency conversion and scoring as usual. No automatic background screenshots are taken.

---

## How it works

```mermaid
flowchart TD
    A[Financial setup] --> B[Java financial ledger]
    D[Record income or expense] --> B
    B --> C[Protected savings and essentials]
    B --> E[Behaviour analysis]
    E --> F[Remaining expense forecast]
    C --> G[Dashboard and warnings]
    F --> G
    H[Website or Chrome checkout] --> I[Confirm purchase price]
    V[ILMU Vision screenshot] --> I
    I --> X[Java currency conversion if needed]
    X --> J[Affordability calculator]
    F --> J
    C --> J
    J --> K[Score and projected balance]
    K --> L[ILMU explanation]
    K --> M[Student decision]
    L --> M
    M -->|Record actual purchase separately| D
    B --> N[Local TXT files and monthly reports]
```

### Built with Java fundamentals

| WIX1002 requirement | Implementation |
| :--- | :--- |
| Java backend | `CentsibleApp`, `FinanceManager`, `IntelligenceService`, `WebServer` |
| Arrays and counters | `Transaction[]`, savings goal arrays, spending-record arrays and a `double[4]` array for weekly expense totals |
| Inheritance and polymorphism | Abstract `Transaction` with `Income` and `Expense`; abstract `BehaviourProfile` with four subclasses |
| Custom exception | `InvalidTransactionException` validates transactions and saved records; invalid inputs return readable errors |
| File I/O | `FileManager` persists profiles, goals and transactions; `ReportGenerator` creates monthly TXT reports |
| Connected GUI | HTML/CSS/JavaScript website and Manifest V3 extension via Java HTTP endpoints |
| AI integration | `AIHelper` communicates with ILMU for explanations and Vision extraction |
| Additional API | `CurrencyConverter` retrieves Frankfurter rates and converts foreign prices in Java |

The Scanner console shares the same Java financial engine. Browser interfaces collect inputs and display results; the central financial logic remains in Java.

**SDG 4 — Quality Education:** supports student financial literacy.  
**SDG 12 — Responsible Consumption and Production:** encourages more deliberate purchasing decisions.

---

## Getting started

**Requirements:** Java JDK 25 (development environment), Git and Google Chrome. VS Code with the Java Extension Pack is recommended.

### 1. Clone and compile

Open PowerShell in a suitable folder:

```powershell
git clone https://github.com/reyfrommars/WIX1002-FOP-HACKATHON.git
cd WIX1002-FOP-HACKATHON
java -version
javac -version
New-Item -ItemType Directory -Force build
javac -d build (Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName })
```

The repository is private; authorised GitHub access is required. If you already cloned it, update your local checkout instead.

### 2. Configure ILMU (optional for core Java functionality)

```powershell
if (-not (Test-Path config.txt)) { Copy-Item config.example.txt config.txt }
```

Open local `config.txt` and enter your valid ILMU API key after `API_KEY=`. The example file documents the optional text and Vision model settings. Never commit your real key.

Without ILMU configuration, Java scoring and financial management still work. AI explanations and screenshot scanning require the key. Foreign-currency conversion requires internet access when a usable rate is not cached.

### 3. Start the website

```powershell
java -cp build WebServer
```

Open **[localhost:8080](http://localhost:8080/)** in Chrome. Complete guided onboarding or select **Continue with saved profile** if data already exists. Use fictional information for demonstrations.

Keep the server running. Press Ctrl+C to stop it. Recompile after Java changes and hard-refresh the browser after HTML changes.

### 4. Load the Chrome extension

1. Open `chrome://extensions/` and enable Developer mode.
2. Choose **Load unpacked** and select the repository's `extension` folder.
3. Pin CentsibleSpends and check its connection to the Java backend.
4. Visit a supported checkout or use the manual assessment popup. Confirm the detected total and currency before assessment.
5. For a price displayed inside an image, scroll to the final total, close any overlapping checkout overlay, click the toolbar icon and expand **Scan checkout with ILMU**. Capture the visible checkout, preview it and approve sending it to ILMU. Review/correct the total and currency, confirm, then assess.
6. Reload the extension and refresh checkout tabs after extension changes.

The local Java backend must be running. No public hosting or Chrome Web Store publication is required.

### 5. Optional Scanner console

With the standalone server stopped:

```powershell
java -cp build Main
```

The console includes transaction management, goals, purchase assessment, forecasts, reports, ILMU questions and screenshot assessment. Option 13 starts the website server. The console screenshot scanner assumes MYR; use the website scanner for foreign-currency screenshots.

<details>
<summary><b>Automated tests and demonstration checks</b></summary>

Run from the repository root after compilation:

```powershell
java -cp build TransactionPersistenceTest
java -cp build FarihinScenarioTest
java -cp build CurrencyConverterTest
java -cp build CurrencyConverterTest --live
java -cp build VisionApiTest
```

| Test | Coverage |
| :--- | :--- |
| TransactionPersistenceTest | Mixed ledger, polymorphism, invalid inputs, save/reload, corrupt lines and assessment integration |
| FarihinScenarioTest | Behaviour profiles, adaptive forecasting, scoring, invalid data and history serialization |
| CurrencyConverterTest | Currency parsing, conversion and offline fixtures; live mode connects to Frankfurter |
| VisionApiTest | Upload validation and extraction parsing, including decimal consistency |

During development, the transaction suite reported **26 passed, 0 failed** and the adaptive scenario produced the results shown above. A live Frankfurter test successfully converted USD50 into MYR. Offline Vision parser tests do not guarantee correct extraction from every screenshot.

For a GUI demonstration, record fictional income and expenses, manage savings goals, restart and resume the saved profile, generate a monthly report, assess local and foreign prices, try the checkout overlay and scan a fictional screenshot both via the website and via the Chrome toolbar popup.

</details>

<details>
<summary><b>API reference</b></summary>

| Endpoint | Purpose |
| :--- | :--- |
| GET/POST `/api/profile` | Read or save the profile |
| GET/POST/DELETE `/api/transactions` | Manage individual ledger transactions |
| GET/POST `/api/goals` | Read or replace savings goals |
| GET `/api/dashboard` | Dashboard data, weekly expense totals and ILMU guidance |
| GET `/api/forecast` | Forecast and warning |
| POST `/api/assess` | Purchase assessment, e.g. plain text `USD 50` |
| GET `/api/report?month=2026-12` | Generate monthly TXT report |
| POST `/api/vision/finance` | Extract financial screenshot fields |
| POST `/api/vision/checkout` | Extract checkout total and currency |

The older `/api/expenses` snapshot endpoint is retained for compatibility. The website uses individual transactions. Local request checks are implemented in `ApiSecurity`.

</details>

<details>
<summary><b>Repository structure</b></summary>

```text
WIX1002-FOP-HACKATHON/
├── src/                 Java classes, server and tests
├── website/index.html   Onboarding, dashboard and Vision interfaces
├── extension/           Chrome extension
├── data/                Local profile, goals and transactions
├── reports/             Generated TXT reports and test evidence
├── assets/readme/       Branding and concept graphics
├── config.example.txt   Configuration template
└── README.md
```

</details>

---

## Privacy and limitations

- Financial records are stored locally in plain text. This is a single-user student prototype, not a production banking service.
- ILMU receives relevant financial context and screenshots submitted for scanning. Redact names, account numbers and other sensitive details first.
- Website uploads, extension captures and raw Vision replies are not retained in the application's local log. The extension keeps its preview in memory until discarded or the popup closes. The extension uses Chrome’s activeTab permission rather than automatically capturing pages. Text AI explanations can be logged locally. Never commit private logs, API keys, real financial records or screenshots.
- Forecast accuracy depends on complete and accurate records. AI explanations and extraction may be wrong.
- Automatic checkout detection is heuristic; not every layout is supported. Manual entry, website upload and user-initiated visible-tab scanning are alternatives. The scanner cannot see prices outside the visible screenshot; scroll to the final total first.
- Foreign purchases are supported, but the financial ledger itself remains in MYR.
- The application does not access bank accounts directly, execute payments or provide professional financial advice.

## Team

**Team Coders · Universiti Malaya · Track 08 — Fintech & Personal Finance**

| Member | Branch |
| :--- | :--- |
| Reynard Marsleiter Supriyanto | `rey` |
| Hafsa Zahid | `hafsa` |
| Muhammad Aimin Farihin Bin A'rif | `farihin` |
| Kefin Ramadhan Yuswandhi | `kefin` |

Coordinate changes on individual branches and review staged files for sensitive information before committing. Merge after testing.

---

<div align="center">

**CentsibleSpends.** · Learn your habits. Anticipate your needs. Know before you spend.

</div>
