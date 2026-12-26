# CambioCalc

CambioCalc is a free native Android calculator for estimating the cost of a currency conversion. It compares a provider’s quote or a completed transaction with a Frankfurter reference rate. The project is a way to learn Android development by building a complete app with Kotlin and Jetpack Compose.

See [STATUS.md](STATUS.md) for development progress, known issues and planned work.

## Run the app

Open this folder in Android Studio with JDK 17, Android SDK 36 and Android SDK Build Tools 36.0.0 installed. Run the `app` configuration on an emulator or device running Android 8.0 or newer. From the command line, the Gradle wrapper builds the debug APK and runs the calculator tests.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

CambioCalc opens with EUR and JPY on first use and remembers the last currency pair in order. Enter an amount in either field to convert it at the latest available reference rate. Tap the arrows to swap the currencies and their amounts. Choose **Check cost** to compare an actual exchange against the reference rate. The worked example below uses a fixed rate to illustrate the math.

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Build a signed release bundle

Increment `versionCode` in `app/build.gradle.kts` for each new Play upload and run `./gradlew :app:bundleRelease`. The unsigned bundle is generated at `app/build/outputs/bundle/release/app-release.aab`.

Keep the upload keystore and password file outside the repository. Set the paths and key alias for your signing credentials and the release output, then sign the bundle using JDK 17's `jarsigner`.

```sh
signed_bundle=/path/to/CambioCalc-release.aab
upload_keystore=/path/to/upload-keystore.p12
upload_password_file=/path/to/password-file
upload_alias=your-upload-key-alias

jarsigner -keystore "$upload_keystore" \
  -storetype PKCS12 \
  -storepass:file "$upload_password_file" \
  -sigalg SHA256withRSA -digestalg SHA-256 \
  -signedjar "$signed_bundle" \
  app/build/outputs/bundle/release/app-release.aab "$upload_alias"

jarsigner -verify -strict \
  -keystore "$upload_keystore" \
  -storepass:file "$upload_password_file" \
  "$signed_bundle" "$upload_alias"
```

