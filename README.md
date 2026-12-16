# CambioCalc

CambioCalc is a native Android calculator for estimating the cost of a currency conversion. It compares a provider’s quote or a completed transaction with a Frankfurter reference rate. The app will use Kotlin and Jetpack Compose.

## Calculator screen

- **You paid** on the left is the total in the source currency, including any fees paid in that currency. **You received** on the right is the net amount in the destination currency.
- Each side has a vertical currency scroller that snaps to the selected currency. Tapping the currency code opens a searchable list.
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
- Reuse the table for at least one hour after a successful fetch. The next time the calculator is used after that hour, show the cached data immediately and refresh in the background.
- **Refresh rates** lets the user request an update within the hour. Currency scrolling and amount edits use the cached table.
- Keep the last successful table if a refresh fails or the device is offline. Indicate when the results use cached data and show the reference rate dates.

The one-hour interval is an app policy. Frankfurter encourages caching and rate-limits requests. [Frankfurter API FAQ](https://frankfurter.dev/#faq)

## Historical rates

Keep weekends and holidays selectable. Frankfurter can publish a blended rate on those dates, and its dated query can carry an earlier rate forward when a currency has no observation on the requested date. Use the dates returned by the API to decide what to display. [Frankfurter date methodology](https://frankfurter.dev/methodology/#dates-weekends-and-revisions)

| Rates returned for the selected date | Calculator behavior |
| --- | --- |
| All required rates match the selected date | Show the calculated cost and the reference date. |
| One or more required rates come from an earlier date | Mark the cost **Estimated**. Show the selected date and the actual reference date, with each currency’s date if they differ. |
| A required rate is unavailable | Show **“No reference rate available for this pair on this date.”** Keep both amounts and offer **Change date** or **Use latest**. |

Cache historical tables by the requested date and retain the returned date for each rate. A cached table can be reused offline. If an uncached date cannot be loaded while offline, show that the rates for that date are unavailable offline and keep the entered amounts.
