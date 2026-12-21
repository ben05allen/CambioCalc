# CambioCalc development status

Last updated December 21, 2026.

See [README.md](README.md) for the project description, app usage, calculation methodology and build instructions. Update this file as development progresses, recording outstanding issues, decisions and verification results.

## Current status

Version 0.1.0 supports currency conversion cost calculations, latest and historical reference rates, offline caching, exchange rate charts, customizable cost assessment thresholds and appearance settings.

The most recent work introduced the Supporter Owl artwork and a debug-build preview of the supporter experience.

## Known issues

No outstanding bugs are currently recorded here.

## Work in progress and next priorities

The initial phone checks have passed. Additional device checks are listed below.

### Supporter Owl

CambioCalc will offer a voluntary one-time purchase that unlocks a cosmetic Supporter Owl. All calculator features remain free. The proposed US price is US$2.99, with regional pricing supplied by Google Play.

- [x] Design the Supporter Owl holding a golden heart.
- [x] Add a preview to Settings in debug builds, with simulated purchase and reset. The preview unlock changes the mascot in the calculator header and is saved locally.
- [ ] Try the preview on an Android phone. Check both purchase and thank-you states, the header owl, Light and Dark appearance, persistence after reopening and resetting the preview.
- [ ] Connect Google Play Billing and configure `supporter_owl` as a one-time, non-consumable product. Display the local price from Play, handle pending or completed purchases, acknowledge completed purchases and restore confirmed ownership after reconnecting or reinstalling. Cache confirmed ownership for offline use.
- [ ] Test actual billing using a Google Play licence tester before release.

## Testing

### Automated checks

December 21, 2026 — the debug and release builds completed successfully, along with 44 passing unit tests across 12 suites. The tests include saving and resetting the Supporter Owl preview state.

### Completed phone checks

December 21, 2026 — all five initial checks were tested on the phone and reported to work as expected.

- [x] **Calculator accuracy.** With EUR on both sides and €100 paid, received amounts of €99, €97, €95 and €101 produced costs of 1%, 3%, 5% and −1% with the expected owl assessments.
- [x] **Offline operation.** The calculator worked after force stopping and reopening the app in airplane mode. A failed refresh retained the saved rates.
- [x] **Historical rates.** Weekday, weekend and very old transaction dates produced the expected reference dates, estimated labels and unavailable-rate messages.
- [x] **Charts.** Reversing the currency pair, changing the date range and adjusting the rolling average worked as expected.
- [x] **Appearance.** Light, Dark and Device appearance settings worked and the selected preference persisted after reopening.

### Additional device checks

Results for the following scenarios have yet to be recorded. Start with an internet connection and **Latest** selected under **Transaction date**. Work through the connected checks first, so the rates and chart are saved for the offline checks.

#### Calculator and currency selection

- [ ] **Cost boundaries and zero amounts.** Select EUR for both currencies. Use the default cost thresholds of 2% and 4% (note your original settings first if you have customized them). Enter 100 in **You paid** and try the amounts below. The reference amount should be €100.00 throughout. The cost and percentage should update immediately, followed by the owl's expression when you finish editing.

  | You received | Expected cost | Expected percentage | Expected assessment |
  | --- | --- | --- | --- |
  | 100 | €0.00 | 0.00% | Competitive |
  | 98 | €2.00 | 2.00% | Fair |
  | 96 | €4.00 | 4.00% | Expensive |
  | 0 | €100.00 | 100.00% | Expensive |

- [ ] **Cross-currency calculation and switching.** Select EUR and JPY, enter €100 and leave **You received** empty. Note the reference amount in yen. Enter a received amount 1,000 yen below that reference amount. The JPY cost should be ¥1,000 (the reference amount is rounded for display). The percentage should be approximately 1,000 divided by the displayed reference amount, multiplied by 100. Switch the cost display to EUR and verify that the percentage stays the same. Tap the exchange arrows to swap the currencies and amounts. The cost should become negative. Switch back to recover the original values.
- [ ] **Validation and editing.** Try zero in **You paid**, clear **You received**, and try pasting a fractional yen amount into the JPY field. Check that invalid inputs show a message and the cost calculation waits for valid amounts. Enter valid amounts again and verify that the calculation recovers.
- [ ] **Currency pickers.** Search for USD and JPY by code or currency name. Change one currency and verify that only its amount clears. Select several different currencies and check that up to five recent selections appear in both pickers, most recent first, without duplicates. Reopen the app and check that the recent selections remain.

#### Historical rates and refresh

- [ ] **Historical date changes.** With EUR/JPY and both amounts entered, switch between an available date, an unavailable date and **Use latest**. Verify that the entered amounts are retained throughout and the calculation is restored when rates are available. Note one successfully loaded historical date for the offline check.
- [ ] **Latest rate refresh.** On the latest-rate screen, tap the Frankfurter date and note the last fetched time. Tap **Refresh rates** in a later minute, wait for the request to complete and check that the fetch time updates. When returning to the app after more than an hour, check that the cached results appear and a background refresh updates the fetch time.

#### Exchange rate history

- [ ] **Chart observation navigation.** Open the EUR/JPY chart, tap a point, then use **Previous date** and **Next date** to navigate observations. Select a point, note its date and rate, and reverse the chart's currency pair. The date should stay the same and the displayed rate should be approximately the reciprocal of the original rate. Return to the calculator and check that its selected currencies and amounts are retained.

#### Offline use

- [ ] **Saved historical rates.** While offline, select the historical date successfully loaded earlier. Check that the saved reference rates and cost are available. Choose a historical date you have never loaded. Expect a message that no saved rates are available and both entered amounts to be retained. Tap **Use latest** and check that the calculator works again.
- [ ] **Saved chart.** Open the previously loaded EUR/JPY chart while offline. Check that the chart loads and can be reversed. Tap **Refresh** and verify that a failed request leaves the existing history visible. Restore connectivity and check that manual rate and chart refreshes succeed.

#### Settings and layout

- [ ] **Cost thresholds.** With EUR on both sides, 100 paid and 97 received, the default thresholds give a cost of 3% and a Fair assessment. Change the thresholds to 4% and 6% and save. The owl should become Competitive. Enter identical thresholds and verify that saving is disabled. Reopen the app and check that the saved values persist. Restore the original thresholds when finished.
- [ ] **Appearance across screens and system changes.** Check that the calculator, chart and settings screen use the chosen appearance. Select Device and change Android's system theme to check that the app follows it. Restore your preferred settings.
- [ ] **Phone layout.** Try entering amounts with the keyboard open, scrolling to the result, and rotating the phone. Check that the controls remain accessible, the text is legible and the selected currencies, entered amounts and transaction date survive rotation.

## Open design decisions and future ideas

- Whether to add a separate fee breakdown.
- Whether to support another reference rate provider using the same calculation.
