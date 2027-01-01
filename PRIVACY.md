# Privacy Policy — BezelTV Helper

**Effective date:** 2027-01-01  
**Application:** BezelTV Helper (`dev.velkipo.bezeltv.helper`)  
**Developer:** velkipo_  
**Contact:** https://velkipo.dev/contact  
**Multilingual web policy:** https://bezeltv.app/privacy

---

## 1. Summary

**BezelTV Helper is designed with strict privacy minimization.**  
We do not collect, sell, share, or transmit personal data to external servers.

## 2. Permissions & Data Handling

- **No tracking or ads:** Zero analytics SDKs, zero proprietary Play/Firebase SDKs, zero advertising, and zero external data collection.
- **Permissions used:**
  - `AccessibilityService` (explicitly enabled by the user in Android Settings) — used solely on-device for physical remote button remapping, window redirections, and Android-based Fire OS Home override. It does not read passwords, screen content, or personal data, and can be turned off anytime.
  - `android.permission.WRITE_SECURE_SETTINGS` (**optional**, granted manually via ADB) — used solely for accessibility self-repair on supported devices.
  - **No `INTERNET` permission** — 100% offline.
- **Local storage only:** Preferences, remapping rules, and optional diagnostic logs (Developer Mode `.txt`) remain exclusively on your device. Local IPC with BezelTV enforces bidirectional `SHA-256` signing certificate verification.

## 3. Web Infrastructure, Forms & External Links

- **Cloudflare (Workers, R2, CDN & Turnstile):** Static assets, downloads, and optional web forms (such as support, contact, abuse reports, gallery submissions, and other web forms) run through Cloudflare's CDN, R2 storage, and Workers. As part of standard hosting, security, and operational diagnostics, Cloudflare may process and temporarily log technical request metadata (such as IP address, user agent, timestamps, and error/access logs). Public forms may use **Cloudflare Turnstile** and bot protection for anti-spam/anti-abuse purposes, which may set strictly necessary technical cookies (such as `cf_clearance` or `__cf_bm`).
- **External platforms:** Direct download links served via our centralized redirect service (`https://get.velkipo.dev/bezeltv-helper`) redirect to **GitHub Releases**. When you visit or download from third-party platforms linked or redirected from our projects or documentation (such as GitHub, F-Droid, etc.), those services apply their own privacy policies, cookies, and trackers outside `velkipo_`'s control.

## 4. Non-Commercial FOSS Status & European Standards

- **Non-commercial open source:** BezelTV Helper is free and open-source software maintained under `velkipo_` without monetization, user accounts, or external servers.
- **European data sovereignty & compliance:** Because no personal data is collected or stored by the app itself (and optional web forms — such as reports, contact, abuse notices, or submissions — deliver to European encrypted email on Proton), no application-level international personal data transfers take place. Even where exempt as non-commercial FOSS, `velkipo_` voluntarily aligns with **GDPR**, the **EU Cyber Resilience Act (CRA)** security practices, **UNE-EN 301 549 / EAA** accessibility standards, and open distribution (`F-Droid` Reproducible Builds + direct APK releases).

For full multilingual details and contact options, visit https://bezeltv.app/privacy.
