# Sports data governance

Every provider adapter must document its license/terms, attribution requirements, permitted caching, request quotas and retention limits before activation.

Normalized records preserve provider/source reference, event and competition IDs, retrieval and event timestamps, market/selection, decimal odds, bookmaker/source, freshness and validation state.

Do not scrape behind authentication, evade bot protection, bypass geographic restrictions or ignore source terms. If a provider does not permit automated collection, do not ingest it. Never present sample fixtures as live events.

## Probability methodology
Decimal odds convert to raw implied probabilities (1 / odds). For mutually exclusive outcomes, the proportional market baseline divides each raw probability by their sum. This removes the proportional overround but does not establish a true outcome probability. Independent models and calibration require historical data and out-of-sample validation.
