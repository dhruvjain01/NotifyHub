# NotifyHub Admin Dashboard

A React single-page application for managing the NotifyHub notification platform. Provides administrators with application management, metrics visualization, audit log inspection, and provider health monitoring.

## Tech Stack

| Technology | Purpose |
|------------|---------|
| React 18 | UI library |
| TypeScript | Type safety |
| Vite | Build tool |
| Tailwind CSS | Styling |
| React Router 6 | Client-side routing |
| Axios | HTTP client |
| Lucide React | Icons |
| date-fns | Date formatting |

## Prerequisites

- Node.js 18+
- npm

## Setup

1. Clone the repository and navigate to the frontend directory:

```bash
cd frontend
```

2. Install dependencies:

```bash
npm install
```

3. Create your local environment file:

```bash
cp .env.example .env.development
```

4. Update `.env.development` with your backend API URL if needed.

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `VITE_API_BASE_URL` | Backend API base URL | `http://localhost:8080` |

Environment files:
- `.env.development` — local development
- `.env.production` — production build (update with your deployed API URL)

## Development

Start the development server:

```bash
npm run dev
```

The app will be available at `http://localhost:5173`.

## Build

Create a production build:

```bash
npm run build
```

This outputs optimized static files to the `dist/` directory. The build includes:
- Route-level code splitting (lazy-loaded pages)
- Vendor chunk separation (React, React Router, Axios)
- Tailwind CSS purging for minimal CSS bundle

Preview the production build locally:

```bash
npm run preview
```

## Deployment

### Cloudflare Pages

1. Connect your repository to Cloudflare Pages
2. Set build configuration:
   - **Build command:** `npm run build`
   - **Build output directory:** `dist`
   - **Root directory:** `frontend`
3. Add environment variable:
   - `VITE_API_BASE_URL` = your production API URL
4. Deploy — SPA fallback is handled by `public/_redirects`

### Vercel

1. Import your repository in Vercel
2. Set build configuration:
   - **Build command:** `npm run build`
   - **Output directory:** `dist`
   - **Root directory:** `frontend`
3. Add environment variable:
   - `VITE_API_BASE_URL` = your production API URL
4. Deploy — SPA fallback is handled by `vercel.json` rewrites

## Project Structure

```
frontend/
├── public/
│   └── _redirects          # Cloudflare Pages SPA fallback
├── src/
│   ├── api/                # API client, types, and endpoint modules
│   ├── auth/               # Authentication context and hooks
│   ├── theme/              # Dark/light mode provider
│   ├── components/
│   │   ├── layout/         # AppShell, Sidebar, Header
│   │   ├── toast/          # Toast notification system
│   │   └── ui/             # Shared UI components
│   ├── pages/              # Route-level page components
│   ├── router/             # React Router config and route guard
│   └── utils/              # Utility functions
├── .env.example            # Environment variable template
├── .env.production         # Production env config
├── vercel.json             # Vercel SPA rewrite rules
├── vite.config.ts          # Vite build configuration
├── tailwind.config.js      # Tailwind CSS configuration
└── package.json
```

## Linting

```bash
npm run lint
```
