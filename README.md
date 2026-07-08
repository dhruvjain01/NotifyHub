# NotifyHub

A unified notification platform that handles email delivery so your application doesn't have to. Register your app, design templates, and let NotifyHub take care of sending, retrying, rate limiting, and tracking -- all through a single API.

![NotifyHub](frontend/public/logo.png)

---

## What It Does

**NotifyHub sits between your application and email providers.** Instead of building email infrastructure into every service you run, you point your apps at NotifyHub and it handles the rest.

- Your **e-commerce app** sends order confirmations, shipping updates, and password resets
- Your **SaaS platform** sends onboarding sequences, usage alerts, and invoice receipts
- Your **internal tools** send approval requests, system alerts, and scheduled reports

All through one consistent API with built-in reliability.

---

## Core Capabilities

### Multi-Provider Delivery
Send through SMTP or Brevo. If one provider degrades, NotifyHub detects it and routes through the healthy one. No code changes on your side.

### Template Engine
Design HTML email templates with `{{variable}}` placeholders. Update templates without redeploying your app. Version history lets you roll back if something goes wrong.

### Scheduling & Priority
Send immediately or schedule for a future time. Assign priority levels (LOW → URGENT) so critical password resets don't wait behind marketing emails in the queue.

### Automatic Retries
Failed deliveries are retried with exponential backoff. Configure max attempts and delay per application. Notifications only land in FAILED state after exhausting all retries.

### Rate Limiting
Built-in per-application and per-recipient hourly limits prevent accidental spam floods. No need to build rate limiting into your own services.

### Batch Sending
Send to hundreds or thousands of recipients in a single API call. Track batch completion status with one endpoint.

### Idempotency
Safe retries out of the box. If your service crashes mid-request, just resend with the same idempotency key — NotifyHub deduplicates automatically.

### Full Observability
Track every notification from submission to delivery. See which provider handled it, how many attempts it took, and when it was delivered. Audit logs capture every admin action.

---

## How It Works

```
┌──────────────┐         ┌──────────────┐         ┌──────────────┐
│  Your App    │──API──▶ │  NotifyHub   │──SMTP──▶│  Recipient   │
│              │         │              │──Brevo─▶│  Inbox       │
└──────────────┘         └──────────────┘         └──────────────┘
                              │
                    ┌─────────┴─────────-┐
                    │ • Template render  │
                    │ • Rate limit checks│
                    │ • Priority queue   │
                    │ • Retry on failure │
                    │ • Status tracking  │
                    └───────────────────-┘
```

1. **Register** your application on the dashboard — get an API key
2. **Create templates** with dynamic variables via the dashboard
3. **Call the API** from your backend with recipient + template name + variables
4. **NotifyHub delivers** — renders the template, picks a provider, sends, retries if needed
5. **Track status** — poll for delivery confirmation or check the dashboard

---

## Who It's For

- **Backend developers** who don't want to integrate directly with SMTP/email APIs in every service
- **Teams running multiple services** that all need to send transactional emails
- **Startups** that want reliable email delivery without building infrastructure from scratch
- **Platform builders** who need per-tenant notification management with isolation

---

## Dashboard

The admin dashboard gives you visibility and control:

| Section | What You Get |
|---------|-------------|
| **Dashboard** | Delivery metrics, provider health status (24hr window), application overview |
| **Applications** | Register apps, manage API keys, configure rate limits and retry behavior |
| **Templates** | Create/edit HTML templates, preview with test variables, version history |
| **Audit Logs** | Full history of every action — who did what, when |
| **Playground** | Test the API interactively, see generated curl commands, watch live delivery feed |

---

## Key Design Decisions

- **Multi-tenant by design** — each user's applications and data are fully isolated
- **Async processing** — notifications are queued and processed by a background scheduler, keeping API response times fast
- **Provider-agnostic** — adding a new email provider (SendGrid, Mailgun, etc.) doesn't change the API contract
- **API key per application** — each of your services gets its own key with independent rate limits and configuration
- **Soft deletes** — nothing is permanently destroyed; templates and audit history are retained

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Backend | Java 21 · Spring Boot 3.2 · PostgreSQL |
| Frontend | React 18 · TypeScript · TailwindCSS |
| Auth | JWT (admin) · API Keys (platform) |
| Providers | SMTP · Brevo (extensible) |
| Deployment | Docker · GitHub Actions CI |

API docs at `http://localhost:8080/swagger-ui.html`

---

## License

Private — all rights reserved.
