# Market AI Service Contract

Status: Approved  
Version: v1  
Owner: Market AI Service

## Ownership

Market AI owns read-only assistant orchestration for permitted market and authorized portfolio questions. It may retrieve approved context through service-owned read contracts and provider adapters. It must not mutate service state or keep a write-owned business schema.

## Public REST Endpoints

| ID | Method | Endpoint | Access | Success | Rule |
| --- | --- | --- | --- | --- | --- |
| AI-001 | POST | `/api/v1/ai/market-assistant/questions` | Authenticated user unless public mode is approved | `200` | Answer permitted market or authorized portfolio questions only |

## Request and Response Contract

```json
{
  "question": "Why did my portfolio move today?",
  "contextScope": "AUTHORIZED_PORTFOLIO",
  "stockIds": ["uuid"],
  "conversationId": "uuid"
}
```

```json
{
  "answer": "Your portfolio movement was mainly driven by price changes in the listed holdings.",
  "disclaimer": "This is informational and not personalized investment advice.",
  "references": [
    { "type": "MARKET_QUOTE", "sourceService": "market-data-service", "recordId": "uuid", "asOfUtc": "2026-08-31T10:15:30Z" }
  ],
  "uncertainty": "Some prices were delayed or unavailable.",
  "refused": false
}
```

## Allowed Context

| Source | Allowed Reads |
| --- | --- |
| Market Data | Stock identity, quote, freshness, history, indicators, scanner snapshots, public market context |
| Portfolio | Authenticated user's authorized holdings, allocation, P&L, and report-safe projections |
| Trading | Authenticated user's authorized order status/history where required for a question |

## Prohibited Behavior

1. No order placement, cancellation, wallet mutation, KYC decision, bank change, stock master change, notification deletion, or admin action.
2. No personalized suitability scoring, guaranteed returns, or instruction to trade.
3. No direct reads of another service's database.
4. No disclosure of another user's data or sensitive fields.

## Refusal Contract

Requests outside supported scope return a safe refusal with `refused=true`, a non-sensitive reason, and no product mutation.

```json
{
  "answer": "I cannot place trades or perform account actions. Use the order workflow to review and submit an order.",
  "disclaimer": "This assistant is informational only.",
  "references": [],
  "uncertainty": null,
  "refused": true
}
```

## Verification

- Refusal tests for mutation requests.
- Authorization tests for portfolio/trading context reads.
- Prompt/context tests proving prohibited sensitive fields are excluded.
- Contract tests for references, uncertainty, disclaimer, and refusal response shape.