Keep a separate secure backup of the upload keystore and password and use the same upload key for subsequent releases. Upload the signed bundle through Google Play Console, where Play App Signing manages the app signing key used for distribution. [Android app signing documentation](https://developer.android.com/studio/publish/app-signing)

## Automated device tests

The [shared UI tests](app/src/sharedTest/kotlin/app/cambiocalc/CalculatorUiChecks.kt) use Jetpack Compose to operate the calculator, currency pickers, historical date picker, charts and settings. They cover calculation boundaries, decimal entry, input validation, currency search and switching, saved historical rates and charts, thresholds, appearance settings, the Supporter Owl preview, and access to the disclaimer and legal information.

`./gradlew :app:testDebugUnitTest` also runs those UI scenarios in Robolectric using an English (US) phone, a German (Germany) phone with large text, and a tablet. These checks run on the computer without an emulator.

The [device tests](app/src/androidTest/kotlin/app/cambiocalc/DeviceChecksTest.kt) run the same scenarios on Android and verify state retention when changing text size and rotating the device. Android 13 and later also run the decimal-entry check after changing the app locale between English (US) and German (Germany).

Use a dedicated test installation because the tests reset CambioCalc's preferences and write sample data into its rate and chart caches. The samples are fixed so calculation and chart assertions can run without a live Frankfurter connection.

With Android Emulator and the SDK command-line tools installed, enable hardware virtualization and run the Gradle-managed device group.

```sh
./gradlew :app:deviceChecksGroupDebugAndroidTest
```

The group includes a Pixel 2 (API 27), Pixel 4 (API 32), Pixel 7 (API 36) and Pixel Tablet (API 36). Gradle provisions the configured emulators and reports the results. Run a single profile with, for example, `./gradlew :app:phoneApi36DebugAndroidTest`.

For Android 8.0 (API 26), create a regular Android Studio virtual device and start it before running the connected tests. Gradle-managed devices start at API 27. The connected test task also works with dedicated physical test devices and emulators configured with other font sizes or locales.

```sh
./gradlew :app:connectedDebugAndroidTest
```

Start with a clean test emulator installation. If a previous debug installation causes `INSTALL_FAILED_ALREADY_EXISTS`, uninstall that app from the test emulator before rerunning. The full device suite has nine tests on Android 8–12L and ten on Android 13 and later. Verify the test counts and results in the Gradle output and reports under `app/build/outputs/androidTest-results`.

For [Firebase Test Lab](https://firebase.google.com/docs/test-lab/android/instrumentation-test), build both APKs with `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest`, then upload `app/build/outputs/apk/debug/app-debug.apk` and `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` as an instrumentation test. Choose the device models, Android versions and locales for the run.

Continue to check live rate refresh, real connectivity loss and recovery, TalkBack, keyboard usability and visual layout on test devices. See the checklist in [STATUS.md](STATUS.md).

## Currency converter

The rate shows the value of one unit of the left currency. Tap the source date for details or **Refresh** to request updated rates. Changing a currency keeps the number you typed and recalculates the other field. Correct any highlighted decimal places when switching to a currency with different precision.

**View chart** opens the selected pair’s history. Reversing the chart applies only to that view. **Check cost** shares the pair with the converter and keeps its own amounts and transaction date. Back returns to the latest conversion.

## Check cost

- **You paid** on the left is the total in the source currency, including any fees paid in that currency. **You received** on the right is the net amount in the destination currency.
- Changing a currency here clears the transaction amount on that side. Each side has its own currency picker. Tap its currency code to open the scrollable list and search by name or code.
- Both pickers show up to five recently selected currencies at the top, most recent first, followed by the other currencies in code order. Recent selections are shared between the pickers and saved on the device.
- Tap the exchange arrows between the currencies and amounts to switch the two sides and recalculate the result in the opposite direction.
- Tap **Latest** under **Transaction date** to choose the date of a past exchange. The calculator keeps both amounts and uses the selected day's reference rates. Tap **Use latest** to switch back.
- Tap **View chart** to see exchange rate history for the selected pair. Choose a period from one week to one year, or year to date, and optionally display a rolling average. Use **Refresh** to fetch updated history or tap the exchange arrows beside the pair to reverse the chart. Tap a point or use **Previous date** and **Next date** to explore individual observations.
- With only the amount paid, the calculator shows the amount it would buy at the reference rate. With both amounts, it shows **Cost vs. reference rate** and the cost as a percentage of the total paid.
- The currency toggle next to the cost switches the displayed cost amount between the left and right currencies. The percentage always uses the total paid as its basis.
- Open **Settings** to choose **Light**, **Dark**, or **Device** appearance. Changes apply and are saved immediately. Device appearance follows Android's light or dark mode and is the default.

The calculator displays a short explanation of its indicative exchange rates beneath the results. The **About CambioCalc** section in Settings shows the installed app version, Privacy Policy, Terms of Service and support email. The legal documents are bundled for offline reading, and **View online** opens the public webpage.

## Website and legal documents

- [CambioCalc website](https://cambiocalc.com/)
- [Privacy Policy](https://cambiocalc.com/legal/privacy.html)
- [Terms of Service](https://cambiocalc.com/legal/terms.html)
- [Contact support](mailto:bnln@tb.pro)

GitHub Pages publishes [docs/](docs/) from the main branch at the domain specified in [docs/CNAME](docs/CNAME). Edit the policies in `docs/legal/` and rebuild the app to include the same text for offline reading.

## Cost calculation

Use the amounts debited and received so the comparison includes the effect of both explicit fees and the provider’s exchange rate. Fees already reflected in those amounts are counted once.

The calculator fetches a USD-based table from Frankfurter v2. Each rate is units of that currency per USD. The calculator uses `1` for USD and calculates the requested rate by dividing the destination currency’s USD quote by the source currency’s USD quote. For EUR to JPY, it divides JPY per USD by EUR per USD. Frankfurter’s blended rates are reference rates published on a different schedule from a provider’s transaction quotes, so timing can affect the comparison. [Frankfurter API](https://frankfurter.dev/) · [Rate methodology](https://frankfurter.dev/methodology/)

| Result | Calculation |
| --- | --- |
| Reference amount in the destination currency | Total paid × reference rate |
| Cost in the destination currency | Reference amount − net amount received |
| Cost in the source currency | Cost in the destination currency ÷ reference rate |
| Cost percentage | Cost in the source currency ÷ total paid × 100 |

For example, paying **€102** and receiving **¥15,520** at a reference rate of **¥160 per euro** gives a reference amount of **¥16,320**. The conversion cost is **¥800** or **€5.00**, equivalent to **4.90%** of the amount paid.

The calculator uses `BigDecimal` for amounts and both parts of the cross-rate ratio. It keeps the ratio exact through intermediate calculations and rounds monetary results for display using the currency’s decimal places, such as zero for JPY and two for EUR. Amount inputs accept the user’s locale-specific decimal separator and retain their value when the device language changes.

## Latest rates and offline use

- The app stores the last successful USD rate table on the device, including the fetch time and the date Frankfurter returned for each rate.
- It reuses the table for one hour after a successful fetch. When the app opens or returns to the foreground after that hour, it shows the cached data immediately and refreshes in the background.
- **Refresh** lets the user request an update within the hour. Currency scrolling and amount edits use the cached table.
- The app keeps the last successful table if a refresh fails or the device is offline. It indicates when the results use cached data and shows the reference rate dates.
- Tap the date beside **Source date** to see when the table was last fetched in the device’s time zone.
- The app saves chart history for each currency pair on the device. It reuses the saved observations for either direction of the pair, taking the reciprocal for the reverse chart. When opening a chart, it refreshes its history if it is at least one hour old or its UTC end date has changed, and retains the saved chart if the refresh fails.

The one-hour interval is an app policy. Frankfurter encourages caching and rate-limits requests. [Frankfurter API FAQ](https://frankfurter.dev/#faq)

## Historical transaction rates

The calculator starts with the latest rates. Tap the selector under **Transaction date** to open the calendar, choose the transaction date, and tap **Apply**. Tap **Use latest** to return to the latest available rates.

Weekends and holidays are selectable. Frankfurter can publish a blended rate on those dates, and its dated query can carry an earlier rate forward when a currency has no observation on the requested date. The calculator uses the dates returned by the API to decide what to display. [Frankfurter date methodology](https://frankfurter.dev/methodology/#dates-weekends-and-revisions)

| Rates returned for the selected date | Calculator behavior |
| --- | --- |
| All required rates match the selected date | Shows the calculated cost and the reference date. |
| One or more required rates come from an earlier date | Marks the cost **Estimated**. Shows the selected date and the actual reference date, with each currency’s date if they differ. |
| A required rate is unavailable | Shows **“No reference rate available for this pair on this date.”** Keeps both amounts. Tap the transaction date to choose another date, or tap **Use latest**. |

When both amounts use the same currency, the calculator uses a 1:1 rate for any date, including offline.

Historical tables are cached by the requested date with the returned date for each rate. The calculator reuses a saved table immediately and refreshes it after one hour, retaining the saved data if the refresh fails. Each time it saves a historical table, it keeps up to 365 recently used historical dates. For a cross-currency calculation, if an uncached date cannot be loaded while offline, the calculator reports that saved rates are unavailable and keeps the entered amounts.

### Dates and time zones

Frankfurter v2 uses calendar value dates for rates. Providers set those dates according to their own schedules. Frankfurter rolls over its **Latest** query at midnight UTC. [Frankfurter calendar dates](https://frankfurter.dev/methodology/#calendar-value-dates)

- **Latest** requests rates without a `date` parameter and displays the reference dates returned by Frankfurter. A change in the device’s calendar date leaves the one-hour cache timer running.
- **Historical** sends the exact calendar date the user picks as an ISO date such as `2026-12-19`. The selected date and the returned rate dates are stored as `LocalDate` values. The calendar date is recovered from Compose's `selectedDateMillis` in UTC because Compose encodes the selection as midnight UTC. [Android DatePickerState](https://developer.android.com/reference/kotlin/androidx/compose/material3/DatePickerState)
- **Last fetched** is a timestamp stored as an `Instant`. Cache age is measured as elapsed time, and the timestamp is displayed in the user’s current device time zone.

For example, 9:00 a.m. on Saturday, December 19, 2026 in Wellington is 8:00 p.m. on Friday in UTC. If **Latest** returns a Friday rate, display Friday’s date beside **Source date**. If the user picks Saturday in the date picker, send `date=2026-12-19` and apply the historical fallback rules to the response. A historical lookup gives a daily reference estimate for the transaction. [New Zealand daylight time](https://www.aip.net.nz/assets/AIP/General-GEN/2-TABLES-AND-CODES/GEN_2.7.pdf#page=1)

## Wise owl and exchange competitiveness

The wise owl is CambioCalc’s mascot. Its expression helps the user interpret the calculated cost of a currency exchange compared with the reference rate. The assessment uses the cost as a percentage of the amount paid so it is consistent across currencies and transaction sizes.

The app icon uses the owl wearing round glasses and holding a calculator, surrounded by muted currency symbols.

| Expression | When to use it | Example label |
| --- | --- | --- |
| Pleased | Cost below 2% of the amount paid (including a negative cost). | “Competitive” |
| Thoughtful | Cost of at least 2% and below 4%. | “Fair” |
| Concerned | Cost of 4% or more. | “Expensive” |

These are the default thresholds. Open **Settings** to customize either cutoff and tap **Save thresholds** to return to the calculator. The thresholds are percentages from 0 to 100, with the pleased threshold lower than the fair threshold. **Reset thresholds to defaults** restores 2% and 4% for saving. **Close** discards unsaved threshold edits. The choices are stored on the device. The calculator assesses the unrounded cost percentage and shows the monetary cost, percentage and an accessible text label alongside the owl’s expression. The owl uses a neutral expression while waiting for enough information to calculate the cost.

A negative cost always produces the pleased expression, even when the pleased threshold is set to 0%.

The numeric results update as the user enters amounts. The owl remains neutral until 600 milliseconds have passed since the last amount edit, or until the user taps **Done** on the keyboard.

The calculator uses Frankfurter’s supplied rates as its benchmark. The rate summary displays the applicable source dates and cached or estimated rate status.

## License

Copyright © 2026 Ben Allen.

CambioCalc is licensed under the [Apache License, Version 2.0](LICENSE). Third-party components, including the Gradle Wrapper and Android dependencies, retain their own licenses and attribution notices.
