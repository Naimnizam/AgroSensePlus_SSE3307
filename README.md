AgroSense+ 🌱

An **IEEE 830 SRS-compliant**, multi-screen agricultural decision-support desktop prototype built with **JavaFX** and **Maven**. Designed for smallholder farmers and field agronomists, AgroSense+ combines AI-assisted crop diagnosis, high-contrast outdoor accessibility, multilingual localization, and offline SMS fallback into a modular desktop architecture.

## ✨ Key Features

- **9-Screen Interactive Workflow:** Complete end-to-end user journey spanning onboarding, farm dashboard, AI crop disease diagnosis, Agronomist review portal, treatment tracking, and system settings.
- **Multilingual Localization (4 Languages):** Full UI support for **English (EN)**, **Bahasa Melayu (BM)**, **Mandarin Chinese (ZH)**, and **Tamil (TA)** to serve diverse agricultural communities.
- **Outdoor Sunlight Accessibility Mode:** Dynamic theme switching between `standard.css` and high-contrast `sunlight.css` for clear screen readability in direct field sunlight.
- **AI-Assisted Diagnosis & Safety Guardrails:** Simulated leaf/crop pathology scanning paired with built-in **Pre-Harvest Interval (PHI)** and chemical handling safety warnings.
- **Agronomist Verification Portal:** Dedicated dark-green expert review interface for validating AI diagnoses and issuing verified treatment plans.
- **Offline SMS Fallback:** Resilient low-connectivity mode enabling critical alerts and diagnostic summaries to queue and dispatch via SMS when mobile data is unavailable.
- **Voice Command & Persistence Support:** Hands-free navigation triggers and local state persistence models engineered for seamless future migration to cloud/mobile backends.

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java (JDK 21+) |
| **UI Framework** | JavaFX 21 |
| **Styling** | Custom JavaFX CSS (`standard.css`, `sunlight.css`) |
| **Build & Dependency Management** | Apache Maven (`pom.xml`) |
| **Requirements Specification** | IEEE Std 830-1998 (Software Requirements Specification) |

## 📂 Project Structure
AgroSensePlus_SSE3307/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/quadcore/
│       │       ├── AgroSenseApp.java   # Main JavaFX application, 9-screen UI & state logic
│       │       └── Launcher.java       # Modular entry-point wrapper for JavaFX runtime
│       └── resources/
│           ├── standard.css            # Default indoor/office theme
│           └── sunlight.css            # High-contrast outdoor sunlight theme
├── .gitignore
├── pom.xml                             # Maven configuration & JavaFX dependencies
└── README.md
