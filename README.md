<div align="center">

<img src="assets/readme/hero.png" alt="CentsibleSpends — Know before you spend. Learn, Predict, Evaluate." width="100%">

### Your balance tells you what you have. Your habits reveal what you might need.

A student-focused financial assistant designed to learn how you spend,<br>
predict what comes next, and help you decide whether a purchase makes sense.

`JAVA` &nbsp; `ILMU AI` &nbsp; `CHROME EXTENSION` &nbsp; `HACKATHON PROTOTYPE`

[The difference](#what-makes-us-different) · [See it in action](#adaptive-spending-intelligence) · [Features](#core-features) · [Get started](#getting-started) · [Team](#team)

<sub>Universiti Malaya · WIX1002 Fundamentals of Programming Hackathon · 2026/2027 · Track 08</sub>

</div>

---

## What makes us different

**A spending tracker tells you where your money went. CentsibleSpends is designed to help you anticipate where it may go next.**

Instead of treating every student as having the same financial routine, it uses an evolving spending profile to guide forecasts, warnings and purchase decisions.

<table>
<tr>
<td width="33%" valign="top" align="center">
<h3>🧠 LEARN</h3>
<b>Your habits, not just totals.</b>
<p>Recognise when and how you spend from your own financial records.</p>
</td>
<td width="33%" valign="top" align="center">
<h3>📈 PREDICT</h3>
<b>Warnings before shortfalls.</b>
<p>Estimate what you may still need to spend, even when you aren't shopping.</p>
</td>
<td width="33%" valign="top" align="center">
<h3>🛒 EVALUATE</h3>
<b>Affordability beyond price.</b>
<p>Assess a specific purchase against your future expenses and goals.</p>
</td>
</tr>
</table>

| A tracking-only workflow | The CentsibleSpends approach |
| :--- | :--- |
| Categorises what you've spent | **Builds an individual behavioural profile** |
| Shows what remains today | **Forecasts what may remain at month-end** |
| Reviews past spending | **Highlights potential risks ahead of time** |
| Checks whether you can pay | **Assesses whether the purchase fits your financial outlook** |

<sub>Comparison of design approaches, not a claim that other finance products lack these capabilities.</sub>

> [!NOTE]
> **Hackathon prototype.** The website, checkout overlay and Java server are connected. Adaptive forecasting, warnings, scoring, data persistence and ILMU API integration are under development. The following examples illustrate the intended experience.

---

## Adaptive spending intelligence

### 01 · Learn — A profile that grows with you

Some students spend most of their money early in the month. Others spend more towards the end. CentsibleSpends aims to recognise those patterns rather than rely on a fixed monthly budget alone.

<div align="center">

<img src="assets/readme/spending-patterns.png" alt="December example: Student A starts with RM1,600 and spends RM800; Student B starts with RM1,050 and spends RM250. Both have RM800 on 16 December. Forecast expenses are RM200 and RM750. After RM200 headphones, projected month-end balances are RM400 and minus RM150." width="100%">

</div>

<div align="center">

**Same balance. Same purchase. Different financial realities.**

</div>

On 16 December, both students have RM800. Based on previously learned habits, Student A is forecast to need RM200 for the rest of the month, while Student B may need RM750. The same RM200 purchase leaves A with a projected **RM400 surplus** and B with a **RM150 shortfall**.

<details>
<summary><b>View the complete December calculation</b></summary>

| December timeline | Student A | Student B |
| :--- | ---: | ---: |
| Opening funds — 1 Dec | RM1,600 | RM1,050 |
| Recorded expenses — 1–15 Dec | −RM800 | −RM250 |
| **Balance — 16 Dec** | **RM800** | **RM800** |
| Predicted expenses — 16–31 Dec | −RM200 | −RM750 |
| Projected balance without purchase | RM600 | RM50 |
| Additional headphones purchase | −RM200 | −RM200 |
| **Projected balance — 31 Dec** | **RM400** | **−RM150** |

</details>

<sub>Fictional example. No additional income or separately reserved funds. First-half spending is already reflected in the current balance; the forecast excludes the proposed purchase.</sub>

<details>
<summary><b>How the adaptive learning works</b></summary>

- **Initial profile:** onboarding and a questionnaire establish estimated spending habits before enough history is available.
- **Learn from real records:** dated expenses reveal spending timing, categories and patterns across months.
- **Refine the forecast:** the proposed weighted-average approach prioritises recent, sufficiently complete records.
- **Close the feedback loop:** compare past predictions with actual expenses and incorporate confirmed records into future estimates.

Missing records do not mean zero spending. Monthly totals alone cannot reveal spending timing. The illustration follows one month, but learning can use multiple months. Java updates its financial estimates; the ILMU language model is not retrained.

</details>

---

## Predictive financial insights

### 02 · Predict — Be warned while there's still time to act

Your financial outlook shouldn't depend on whether you're shopping. The planned dashboard uses your profile, commitments and savings to flag potential problems before money runs short.

<table>
<tr>
<td width="50%" valign="top">
<b>📊 Spending behaviour</b><br><br>
“Your records suggest you spend more towards the end of the month.”
</td>
<td width="50%" valign="top">
<b>⚠️ Early financial warning</b><br><br>
“You may have only RM50 left at month-end before any additional purchases.”
</td>
</tr>
<tr>
<td valign="top">
<b>🎯 Savings protection</b><br><br>
“Your reserved savings are excluded from your discretionary budget.”
</td>
<td valign="top">
<b>🔄 Changing outlook</b><br><br>
“Your recent expenses suggest higher spending over the coming weeks.”
</td>
</tr>
</table>

<sub>Illustrative planned dashboard insights, not live application outputs or guaranteed forecasts.</sub>

---

## Predictive purchase scoring

### 03 · Evaluate — You can buy it. But can you afford it?

The same financial intelligence becomes a **personalised 0–100 affordability score** when a student considers buying something. Enter a price manually on the website or use the Chrome extension at a supported online checkout — before payment.

<div align="center">

<img src="assets/readme/checkout-score.png" alt="Separate illustrative checkout concept: RM199 headphones, RM250 available budget, RM51 remaining, RM300 protected savings, preliminary score 20 out of 100." width="100%">

</div>

The assessment considers available funds, protected savings, unpaid commitments, forecast expenses (without double-counting) and the proposed price.

> **Java calculates. ILMU explains. The student decides.**

ILMU is intended to explain the Java assessment in everyday language, not invent the score. If AI is unavailable, the Java assessment is designed to remain useful. Only a confirmed purchase becomes an expense record.

<sub>The graphic is a separate fictional budget-only concept; its 20/100 score is not the final predictive formula or a score for either student above.</sub>

---

## Core features

One financial system, with different ways to use it.

<table>
<tr>
<td width="50%" valign="top">
<b>💻 Personal finance dashboard</b><br>
Manage income, dated expenses, balances, categories and financial insights in one place.
</td>
<td width="50%" valign="top">
<b>🎯 Multiple savings goals</b><br>
Set individual targets, track progress and protect funds already reserved for goals.
</td>
</tr>
<tr>
<td valign="top">
<b>🧾 Smart onboarding</b><br>
Establish the initial financial profile and spending habits through guided setup.
</td>
<td valign="top">
<b>🛍️ Browser purchase assistant</b><br>
Detect supported checkouts and bring personal financial context to shopping.
</td>
</tr>
<tr>
<td valign="top">
<b>✨ ILMU-powered explanations</b><br>
Make financial predictions and assessments easier to understand.
</td>
<td valign="top">
<b>📁 Local records &amp; reports</b><br>
Retain financial history across sessions and generate spending summaries.
</td>
</tr>
</table>

<sub>Intended feature set. See the development roadmap for implementation status. A Scanner-based console will share the same Java engine.</sub>

## How it works

<div align="center">

**Record → Learn → Predict → Warn or Evaluate → Record again**

</div>

The website, extension and planned console interface share a Java financial engine. Financial warnings operate independently of shopping; purchase evaluation uses the same forecasts when needed.

<details>
<summary><b>Explore the system workflow</b></summary>

```mermaid
flowchart TD
    A[Financial onboarding] --> B[Initial spending profile]
    A --> C[Funds, commitments and savings]
    D[Record income or confirmed expense] --> C
    D -->|Dated expense history| B
    B --> E[Learn and forecast remaining expenses]
    C --> F[Project month-end balance]
    E --> F
    F --> G[Dashboard outlook and proactive warnings]
    G -->|Continue tracking| D
    H[Manual price or Chrome checkout] --> I[Optional Java affordability check]
    F --> I
    I --> J[Score and financial warning]
    J --> K[ILMU explanation when available]
    J --> L[Student decision]
    K --> L
    L -->|Confirmed purchase only| D
    style B fill:#244d40,stroke:#82b39d,color:#ffffff
    style E fill:#244d40,stroke:#82b39d,color:#ffffff
    style I fill:#244d40,stroke:#82b39d,color:#ffffff
    style G fill:#594825,stroke:#d4aa65,color:#ffffff
```

All core financial calculations, business rules, data management and AI communication are designed to stay in Java. The website and extension handle user interaction. Only confirmed purchases enter the financial ledger.

</details>

<details>
<summary><b>Technology and sustainability</b></summary>

| Component | Technology |
| --- | --- |
| Financial logic and forecasting | Java 25 |
| Backend | Java HTTP Server |
| Website | HTML, CSS, JavaScript |
| Extension | Chrome Manifest V3 |
| AI explanations | ILMU API via AIHelper |
| Data and reports | Local text files |
| Collaboration | Git & GitHub |

The planned Java backend uses an abstract `Transaction` parent class with `Income` and `Expense` subclasses. Both override `getBalanceImpact()` so the financial engine can process transactions polymorphically through a plain `Transaction[]` array with a separate counter. Custom exception handling will validate financial records and handle invalid inputs safely.

**SDG 4 — Quality Education:** develop financial literacy by helping students understand spending habits and the consequences of everyday decisions.  
**SDG 12 — Responsible Consumption and Production:** encourage more deliberate consumption by showing the possible financial impact of purchases before payment.

</details>

---

## Getting started

**Requirements:** Java JDK 25 · Git · VS Code with Extension Pack for Java · Google Chrome.

<details>
<summary><b>First-time setup and branch configuration</b></summary>

### 1. Install the tools

Java JDK 25, Git, Visual Studio Code (with Extension Pack for Java), and Google Chrome. Check your installation in PowerShell:

```powershell
java -version
javac -version
git --version
```

### 2. Clone the repository

Skip this if you've already cloned the project. Make sure your GitHub account has access to the private repository.

```powershell
git clone https://github.com/reyfrommars/WIX1002-FOP-HACKATHON.git
cd WIX1002-FOP-HACKATHON
code .
```

### 3. Switch to your branch

```powershell
git fetch --prune origin
git branch -a
```

| Member | Command |
| --- | --- |
| Reynard | `git switch rey` |
| Hafsa | `git switch hafsa` |
| Farihin | `git switch farihin` |
| Kefin | `git switch kefin` |

If your local branch still ends with `-dev`, check with Reynard before renaming or deleting anything. Press `q` if the branch listing opens in a pager.

Once you're on your own branch and your working tree is clean:

```powershell
git branch --show-current
git status
git pull origin main
```

<details>
<summary>Git asks how to reconcile divergent branches?</summary>

Use merging as the default in this repository:

```powershell
git config pull.rebase false
git pull origin main
```

If you encounter conflicts, coordinate with the team before resolving them.

</details>

</details>

### Backend quick reference

| Command (from the repository root) | What it does |
| --- | --- |
| `java src/WebServer.java` | Website + API on localhost:8080 (reloads `data/*.txt` on startup) |
| `java src/Main.java` | Scanner console menu (option 13 also starts the website) |
| `java src/TransactionPersistenceTest.java` | Mixed Income/Expense save + reload test, writes `reports/transaction_test_evidence.txt` |

On JDK 21 or older, compile first: `javac -d out src/*.java`, then `java -cp out WebServer` (or `Main`).

**ILMU:** copy `config.example.txt` to `config.txt` and put your key after `API_KEY=`. Without a key the app still works and shows the Java assessment only. Replies that are shown are logged in `ai_log.txt`.

| Endpoint | Purpose |
| --- | --- |
| `GET/POST /api/profile` | Onboarding profile (website text format) |
| `POST /api/expenses` | Website expense list |
| `GET/POST/DELETE /api/transactions` | Income and expenses (`type=income` or `type=expense`, `amount=`, `date=`, `category=`, `essential=`, `source=`) |
| `GET/POST /api/goals` | Savings goals (`goal=name\|target\|saved`) |
| `GET /api/dashboard`, `GET /api/forecast` | Outlook, month-end projection and warning, ILMU explanation |
| `POST /api/assess` | Affordability score + ILMU explanation |
| `GET /api/report?month=2026-12` | Writes `reports/report_2026-12.txt` |

Only requests from this computer's website or the CentsibleSpends extension are accepted (see `ApiSecurity`).

### Website

In PowerShell, from the repository root:

```powershell
java src/WebServer.java
```

Open **[localhost:8080](http://localhost:8080/)** in Chrome and click **Test Java Connection**. You should see:

```text
CentsibleSpends backend is working!
```

Keep the server running. Press `Ctrl + C` to stop it. Restart after Java changes; refresh the browser after changing the current HTML page. The startup command may change as Java classes are integrated.

### Chrome extension

1. Open `chrome://extensions/` and enable Developer mode.
2. Click **Load unpacked** and select the repository's `extension` folder.
3. Pin CentsibleSpends, open its popup and click **Test Java Connection**.
4. Reload the extension when its files change.

The Java backend must be running locally. No public hosting or Chrome Web Store publication is needed for this development version.

<details>
<summary><b>Project directory</b></summary>

```text
WIX1002-FOP-HACKATHON/
├── src/                 Java backend
│   ├── Main.java
│   └── WebServer.java
├── website/             Onboarding and dashboard
├── extension/           Chrome extension
├── demo-store/          Checkout testing
├── data/                Local financial records
├── reports/             Generated reports
├── assets/readme/       README graphics
├── .gitignore
├── config.example.txt
└── README.md
```

Empty directories may not appear after cloning; Git does not track empty folders.

</details>

<details>
<summary><b>Contributing and Git workflow</b></summary>

Work on your assigned branch, not `main`. Before starting, save or commit existing changes and confirm that your working tree is clean:

```powershell
git branch --show-current
git status
git pull origin main
```

After making and testing your changes:

```powershell
git status
git diff
git add .
git diff --cached
```

Review the staged files for secrets or private data before committing:

```powershell
git commit -m "Describe your changes"
```

Push to your own branch:

| Member | Command |
| --- | --- |
| Reynard | `git push origin rey` |
| Hafsa | `git push origin hafsa` |
| Farihin | `git push origin farihin` |
| Kefin | `git push origin kefin` |

Discuss shared class and method changes before editing them. Coordinate merges into `main`, and never force push or overwrite another member's work.

</details>

---

## Development roadmap

The prototype foundations are in place. The next milestone is integrating the adaptive financial engine, forecasts, score and ILMU API. Expand each stage for the full checklist.

<details>
<summary><b>Implemented prototype foundations</b></summary>

- [x] GitHub setup and Java environment
- [x] Java HTTP server foundation
- [x] Four-stage financial onboarding interface
- [x] Multiple savings goals interface
- [x] Spending behaviour questionnaire
- [x] Financial dashboard interface
- [x] Expense recording interface
- [x] Cross-website checkout detection prototype
- [x] Automatic checkout amount extraction
- [x] Checkout assessment overlay
- [x] Chrome extension-to-Java communication
- [x] Java checkout amount validation
- [x] Initial ILMU Playground testing

</details>

<details>
<summary><b>In development</b></summary>

- [ ] Java financial management classes
- [ ] Transaction inheritance and polymorphism
- [ ] Custom financial exception handling
- [ ] Adaptive spending profiles and expense forecasting
- [ ] Dashboard-based proactive financial warnings
- [ ] Affordability scoring algorithm
- [ ] Affordability score visualisation
- [ ] Manual website purchase assessment
- [ ] Permanent financial data storage
- [ ] Scanner-based console menu
- [ ] ILMU API integration and personalised explanations
- [ ] Financial reports
- [ ] Complete frontend-to-backend integration

</details>

<details>
<summary><b>Planned enhancements</b></summary>

- [ ] AI-assisted checkout amount detection
- [ ] Manual assessment through the extension popup
- [ ] Screenshot-assisted financial onboarding
- [ ] International currency support
- [ ] Expanded cross-website compatibility

</details>

<details>
<summary><b>Final delivery</b></summary>

- [ ] End-to-end testing
- [ ] Rubric compliance verification
- [ ] Project report and UML diagram
- [ ] Demonstration video
- [ ] Final submission

</details>

<details>
<summary><b>Privacy and API security</b></summary>

Keep the ILMU API key in local `config.txt` (see `config.example.txt`). Never commit credentials, real financial records, screenshots or private AI logs. Use fictional data for development. Financial records are intended to stay local; send only necessary information to ILMU with user consent. The application does not access bank accounts or execute transactions.

</details>

<details>
<summary><b>Limitations</b></summary>

This is a student-developed prototype. Forecasts depend on the quality and completeness of the provided data. Unexpected expenses and changes in spending habits can affect results. New users start with estimated profiles, and checkout support is limited to selected pages or manual entry. The score is not a credit score or a validated professional financial assessment.

</details>

## Team

**Team Coders · Universiti Malaya · Track 08 — Fintech & Personal Finance**

| Member | Branch |
| --- | --- |
| Reynard Marsleiter Supriyanto | `rey` |
| Hafsa Zahid | `hafsa` |
| Muhammad Aimin Farihin Bin A'rif | `farihin` |
| Kefin Ramadhan Yuswandhi | `kefin` |

---

<div align="center">

**CentsibleSpends.** · Learn your habits. Anticipate your needs. Know before you spend.

</div>
