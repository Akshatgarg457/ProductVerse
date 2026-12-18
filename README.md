# ProductVerse

ProductVerse is a product customization and marketplace web app. Customers can browse products, create designs in the Design Studio, preview products in 2D and 3D, save designs, share them with the community, and add products to a cart. The app also has brand and admin areas.

## Repository layout

| Path | Purpose |
| --- | --- |
| [`pv-frontend/`](pv-frontend/) | Active React 19 and Vite web app |
| [`pv-backend/backend/`](pv-backend/backend/) | Active Java 21 and Spring Boot API |

The Android Studio project is kept locally and is not part of this repository.

## Run locally

Install Java 21, Node.js 20 or newer, npm, and MySQL 8 or newer. The backend includes a Maven wrapper, so a separate Maven installation is optional.

1. Create a MySQL database and user:

   ```sql
   CREATE DATABASE productverse CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'productverse_user'@'localhost' IDENTIFIED BY 'choose_a_password';
   GRANT ALL PRIVILEGES ON productverse.* TO 'productverse_user'@'localhost';
   ```

2. In PowerShell, configure and start the backend:

   ```powershell
   cd pv-backend/backend
   Copy-Item .env.example .env
   notepad .env
   .\mvnw.cmd spring-boot:run
   ```

   Set `DB_PASSWORD` in `.env` to the password from step 1. Replace `JWT_SECRET` with a random secret of at least 32 characters. Flyway creates the tables on startup. The API runs at `http://localhost:8080/api/v1`.

3. Open a second PowerShell window at the repository root and start the frontend:

   ```powershell
   cd pv-frontend
   npm install
   npm run dev
   ```

   Open `http://localhost:5173`. The frontend uses `http://localhost:8080/api/v1` by default. To use another API URL, copy `pv-frontend/.env.example` to `.env.local` and change `VITE_API_BASE_URL`.

## Checks

From `pv-frontend/`, run `npm run build` to check the production build. From `pv-backend/backend/`, run `.\mvnw.cmd test` for backend tests. Integration tests require Docker.

## Current integration status

Design sharing and brand interest requests are available. A brand interest request does not buy a design. Payment and creator payouts require provider configuration and further integration before real purchases can be completed.

For more detail, see the [frontend guide](pv-frontend/README.md), [backend guide](pv-backend/backend/README.md), and [backend testing guide](pv-backend/backend/TESTING.md). Keep real credentials in local `.env` files; they are excluded from Git.
