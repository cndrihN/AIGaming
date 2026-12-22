# Live bookmaker odds and platform comparison

## What is connected

AIGaming has a first provider-specific adapter for The Odds API v4. The app:
- Loads the provider's in-season sport keys for the selected competition.
- Fetches decimal head-to-head prices using the saved region list (default: `au,eu`).
- Sends the API credential in the `x-api-key` request header and stores it in an independent Android Keystore AES-GCM credential slot.
- Matches the prediction to a feed event only when both named participants match exactly (home/away order may be reversed).
- Shows only bookmakers that returned a price for that exact event and the model's highest-probability outcome.
- Shows the bookmaker title, official-site favicon when a known official domain is mapped, quote update time, and a link to the operator's home page.
- Flags quotes older than five minutes as possibly stale. The user must confirm the current market and price on the operator site.

The current comparison is H2H only. It does not yet fetch alternate spreads, totals, player props, racing prices, market depth or price history. The card is manually refreshed to avoid silently consuming an API quota in the background. There is no direct bet-slip integration and AIGaming never submits a wager.

## Platform coverage

The bookmaker list is response-driven, not a hardcoded list of supposed PNG operators. The Odds API publishes region-specific bookmaker coverage. Its documented Australian region includes operators such as Betfair Exchange, Betr, Bet Right, Bet365 AU, Ladbrokes, Neds, Picklebet, PlayUp, PointsBet, Sportsbet, TAB, TABtouch and Unibet. The documented EU region includes 1xBet, 888sport, Betfair Exchange, Betsson, BetVictor, Pinnacle, Unibet and others.

Important coverage caveats:
- The provider currently documents Bet365 AU as paid-plan-only and says its covered markets are limited to H2H, spreads and totals for AFL and NRL. This is not full Bet365 coverage across all 36 AIGaming categories.
- The sports and bookmakers returned depend on the sport key, subscription, region and event. A bookmaker must actually appear in the live response before AIGaming displays it.
- The app's icons are site favicons from the mapped official website domains, not licensed high-resolution logo artwork.
- The listed bookmaker's global or regional website is not proof that it accepts customers from Papua New Guinea.

For broader direct Bet365 coverage, a separate licensed data integration can be evaluated. Spoyer documents a Bet365 live-games and live-odds API, bookmaker icon resources and all-sports odds endpoints. That integration requires its own account/credentials, commercial terms review and provider-specific response mapping; it is not silently scraped or assumed connected by AIGaming.

## Payout calculation

For a hypothetical winning single selection with decimal odds:
- Gross return (stake included) = stake × decimal odds.
- Net profit (stake excluded) = stake × (decimal odds − 1).

The in-app stake field is only a calculator input and is not a recommendation. The amount shown assumes the quoted odds remain unchanged and the operator accepts the selection. Actual payout can differ because of price movement, limits, voids, dead heats, deductions, fees, taxes, rules and settlement decisions.

The model's selected outcome is the currently highest-probability output, but AIGaming's current models have not passed production walk-forward calibration. The payout amount is conditional arithmetic, not a probability that the outcome will win and not evidence of positive expected value. The app does not rank a platform as safe, recommend a bet or guarantee winnings.

## Papua New Guinea access and authorization

The Gaming Control Act 2007, section 236, provides for an application to the National Gaming Control Board for approval to offer an overseas lottery or gaming product via the internet; an agreement under that section requires ministerial approval. A market-data provider's bookmaker coverage does not confirm that a bookmaker has the required Papua New Guinea approval, can lawfully accept a resident, or can pay out to a user's location.

Accordingly every external platform card is labelled **PNG access / authorization not verified**. The app links only to the mapped operator homepage and does not claim that any operator is licensed in PNG. Users must check current local requirements and the operator's territorial terms before registering, depositing or placing any wager.

## Provider documentation

- The Odds API v4 documentation: https://the-odds-api.com/liveapi/guides/v4/
- The Odds API bookmaker coverage: https://the-odds-api.com/sports-odds-data/bookmaker-apis.html
- Spoyer API documentation: https://www.spoyer.com/docs.php
- PNG Gaming Control Act 2007, section 236: https://www.paclii.org/pg/legis/consol_act/gca2007156.pdf
