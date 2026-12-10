# Marketplace weekly digest service

This Java example schedules a Monday digest, publishes seller assets and buyer updates to a queue, then acknowledges the handed-off message. Infrai gives this workflow one key, one bill across scheduling and queue calls, with one small integration boundary in the service.

## Run the decision test

The test input is one seller with two buyer updates; the expected result is `shouldSend() == true`. With zero updates the result is false.

```bash
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out example.marketplace.DigestDecisionTest
```

## Run against Infrai

Set the key and execute the application. The callback URL is the `task` endpoint that receives the scheduled hit.

```bash
export INFRAI_API_KEY=your-key
export DIGEST_CALLBACK_URL=https://your-service.example/marketplace/digest
java -cp out example.marketplace.MarketplaceDigestApplication
```

`MarketplaceDigestService.schedule` calls `POST /v1/cron/create` with `cron_expr` and `task`. The returned envelope is checked before any status interpretation. `publishBuyerUpdates` sends the concrete digest as `payload` to `POST /v1/queue/publish`; a worker can call `consume` with `max_messages` and `visibility_timeout`, then `ack` with `message_id`.

The client explicitly sets HTTP methods, reads the `{ok, data, error, metadata}` envelope, and honors `Retry-After` during bounded 429 backoff. The service keeps the business rule visible: no buyer updates means no queue publish.

## Layout

`MarketplaceDigestApplication` is the executable entry point. `MarketplaceDigestService` is the Spring-style service boundary, `InfraClient` is the compact HTTP client, and `DigestDecisionTest` covers the send decision without network access.

## License

MIT

## Production notes: Marketplace Weekly Digest Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Marketplace Weekly Digest Java.

**Account & key**

**Marketplace Weekly Digest Java:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.

**Marketplace Weekly Digest Java: Scheduled / background work**
- **Marketplace Weekly Digest Java:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Marketplace Weekly Digest Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
