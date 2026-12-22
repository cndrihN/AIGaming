# FX provider options for PGK conversion

## Recommended integration: currencyapi.com

The app's existing ExchangeRate-API free reference feed is retained as a fallback. A separate `CurrencyApiRateClient` supports a user-configured currencyapi key, PGK base rates, provider timestamps and an explicitly selected plan cadence.

Public plan information reviewed 22 December 2026:

| Plan | Published refresh | Requests/month | Public price |
|---|---:|---:|---:|
| Free | Daily | 300 | $0; private use |
| Small | Hourly | 15,000 | $12.99/month |
| Pro | 15 minutes | 100,000 | $29.99/month |
| Medium | 60 seconds | 600,000 | $69.99/month |

Prices exclude VAT and may change. Commercial use begins on the Small plan. The Pro plan includes the range endpoint; the Medium plan supports 60-second refreshes and minute-level intraday range data. Check current plan terms, PGK availability and account quotas before purchasing.

Official pricing and API references:
- https://currencyapi.com/pricing/
- https://currencyapi.com/products/exchange-rate-api/
- https://currencyapi.com/products/forex-api/

## Recommended rollout

1. Integrate and test with a free key in non-commercial development only.
2. For a commercial app with hourly updates, evaluate Small ($12.99/month).
3. If 15-minute history/refresh is needed, evaluate Pro ($29.99/month).
4. Choose Medium ($69.99/month) only if 60-second updates are genuinely required.
5. Cache snapshots, refresh on demand or at the purchased plan's cadence, and show the provider's actual `last_updated_at` timestamp. Never label a reference FX mid-rate as a bookmaker settlement rate or a guaranteed payout conversion.
6. Keep the daily ExchangeRate-API source available as a clearly labelled fallback when the paid provider is unavailable.

FX rates are indicative reference rates. A bookmaker's own conversion, fees, settlement currency and account terms may differ.
