# Provider integration

## AI providers
The target interface is OpenAI Chat Completions compatible. Each profile contains a display name, base URL, model ID, optional custom headers and an API key. The base URL must be HTTPS except for explicitly enabled local development endpoints. Keys are encrypted using Android Keystore-backed AES-GCM and must never be printed to logs.

The client should:
- append `/chat/completions` safely to a configured API base URL;
- send model, messages, temperature and optional JSON response format;
- handle timeouts, 401/403, 429 and provider error bodies;
- redact authorization headers and key-like values;
- allow connection testing without saving secrets in plaintext.

## Sports data
Use official/licensed feeds or sources whose terms explicitly permit the intended use. Every observation must include provider, source URL or attribution, retrievedAt, event time and freshness status. Add provider-specific rate limits, retries with backoff, caching and schema validation. Bet365 may be used as a user-facing reference for odds comparison only where lawful and permitted; do not circumvent bot protections, login, geographic restrictions or terms.
