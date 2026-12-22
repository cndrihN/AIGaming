# Sports data provider integration

AIGaming does not bypass bookmaker logins, bot protections, geographic restrictions or source terms. Configure a licensed sports-data API or another source that explicitly permits the intended automated use.

## Provider profile

The app stores provider name, HTTPS base URL, fixtures path, API-key header and optional auth prefix. API keys are encrypted per profile using independent Android Keystore AES-GCM keys. Keys are never included in profile JSON or source-controlled configuration.

## Normalized response contract

Provider adapters must return a JSON object with a `fixtures` array. Example:

```json
{
  "sourceName": "Licensed Sports Feed",
  "retrievedAt": "2026-12-22T02:00:00Z",
  "fixtures": [
    {
      "id": "fixture-123",
      "sport": "football",
      "competition": "Example League",
      "homeTeam": "Home FC",
      "awayTeam": "Away FC",
      "startTime": "2026-12-23T16:00:00Z",
      "status": "scheduled",
      "updatedAt": "2026-12-22T01:59:00Z",
      "odds": [
        {
          "market": "1x2",
          "selection": "home",
          "decimalOdds": 1.95,
          "bookmaker": "Example Book",
          "observedAt": "2026-12-22T01:58:00Z"
        }
      ]
    }
  ]
}
```

Timestamps may be ISO-8601 or epoch milliseconds. Decimal odds must be finite and greater than 1.0. Missing source timestamps fall back to retrieval time and must be treated as less precise.

## Provider-specific adapters

There is no universal sports API schema. A provider-specific adapter must map the licensed source's real response into the normalized contract, retaining provider identifiers, attribution, rate-limit rules, coverage gaps and original timestamps. Do not infer missing odds, lineups, injuries or match results.
