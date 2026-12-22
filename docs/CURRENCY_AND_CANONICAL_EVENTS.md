# Currency conversion and canonical multi-sport events

## PGK currency conversion

AIGaming fetches the latest available reference-rate snapshot from the ExchangeRate-API open-access endpoint using PGK as the base currency. The endpoint supports PGK and common currencies including USD, AUD, NZD, EUR, GBP and FJD.

The provider's free open endpoint:
- Requires no API key.
- Updates once per day, not continuously or tick-by-tick.
- Includes the published last-update and next-update timestamps.
- Requires attribution and allows local caching under its terms.

AIGaming stores the latest PGK-base snapshot locally. The converter and bookmaker comparison card use deterministic arithmetic to convert money amounts from the selected source currency into PGK. Since the source rates are quoted as foreign-currency units per 1 PGK, the conversion is:

amount_PGK = amount_source / rate(source units per 1 PGK)

Decimal odds are dimensionless ratios; they are not currency-converted. A stake, potential gross return and net profit are monetary amounts and can be converted. The app shows both source currency and approximate PGK equivalents.

A configurable OpenAI-compatible model can explain an already-calculated conversion, including its rate date and caveats. The AI is not allowed to invent an exchange rate or change the calculated output. Actual bookmaker cash-out, bank, card and payment rates may differ because of spreads, fees, taxes, payout rules and settlement.

Attribution: https://www.exchangerate-api.com

## Canonical multi-sport event foundation

The canonical event domain is sport-neutral and supports:
- Provider and provider event identity, stable internal event identity and sport/category mapping.
- Competition and season identifiers, event time/status, participants, venue, round and format.
- Participant provider IDs and source/update/retrieval timestamps.
- Sport-neutral participant result values that can represent numeric scores, text-based scores, ranks, winners and status (e.g. placement, laps, frames, rounds or wickets).
- Validation that results reference only participants belonging to the event.

CanonicalEventStore persists canonical event records and result snapshots in a separate SQLite database to avoid breaking the existing fixture cache schema. Provider results remain attributable and multiple result snapshots can be stored.

The first adapter maps The Odds API event records to canonical events. It does not supply historical results. Historical-result ingestion and provider-specific settlement adapters remain future work; the new store is a foundation, not a claim that historical result feeds are connected.
