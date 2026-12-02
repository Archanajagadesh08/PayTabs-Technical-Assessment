# React Frontend

From this folder run:

```powershell
npm install
npm run dev
```

Open `http://localhost:5173`. The Vite development server proxies `/api`, `/transaction`, and `/process` to Spring Boot at `http://localhost:8081`.

The backend requires `CARD_ENCRYPTION_KEY` and `CARD_LOOKUP_KEY` environment variables in the PowerShell session where Spring Boot is started. See the parent Java Banking System README for safe key-generation instructions.

The frontend does not persist credentials. It keeps the HTTP Basic header in component memory for the current page session and clears it on sign-out.
