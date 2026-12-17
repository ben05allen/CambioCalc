# CambioCalc

CambioCalc is a free native Android calculator for estimating the cost of a currency conversion. It compares a provider’s quote or a completed transaction with a Frankfurter reference rate. The project is a way to learn Android development by building a complete app with Kotlin and Jetpack Compose.

## Run the app

Open this folder in Android Studio with JDK 17 and Android SDK 35 installed. Run the `app` configuration on an emulator or device running Android 8.0 or newer. From the command line, the Gradle wrapper builds the debug APK and runs the calculator tests.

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
- Start with **Latest** above the calculator. A calendar picker lets the user select a transaction date or return to **Latest**.
- With only the amount paid, show the amount it would buy at the reference rate. With both amounts, show **Cost vs. reference rate** and the cost as a percentage of the total paid.
- Put a currency toggle next to the cost. Switching between the left and right currencies changes the displayed cost amount. The percentage always uses the total paid as its basis.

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

Use `BigDecimal` for amounts and rates. Keep precision through intermediate calculations and round monetary results for display using the currency’s decimal places, such as zero for JPY and two for EUR. Accept the user’s locale-specific decimal separator.

## Latest rates and offline use

- Store the last successful USD rate table on the device, including the fetch time and the date Frankfurter returned for each rate.
- Reuse the table for one hour after a successful fetch. When the app opens or returns to the foreground after that hour, show the cached data immediately and refresh in the background.
- **Refresh rates** lets the user request an update within the hour. Currency scrolling and amount edits use the cached table.
- Keep the last successful table if a refresh fails or the device is offline. Indicate when the results use cached data and show the reference rate dates.
- Tap the reference date to see when the table was last fetched in the device’s time zone.

To try offline mode, open the app while connected, wait for rates to load, then close it. Turn off the connection and reopen CambioCalc. Choose a pair and enter amounts to check that the calculator uses the saved rates. Tap **Refresh rates** to verify that a failed refresh leaves the calculator usable.

The one-hour interval is an app policy. Frankfurter encourages caching and rate-limits requests. [Frankfurter API FAQ](https://frankfurter.dev/#faq)

## Historical rates

Keep weekends and holidays selectable. Frankfurter can publish a blended rate on those dates, and its dated query can carry an earlier rate forward when a currency has no observation on the requested date. Use the dates returned by the API to decide what to display. [Frankfurter date methodology](https://frankfurter.dev/methodology/#dates-weekends-and-revisions)

| Rates returned for the selected date | Calculator behavior |
| --- | --- |
| All required rates match the selected date | Show the calculated cost and the reference date. |
| One or more required rates come from an earlier date | Mark the cost **Estimated**. Show the selected date and the actual reference date, with each currency’s date if they differ. |
| A required rate is unavailable | Show **“No reference rate available for this pair on this date.”** Keep both amounts and offer **Change date** or **Use latest**. |

Cache historical tables by the requested date and retain the returned date for each rate. A cached table can be reused offline. If an uncached date cannot be loaded while offline, show that the rates for that date are unavailable offline and keep the entered amounts.

### Dates and time zones

Frankfurter v2 uses calendar value dates for rates. Providers set those dates according to their own schedules. Frankfurter rolls over its **Latest** query at midnight UTC. [Frankfurter calendar dates](https://frankfurter.dev/methodology/#calendar-value-dates)

- **Latest** requests rates without a `date` parameter and displays the reference dates returned by Frankfurter. A change in the device’s calendar date leaves the one-hour cache timer running.
- **Historical** sends the exact calendar date the user picks as an ISO date such as `2026-12-19`. Store the selected date and the returned rate dates as `LocalDate` values. If reading Compose’s `selectedDateMillis`, recover the calendar date in UTC because Compose encodes the selection as midnight UTC. [Android DatePickerState](https://developer.android.com/reference/kotlin/androidx/compose/material3/DatePickerState)
- **Last checked** is a timestamp. Store it as an `Instant`, measure cache age as elapsed time, and show the timestamp in the user’s current device time zone.

For example, 9:00 a.m. on Saturday, December 19, 2026 in Wellington is 8:00 p.m. on Friday in UTC. If **Latest** returns a Friday rate, display **“Reference rate from Friday, Dec 18.”** If the user picks Saturday in the date picker, send `date=2026-12-19` and apply the historical fallback rules to the response. A historical lookup gives a daily reference estimate for the transaction. [New Zealand daylight time](https://www.aip.net.nz/assets/AIP/General-GEN/2-TABLES-AND-CODES/GEN_2.7.pdf#page=1)

## Meerkat and rate freshness

The meerkat is CambioCalc’s lookout. Its pose draws attention to the rate status beside the result. Start with three static poses and a short text label so the status is clear at a glance and readable with TalkBack.

| Pose | When to use it | Example status |
| --- | --- | --- |
| Relaxed | The latest table was checked within the last hour, or the historical rates match the selected date. | “Reference rate from Dec 15” |
| Standing alert | A historical estimate uses an earlier rate, or CambioCalc is still using the latest cached table after it was due for a refresh and the refresh could not complete. | “This estimate uses Friday’s rate” or “Offline · cached rate from Dec 15” |
| Peering | A required rate is unavailable and the app cannot calculate the cost. | “No reference rate available for this pair on this date” |

Use the returned reference date to explain which rate went into the calculation. Use the fetch time to decide when to refresh the latest table. An older rate that matches a date the user deliberately selected gets the relaxed pose.
