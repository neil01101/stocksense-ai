# StockSense AI Frontend

This is the React frontend for StockSense AI.

The frontend connects to the Spring Boot backend for stock analysis, historical closing price data, the database-backed watchlist, and watchlist recommendations. It keeps sample data only as an initial display before the first search.

## Technologies

- React
- Vite
- Recharts
- CSS

## Install Dependencies

From the project root:

```bash
cd frontend
npm.cmd install
```

Run this again after Step 8 so Recharts is installed.

## Run the Frontend

```bash
npm.cmd run dev
```

## API Base URL

The frontend reads the backend URL from:

```text
VITE_API_BASE_URL
```

For local development, it falls back to:

```text
http://localhost:8080
```

Use `.env.example` as a template if you need a local `.env` file.

## Build for Netlify

```bash
npm.cmd run build
```

Netlify settings:

```text
Base directory: frontend
Build command: npm run build
Publish directory: dist
```

Set this Netlify environment variable:

```text
VITE_API_BASE_URL=https://YOUR_BACKEND_URL
```

## Open in Browser

Vite usually runs at:

```text
http://localhost:5173
```

If that port is busy, Vite will show a different local URL in the terminal.
