# Licensed historical sports data integration

## Provider selection

AIGaming uses a provider-neutral Android contract backed by an AIGaming server gateway. Do not place Sportradar or SportsDataIO production credentials in the Android APK.

- **Sportradar** is the preferred evaluation candidate for broad coverage: its public product material describes 80+ sports and 500+ leagues. General Sport APIs cover soccer, tennis, cricket, handball, global basketball and more; coverage varies by competition and must be checked in its Coverage Matrix. It offers a 30-day trial for eligible self-service products. Production pricing and data-display rights are contract-specific; request a quote and confirm each sport/competition and historical depth.
- **SportsDataIO** is a second candidate for US league depth. Its developer material describes 10+ years of historical data via its Vault, with historical access requiring sales-enabled access. Its trial uses scrambled data; production keys are supplied after evaluation.
- These are provider candidates, not active subscriptions. No production API key or licence is assumed.

Official references:
- Sportradar product overview: https://sportradar.com/media-tech/data-content/sports-data-api/
- Sportradar API architecture and B2B proxy requirement: https://developer.sportradar.com/getting-started/docs/how-our-apis-work
- Sportradar sport/league coverage model: https://developer.sportradar.com/getting-started/docs/league-specific-vs-general-sport
- SportsDataIO historical Vault: https://sportsdata.io/developers
- SportsDataIO API access and trials: https://sportsdata.io/developers/apis

## Gateway contract

Android calls an HTTPS AIGaming-owned gateway:

`GET /v1/historical-results?sportId=football&competitionId=...&seasonId=...&from=...&to=...`

Authentication is a gateway bearer token stored in Android Keystore-backed `SecureApiKeyStore`. The gateway, not the APK, holds vendor credentials and enforces upstream entitlements, quotas, attribution, retention and display rights.

Required response shape:

```json
{
  "providerId": "sportradar",
  "retrievedAtEpochMs": 1790000000000,
  "license": {
    "reference": "contract-or-entitlement-reference",
    "historicalResults": true,
    "appDisplay": true
  },
  "coverage": {
    "active": true,
    "sportId": "football",
    "competitionIds": ["competition-id"],
    "fromEpochMs": 1780000000000,
    "toEpochMs": 1800000000000,
    "historicalResults": true,
    "appDisplay": true
  },
  "events": [{
    "event": {
      "eventId": "canonical-event-id",
      "providerEventId": "upstream-event-id",
      "sportId": "football",
      "competitionId": "competition-id",
      "seasonId": "season-id",
      "eventName": "Home v Away",
      "startsAtEpochMs": 1790000000000,
      "status": "FINISHED",
      "sourceUpdatedAtEpochMs": 1790000000000,
      "participants": [{
        "participantId": "canonical-participant-id",
        "name": "Home",
        "role": "team",
        "providerIds": {"sportradar": "sr:competitor:123"}
      }]
    },
    "result": {
      "resultId": "result-version-id",
      "status": "FINISHED",
      "observedAtEpochMs": 1790000000000,
      "participants": [{"participantId": "canonical-participant-id", "score": "2", "isWinner": true}]
    }
  }]
}
```

Only finished events and finished results are admitted to the historical snapshot. Result participants must belong to the event. Invalid or incomplete records are rejected. The gateway must only assert licence flags when the active contract actually grants those rights. The Android client also requires an active coverage object that explicitly includes the requested sport, competition and complete requested date range, with both historical-results and in-app-display rights. Missing or partial coverage fails closed.

## Alias matching

Participant and competition aliases are exact after Unicode/diacritic, case and punctuation normalization. Provider IDs take precedence. Ambiguous names are not auto-merged and unmatched names remain unresolved for review. No fuzzy matching is used for model identity because a false merge contaminates historical features.

## Prediction pipeline

1. Gateway fetches licensed historical results and records provider IDs, licence reference, retrieval timestamp and upstream update timestamp.
2. Normalize provider participants and competition IDs through the alias registry.
3. Reject unresolved or ambiguous identities from model feature aggregation.
4. Persist source-attributed event/result snapshots.
5. Preserve all provider-verified sports events/results in the canonical event store. Exact participant and competition alias resolution creates source-attributed, freshness-stamped generic verified records for multi-sport analysis.
6. Feed only verified, finished football matches into the existing competition/season/venue-aware Poisson history aggregator. Other sport families require their own sport-specific result-to-feature adapters and settlement logic; the new generic mapper is not itself a calibrated model.
7. Save the exact event IDs and source snapshot used by each prediction for reproducibility.

## Operational controls

- Check per-competition coverage and historical depth before enabling a sport.
- Respect provider cache headers, polling quotas, backfill limits and attribution terms.
- Do not infer missing scores, participant identities, lineups, or historical stats.
- Do not scrape behind authentication or bypass bot/geographic restrictions.
- No provider is marked active until production credentials and display/retention rights are verified.
