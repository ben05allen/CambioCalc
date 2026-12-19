# CambioCalc

CambioCalc is a free native Android calculator for estimating the cost of a currency conversion. It compares a provider’s quote or a completed transaction with a Frankfurter reference rate. The project is a way to learn Android development by building a complete app with Kotlin and Jetpack Compose.

## Run the app

Open this folder in Android Studio with JDK 17, Android SDK 36 and Android SDK Build Tools 36.0.0 installed. Run the `app` configuration on an emulator or device running Android 8.0 or newer. From the command line, the Gradle wrapper builds the debug APK and runs the calculator tests.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The calculator starts with EUR and JPY and loads the latest available reference rates from Frankfurter. Tap either currency code to search by name or code, or scroll the list. Changing a currency clears the amount on that side. Enter the two amounts to calculate the cost and use the currency buttons to switch its display. The worked example below uses a fixed rate to illustrate the math.

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Learning milestones

1. **Build and run a calculator screen.** Use EUR and JPY with a sample rate. Enter two amounts and display the cost in either currency. This introduces Compose layout, input, and state, with the worked example below as a check.
2. **Add currency selection and latest rates.** Build the two currency pickers, fetch a USD-based table from Frankfurter, and calculate rates for the selected pair. Handle loading and failed requests in the UI.
3. **Make the calculator usable offline.** Save the latest table locally, add automatic and manual refresh, and check that a cached rate works after reopening the app without a connection.
4. **Add historical rates.** Build the date picker and try dates with an exact rate, a carried-forward rate, and no available rate. Verify the messages on an emulator or Android device.

## Calculator screen

- **You paid** on the left is the total in the source currency, including any fees paid in that currency. **You received** on the right is the net amount in the destination currency.
- Each side has its own currency picker. Tap its currency code to open the scrollable list and search by name or code.
- Both pickers show up to five recently selected currencies at the top, most recent first, followed by the other currencies in code order. Recent selections are shared between the pickers and saved on the device.
- Tap the exchange arrows between the currencies and amounts to switch the two sides and recalculate the result in the opposite direction.
- Tap **Latest** under **Transaction date** to choose the date of a past exchange. The calculator keeps both amounts and uses the selected day's reference rates. Tap **Use latest** to switch back.
- Tap the chart icon to see exchange rate history for the selected pair. Use **Refresh** to fetch updated history or tap the exchange arrows beside the pair to reverse the chart. Tap a point or use **Previous date** and **Next date** to explore individual observations.
- With only the amount paid, show the amount it would buy at the reference rate. With both amounts, show **Cost vs. reference rate** and the cost as a percentage of the total paid.
- Put a currency toggle next to the cost. Switching between the left and right currencies changes the displayed cost amount. The percentage always uses the total paid as its basis.
- Open **Settings** to choose **Light**, **Dark**, or **Device** appearance. Changes apply and are saved immediately. Device appearance follows Android's light or dark mode and is the default.

## Cost calculation

Use the amounts debited and received so the comparison includes the effect of both explicit fees and the provider’s exchange rate. Fees already reflected in those amounts are counted once. A separate fee breakdown can come later.

