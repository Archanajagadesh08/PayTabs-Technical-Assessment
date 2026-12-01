# React Frontend

From this folder run:

```powershell
npm install
npm run dev
```

Open `http://localhost:5173`. The Vite development server proxies `/api`, `/transaction`, and `/process` to Spring Boot at `http://localhost:8080`.

The frontend does not persist credentials. It keeps the HTTP Basic header in component memory for the current page session and clears it on sign-out.
