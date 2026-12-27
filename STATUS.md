# CambioCalc development status

Last updated December 26, 2026.

See [README.md](README.md) for the project description, app usage, calculation methodology and build instructions. Update this file as development progresses, recording outstanding issues, decisions and verification results.

## Current status

The feature/converter-home branch opens with the latest rate and a two-way converter. Check cost and View chart use the selected pair. Transaction amounts and historical dates belong to Check cost.

The Android screens share light and dark themes, page headers and panel styles. The converter and Check cost pair each amount with its currency selector. Robolectric previews covered both themes, long amounts and large text. All 81 host tests passed. Debug lint reported four version warnings and zero errors. Both debug APKs built successfully. Device review of the new layout and keyboard is pending.

Version 0.1.0 supports currency conversion cost calculations, latest and historical reference rates, offline caching, exchange rate charts, customizable cost assessment thresholds and appearance settings.

The Supporter Owl artwork and debug-build purchase preview are implemented. Google Play Billing integration is pending.

The Google Play Console developer account is set up, and all account verification checks have been completed successfully. Trader status has been declared for the planned in-app purchases.

CambioCalc has an About section with its version, legal information and support contact, and a brief disclaimer appears beneath calculation results. GitHub Pages publishes the [website](https://cambiocalc.com/) from `docs/`. The app and website share the same public repository.

## Known issues

No outstanding bugs are currently recorded here. The December 23 review identified two calculation issues that have been corrected and regression-tested. Entered amounts and unsaved threshold values retain their numeric values across locale changes, and same-currency calculations use a fixed 1:1 rate when rate data is unavailable.

## Work in progress and next priorities

The initial phone checks have passed. Additional device checks are listed below.

### Supporter Owl

CambioCalc will offer a voluntary one-time purchase that unlocks a cosmetic Supporter Owl. All calculator features remain free. The proposed US price is US$2.99, with regional pricing supplied by Google Play.

- [x] Design the Supporter Owl holding a golden heart.
- [x] Add a preview to Settings in debug builds, with simulated purchase and reset. The preview unlock changes the mascot in the calculator header and is saved locally.
- [ ] Complete a visual check of the preview on an Android phone, including the purchase and thank-you states and the header owl in Light and Dark appearance. Unlocking, resetting and persistence after reopening have passed the automated checks.
- [ ] Connect Google Play Billing and configure `supporter_owl` as a one-time, non-consumable product. Display the local price from Play, handle pending or completed purchases, acknowledge completed purchases and restore confirmed ownership after reconnecting or reinstalling. Cache confirmed ownership for offline use.
- [ ] Test actual billing using a Google Play licence tester before release.

## Proposed beta and launch roadmap

The first public release would include the existing calculator, historical rates, charts, offline caching and settings, plus the optional Supporter Owl if billing is ready. Fee breakdowns and additional rate providers can follow in later releases.

### 1. Prepare the app and Play Console (about 1–2 weeks)

- [ ] Finish the additional device checks below and the Supporter Owl preview checks above. Include at least an older supported Android device or emulator (API 26), a current Android device (API 36), large text, TalkBack, landscape, and both decimal-point and decimal-comma locales.
- [x] Set up the Google Play Console developer account (December 22, 2026). [Play Console setup](https://support.google.com/googleplay/android-developer/answer/6112435)
- [x] Complete all developer account verification checks (December 22, 2026). [Device verification](https://support.google.com/googleplay/android-developer/answer/14316361)
- [x] Set the developer account to trader status for the planned in-app purchases (December 22, 2026).
- [x] Declare the intention to offer in-app purchases (December 22, 2026), covering the planned one-time Supporter Owl purchase.
- [ ] Confirm the developer account type and creation date for the closed testing requirements.
- [x] Create CambioCalc in Play Console. The developer confirmed that App pricing shows Free on December 27, 2026. The planned optional one-time Supporter Owl purchase keeps all calculator features free.
- [ ] Confirm the registered package name in Play Console matches `app.cambiocalc`.
- [x] Select English (US) as the default Play Store listing language.
- [ ] Confirm CambioCalc's app-level trader declaration and any required self-certification, and provide the [published Terms of Service URL](https://cambiocalc.com/legal/terms.html) in Play Console. [Trader status guidance](https://support.google.com/googleplay/android-developer/answer/17594752)
- [ ] Begin recruiting around 15–20 Android users with Google accounts who can actively test and remain opted in for two weeks. Aim for a mix of devices, countries and experience with currency exchange.
- [x] Generate the CambioCalc upload key outside the repository and build a signed release Android App Bundle (AAB). The initial internal testing bundle was signed and validated on December 24, 2026. See [Internal testing build](#internal-testing-build).
- [ ] Back up the upload keystore and its password securely to a separate location, and configure Play App Signing in Play Console when uploading the first release. Increment `versionCode` for each subsequent Play upload. The current `targetSdk` is 36. [App signing](https://developer.android.com/studio/publish/app-signing) · [Target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878)
- [ ] Confirm the Supporter Owl launch decision. If included, set up the merchant payments profile and `supporter_owl` product, then implement Play Billing using a supported version. Monetized developer accounts display their full registered address on Google Play. [Account information](https://support.google.com/googleplay/android-developer/answer/13628312) · [Billing library requirements](https://developer.android.com/google/play/billing/deprecation-faq)
- [x] Add an About section in Settings with the installed app version, privacy policy, Terms of Service and support contact (`bnln@tb.pro`). Add a brief reference-rate disclaimer beneath calculation results.
- [x] Publish the [Privacy Policy](https://cambiocalc.com/legal/privacy.html) and [Terms of Service](https://cambiocalc.com/legal/terms.html) on the public website, with bundled copies for offline in-app reading. Verify the public HTTPS pages. The privacy policy describes on-device calculations, local data and caches, Frankfurter requests and website hosting. [Frankfurter FAQ](https://frankfurter.dev/#faq) · [Privacy policy requirements](https://support.google.com/googleplay/android-developer/answer/9859455)
- [ ] Add the published privacy policy URL and support email to Play Console, and check the privacy policy and Data safety answers against the final Play Billing implementation before its release.
- [ ] Complete the Play Console app content forms, including Data safety, financial features, target audience, content rating, ads and app access. Assess the calculator under the financial features declaration and describe the daily reference-rate estimates accurately. [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469) · [Financial features declaration](https://support.google.com/googleplay/android-developer/answer/13849271)
- [ ] Prepare the English store listing with its public support contact, descriptions, 512 × 512 owl icon, 1024 × 500 feature graphic and phone screenshots showing the calculator, historical rates, charts and settings. Choose initial distribution countries. [Listing assets](https://support.google.com/googleplay/android-developer/answer/9866151)

### 2. Internal testing (within the preparation period)

- [x] December 27, 2026 — the developer reported that internal testing went well overall and settings persisted after the update to `0.1.2` (version code `3`).
- [ ] Verify a fresh install on a tester's phone. Check cached rates during the next beta update.
- [ ] Run the host and device tests, Android lint and the Play pre-launch report against the release candidate. Fix significant findings and repeat affected device checks.
- [ ] If billing is included, use Play licence testers to check localized pricing, successful and declined payments, cancellation, pending payments that complete or fail, acknowledgment, duplicate purchase prevention, reinstall/restore, offline ownership, refund/revocation and Play unavailability. The calculator should remain usable throughout. [Billing test guide](https://developer.android.com/google/play/billing/test)

- [x] Enable R8 optimization, obfuscation and resource shrinking for release builds. The signed 0.1.1 (version code 2) rebuild uses `https://cambiocalc.com/` and reduced uncompressed DEX from 17,910,284 to 2,141,440 bytes. Signature checks, bundletool validation and 72 host tests passed. Release lint reported four warnings and zero errors.
- [x] Verify HTTPS for the homepage, www redirect and both online legal documents for build 2.
- [ ] Test the optimized app on devices and check the DEX metrics in Play Console. Play Console reported DEX optimization and obfuscation warnings for the initial internal bundle. It contains about 17.9 MB of uncompressed DEX code. From February 15, 2027, Google Play requires apps above its 10 MB DEX threshold to meet the applicable 25% optimization, shrinking and obfuscation thresholds. Check the resulting metrics in App bundle explorer before production. [Google Play product requirements](https://support.google.com/googleplay/android-developer/answer/18852573) · [R8 configuration](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization)

- [ ] Review native debug symbol availability with the next dependency update. Play Console warned that the initial AAB contains native code without a debug symbols file. The only native library is AndroidX Graphics Path 1.0.1 (`libandroidx.graphics.path.so`), supplied through the app dependencies. The original library binaries for all four ABIs are already stripped and lack full symbol tables and debug sections. CambioCalc has no app-owned native code. Configure release native debug symbol collection if usable symbols become available. [Native symbol guidance](https://developer.android.com/build/include-native-symbols)

### 3. Closed beta (at least 14 days for a new personal account)

- [ ] Promote the tested `0.1.2` bundle to closed testing after reviewing Play Console findings. Ask internal testers moving to the closed track to opt out of internal testing before opting in to closed testing. [Testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334)
- [ ] Before the next beta update, load rates and a chart while online. After updating, enable airplane mode before opening CambioCalc and check that the saved rates and chart are available.
- [ ] Publish the closed testing build and share its opt-in link, quick-start instructions and feedback channel. Ask testers to report device and Android version, app version, steps, expected/actual result and screenshots with sample amounts where possible.
- [ ] Ask testers to try calculations using provider quotes or past transactions, currency switching, historical dates, charts, intermittent connectivity, different settings and the Supporter Owl if included. Collect first-use feedback on the meaning of the cost and owl assessment.
- [ ] Review feedback during the test, fix defects, release updated bundles to the same track, and record fixes and retest results in this file.
- [ ] For personal developer accounts created after November 13, 2023, maintain at least 12 continuously opted-in testers for the full preceding 14 days and retain evidence of active testing and feedback. Apply for production access once eligible. Google says access review typically takes up to seven days and can take longer. [Closed testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465)

### 4. Production release (allow another 1–2 weeks for reviews)

- [ ] Verify the launch candidate on the closed track with no unresolved critical crashes, calculation errors, lost purchases or inaccessible core workflows. Run the final automated checks and review Play pre-launch findings.
- [ ] Set the public release version to `1.0.0` (proposed), increment `versionCode`, test the signed bundle and promote that tested bundle to production. Record the Git commit/tag, version, release notes and build artifact. Submit for review after confirming the final listing, declarations, pricing and countries.
- [ ] Once approved and published, install from the public listing using a regular Google account. Verify startup, rates, calculations, offline behavior, appearance and the live purchase path if included. Allow for app review taking up to seven days or longer in exceptional cases. [Publishing guidance](https://support.google.com/googleplay/android-developer/answer/9859751)
- [ ] Monitor Play Console Android vitals, ratings, support feedback, billing issues and [Frankfurter service status](https://frankfurter.instatus.com/) during the first week. Prepare a higher-version-code corrective release if needed, and use staged rollouts for future updates. [Staged rollout guidance](https://support.google.com/googleplay/android-developer/answer/6346149)

The working estimate from December 22 is four to six weeks to launch, aiming for late January or early February 2027 if tester recruitment, billing and reviews proceed smoothly. Timing depends on the developer account and whether the Supporter Owl is included in the first public release.

## Internal testing build

December 24, 2026 — the first signed Android App Bundle is ready for upload to the internal testing track.

| Item | Value |
| --- | --- |
| Package | `app.cambiocalc` |
| Version | `0.1.0` (version code `1`) |
| Equivalent source commit | `d5a74f6f8076b7b9e01d67e3a585ca29d6d92767` |
| Source tree | `cc19f00fb1fd12e7961a1bdbce0d5bc4f48d69c9` |
| Artifact | `CambioCalc-0.1.0-v1-internal.aab` |
| SHA-256 | `82e882b21d29cada48bff04bd60278c4935269b13ae930c76a33540d2a511078` |

The source commit was rewritten to normalize author email metadata after building the bundle. Its tree is identical to the original source tree, and the original build commit reference is recorded in the private release archive.

The bundle signature and bundletool validation passed. Bundletool generated a universal APK with the expected package and version, verified APK signatures and 16 KB alignment for all packaged native libraries. The host tests and release lint also passed. Google Play Billing is pending and the release build hides the Supporter Owl purchase preview.

The upload keystore, password and signed bundle are stored outside the repository. The upload certificate is available separately for Play Console.

December 24, 2026 — version `0.1.1` (version code `2`) fixes the inline links in the in-app Privacy Policy and Terms of Service. `CambioCalc-0.1.1-v2-internal.aab` is signed with the same upload key and passed bundle validation. All 72 host tests passed, and release lint reported zero errors and 12 warnings. Rollout to Internal testing is pending Play Console access.

## Testing

### Automated checks

December 21, 2026 — the debug and release builds completed successfully, along with 44 passing unit tests across 12 suites. The tests include saving and resetting the Supporter Owl preview state.

December 22, 2026 — 65 host tests pass across 15 suites, including 21 new Compose UI checks. The shared scenarios run in Robolectric on an English (US) phone, a German (Germany) phone with 150% text size, and a tablet. The debug, release and Android test APKs build successfully, and Android lint reports no errors.

December 22, 2026 — 68 host tests pass after adding the calculation disclaimer and About screens, including the new legal document and support navigation scenario on all three host profiles. The debug, release and Android test APKs build successfully, and lint reports no errors. The bundled privacy policy and terms match the published website documents.

December 23, 2026 — the final review passed 68 host tests and all nine Android 8 device scenarios. After correcting the two calculation issues, 70 host tests passed in both debug and release variants (with the release-specific check that the Supporter Owl preview is hidden). The release APK and Android test APK built successfully, and release lint reported zero errors and 12 SDK and dependency version warnings.

December 24, 2026 — all 71 host tests passed in the debug and release variants after adding the unsaved threshold locale regression test. All nine Android 8 device tests passed again on a clean software-emulated phone. The large-text and rotation test now waits for the resumed calculator window after a configuration change. Earlier visibility failures coincided with a System UI not responding dialog on the emulator.

- [x] Run the eight applicable device scenarios on Android 8.0 (API 26). All passed on a software-emulated phone, including cached historical rates and charts, currency selection, settings, Supporter Owl preview, large text and rotation. The connected Gradle test task also passed the calculation boundary case with the shared suite.
- [x] The About and disclaimer scenario passed on the API 26 emulator during the December 23 review.
- [ ] Run the Gradle-managed device group on API 27, API 32, API 36 and the API 36 tablet. The local account currently lacks access to hardware virtualization (`/dev/kvm`). The English/German app-locale switching test runs on API 33 and later.

Commands and setup are documented in the [README](README.md#automated-device-tests), including Firebase Test Lab for wider coverage on physical devices. The automated checks use saved sample rates. The remaining device checklist includes live network and refresh checks, keyboard usability, TalkBack and visual review.

### Completed phone checks

December 21, 2026 — all five initial checks were tested on the phone and reported to work as expected.

- [x] **Calculator accuracy.** With EUR on both sides and €100 paid, received amounts of €99, €97, €95 and €101 produced costs of 1%, 3%, 5% and −1% with the expected owl assessments.
- [x] **Offline operation.** The calculator worked after force stopping and reopening the app in airplane mode. A failed refresh retained the saved rates.
- [x] **Historical rates.** Weekday, weekend and very old transaction dates produced the expected reference dates, estimated labels and unavailable-rate messages.
- [x] **Charts.** Reversing the currency pair, changing the date range and adjusting the rolling average worked as expected.
- [x] **Appearance.** Light, Dark and Device appearance settings worked and the selected preference persisted after reopening.

### Additional device checks

The automated results above cover the calculation and settings checks marked complete below, including the Android 8 emulator run and current host tests with fixed sample rates. For the remaining live checks, start with an internet connection and **Latest** selected under **Transaction date**. Work through the connected checks first, so the rates and chart are saved for the offline checks.

#### Calculator and currency selection

- [x] **Cost boundaries and zero amounts.** Select EUR for both currencies. Use the default cost thresholds of 2% and 4% (note your original settings first if you have customized them). Enter 100 in **You paid** and try the amounts below. The reference amount should be €100.00 throughout. The cost and percentage should update immediately, followed by the owl's expression when you finish editing.

  | You received | Expected cost | Expected percentage | Expected assessment |
  | --- | --- | --- | --- |
  | 100 | €0.00 | 0.00% | Competitive |
  | 98 | €2.00 | 2.00% | Fair |
  | 96 | €4.00 | 4.00% | Expensive |
  | 0 | €100.00 | 100.00% | Expensive |

- [x] **Cross-currency calculation and switching.** Select EUR and JPY, enter €100 and leave **You received** empty. Note the reference amount in yen. Enter a received amount 1,000 yen below that reference amount. The JPY cost should be ¥1,000 (the reference amount is rounded for display). The percentage should be approximately 1,000 divided by the displayed reference amount, multiplied by 100. Switch the cost display to EUR and verify that the percentage stays the same. Tap the exchange arrows to swap the currencies and amounts. The cost should become negative. Switch back to recover the original values.
- [ ] **Validation and editing.** Try zero in **You paid**, clear **You received**, and try pasting a fractional yen amount into the JPY field. Check that invalid inputs show a message and the cost calculation waits for valid amounts. Enter valid amounts again and verify that the calculation recovers.
- [ ] **Currency pickers.** Search for USD and JPY by code or currency name. Change one currency and verify that only its amount clears. Select several different currencies and check that up to five recent selections appear in both pickers, most recent first, without duplicates. Swap the currencies, close the app and reopen it. Verify that the paid and received currencies retain their swapped positions and that the recent selections remain.

#### Historical rates and refresh

- [ ] **Historical date changes.** With EUR/JPY and both amounts entered, switch between an available date, an unavailable date and **Use latest**. Verify that the entered amounts are retained throughout and the calculation is restored when rates are available. Note one successfully loaded historical date for the offline check.
- [ ] **Latest rate refresh.** On the latest-rate screen, tap the date beside **Source date** and note the last fetched time. Tap **Refresh** in a later minute, wait for the request to complete and check that the fetch time updates. When returning to the app after more than an hour, check that the cached results appear and a background refresh updates the fetch time.

#### Exchange rate history

- [ ] **Chart observation navigation.** Open the EUR/JPY chart, tap a point, then use **Previous date** and **Next date** to navigate observations. Select a point, note its date and rate, and reverse the chart's currency pair. The date should stay the same and the displayed rate should be approximately the reciprocal of the original rate. Return to the calculator and check that its selected currencies and amounts are retained.

#### Offline use

- [ ] **Saved historical rates.** While offline, select the historical date successfully loaded earlier. Check that the saved reference rates and cost are available. Choose a historical date you have never loaded. Expect a message that no saved rates are available and both entered amounts to be retained. Tap **Use latest** and check that the calculator works again.
- [ ] **Saved chart.** Open the previously loaded EUR/JPY chart while offline. Check that the chart loads and can be reversed. Tap **Refresh** and verify that a failed request leaves the existing history visible. Restore connectivity and check that manual rate and chart refreshes succeed.

#### Settings and layout

- [x] **Cost thresholds.** With EUR on both sides, 100 paid and 97 received, the default thresholds give a cost of 3% and a Fair assessment. Change the thresholds to 4% and 6% and save. The owl should become Competitive. Enter identical thresholds and verify that saving is disabled. Reopen the app and check that the saved values persist. Restore the original thresholds when finished.
- [ ] **Appearance across screens and system changes.** Check that the calculator, chart and settings screen use the chosen appearance. Select Device and change Android's system theme to check that the app follows it. Restore your preferred settings.
- [ ] **Phone layout.** Try entering amounts with the keyboard open, scrolling to the result, and rotating the phone. Check that the controls remain accessible, the text is legible and the selected currencies, entered amounts and transaction date survive rotation.

## Open design decisions and future ideas

- Whether to add a separate fee breakdown.
- Whether to support another reference rate provider using the same calculation.