Fetch a USD-based table from Frankfurter v2. Each rate is units of that currency per USD. Use `1` for USD, and calculate the requested rate by dividing the destination currency’s USD quote by the source currency’s USD quote. For EUR to JPY, divide JPY per USD by EUR per USD. Frankfurter’s blended rates are reference rates published on a different schedule from a provider’s transaction quotes, so timing can affect the comparison. [Frankfurter API](https://frankfurter.dev/) · [Rate methodology](https://frankfurter.dev/methodology/)

| Result | Calculation |
| --- | --- |
| Reference amount in the destination currency | Total paid × reference rate |
| Cost in the destination currency | Reference amount − net amount received |
| Cost in the source currency | Cost in the destination currency ÷ reference rate |
| Cost percentage | Cost in the source currency ÷ total paid × 100 |

For example, paying **€102** and receiving **¥15,520** at a reference rate of **¥160 per euro** gives a reference amount of **¥16,320**. The conversion cost is **¥800** or **€5.00**, equivalent to **4.90%** of the amount paid.

Use `BigDecimal` for amounts and both parts of the cross-rate ratio. Keep the ratio exact through intermediate calculations and round monetary results for display using the currency’s decimal places, such as zero for JPY and two for EUR. Accept the user’s locale-specific decimal separator.

## Latest rates and offline use

- Store the last successful USD rate table on the device, including the fetch time and the date Frankfurter returned for each rate.
- Reuse the table for one hour after a successful fetch. When the app opens or returns to the foreground after that hour, show the cached data immediately and refresh in the background.
- **Refresh rates** lets the user request an update within the hour. Currency scrolling and amount edits use the cached table.
- Keep the last successful table if a refresh fails or the device is offline. Indicate when the results use cached data and show the reference rate dates.
- Tap the reference date to see when the table was last fetched in the device’s time zone.
- Save chart history for each currency pair on the device. Reuse the saved observations for either direction of the pair, taking the reciprocal for the reverse chart. When opening a chart, refresh its history if it is at least one hour old or its UTC end date has changed, and retain the saved chart if the refresh fails.

To try offline mode, open the app while connected, wait for rates to load, then close it. Turn off the connection and reopen CambioCalc. Choose a pair and enter amounts to check that the calculator uses the saved rates. Tap **Refresh rates** to verify that a failed refresh leaves the calculator usable.

The one-hour interval is an app policy. Frankfurter encourages caching and rate-limits requests. [Frankfurter API FAQ](https://frankfurter.dev/#faq)

## Historical transaction rates

The calculator starts with the latest rates. Tap the selector under **Transaction date** to open the calendar, choose the transaction date, and tap **Apply**. Tap **Use latest** to return to the latest available rates.

Keep weekends and holidays selectable. Frankfurter can publish a blended rate on those dates, and its dated query can carry an earlier rate forward when a currency has no observation on the requested date. Use the dates returned by the API to decide what to display. [Frankfurter date methodology](https://frankfurter.dev/methodology/#dates-weekends-and-revisions)

| Rates returned for the selected date | Calculator behavior |
| --- | --- |
| All required rates match the selected date | Show the calculated cost and the reference date. |
| One or more required rates come from an earlier date | Mark the cost **Estimated**. Show the selected date and the actual reference date, with each currency’s date if they differ. |
| A required rate is unavailable | Show **“No reference rate available for this pair on this date.”** Keep both amounts and offer **Change date** or **Use latest**. |

Historical tables are cached by the requested date with the returned date for each rate. The calculator reuses a saved table immediately and refreshes it after one hour, retaining the saved data if the refresh fails. Each time it saves a historical table, it keeps up to 365 recently used historical dates. If an uncached date cannot be loaded while offline, the calculator reports that saved rates are unavailable and keeps the entered amounts.

### Dates and time zones

Frankfurter v2 uses calendar value dates for rates. Providers set those dates according to their own schedules. Frankfurter rolls over its **Latest** query at midnight UTC. [Frankfurter calendar dates](https://frankfurter.dev/methodology/#calendar-value-dates)

- **Latest** requests rates without a `date` parameter and displays the reference dates returned by Frankfurter. A change in the device’s calendar date leaves the one-hour cache timer running.
- **Historical** sends the exact calendar date the user picks as an ISO date such as `2026-12-19`. The selected date and the returned rate dates are stored as `LocalDate` values. The calendar date is recovered from Compose's `selectedDateMillis` in UTC because Compose encodes the selection as midnight UTC. [Android DatePickerState](https://developer.android.com/reference/kotlin/androidx/compose/material3/DatePickerState)
- **Last checked** is a timestamp. Store it as an `Instant`, measure cache age as elapsed time, and show the timestamp in the user’s current device time zone.

For example, 9:00 a.m. on Saturday, December 19, 2026 in Wellington is 8:00 p.m. on Friday in UTC. If **Latest** returns a Friday rate, display **“Reference rate from Friday, Dec 18.”** If the user picks Saturday in the date picker, send `date=2026-12-19` and apply the historical fallback rules to the response. A historical lookup gives a daily reference estimate for the transaction. [New Zealand daylight time](https://www.aip.net.nz/assets/AIP/General-GEN/2-TABLES-AND-CODES/GEN_2.7.pdf#page=1)

## Wise owl and exchange competitiveness

The wise owl is CambioCalc’s mascot. Its expression helps the user interpret the calculated cost of a currency exchange compared with the reference rate. Use the cost as a percentage of the amount paid so the assessment is consistent across currencies and transaction sizes.

The app icon uses the owl wearing round glasses and holding a calculator, surrounded by muted currency symbols.

| Expression | When to use it | Example label |
| --- | --- | --- |
| Pleased | Cost below 2% of the amount paid (including a negative cost). | “Competitive” |
| Thoughtful | Cost of at least 2% and below 4%. | “Fair” |
| Concerned | Cost of 4% or more. | “Expensive” |

These are the default thresholds. Open **Settings** to customize either cutoff and tap **Save thresholds** to return to the calculator. The thresholds are percentages from 0 to 100, with the pleased threshold lower than the fair threshold. **Reset thresholds to defaults** restores 2% and 4% for saving. **Close** discards unsaved threshold edits. The choices are stored on the device. Assess the unrounded cost percentage and show the monetary cost, percentage and an accessible text label alongside the owl’s expression. Use a neutral expression while waiting for enough information to calculate the cost.

A negative cost always produces the pleased expression, even when the pleased threshold is set to 0%.

Update the numeric results as the user enters amounts. Keep the owl neutral until 600 milliseconds have passed since the last amount edit, or until the user taps **Done** on the keyboard.

Use Frankfurter’s supplied rates as the benchmark for the current app. A future reference rate provider could supply the benchmark through the same calculation. The rate summary displays the source, applicable reference dates, and cached or estimated rate status.
