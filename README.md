# 📱 NexaStock — Electronics Inventory & Sales Manager

**NexaStock** is a desktop Inventory and Sales Management System for electronics retail stores, built with **Java 17+**, **Java Swing**, **JDBC**, and **MySQL 8.x**. It follows a layered **MVC + Service + DAO architecture**, supports both local and TLS-encrypted cloud MySQL (Railway), includes a **JUnit 5** test suite, and packages into standalone **Windows (`.exe`/`.msi`)** and **macOS (`.dmg`/`.app`)** desktop applications with a bundled Java runtime.

---

## 📋 Problem Statement & Objectives

### Problem Statement
Small and medium electronics retail stores often track stock levels, device specifications (RAM, storage, OS, screen size, warranty), supplier relationships, and point-of-sale billing using manual spreadsheets or disconnected tools. This causes overselling out-of-stock products, delayed low-stock replenishment, inconsistent invoice numbering, and poor auditability across staff roles.

### Project Objectives
- Provide a unified, role-based desktop application for managing electronics catalogs, inventory stock, suppliers, customers, and point-of-sale (POS) checkout.
- Guarantee stock accuracy through atomic JDBC database transactions with row-level locking (`SELECT ... FOR UPDATE`) and automatic stock restoration on sale deletion.
- Maintain accountability via persistent database and file-system audit logs plus generated text invoices and CSV reports.
- Support multi-computer access to a shared cloud MySQL database (Railway) over TLS without requiring end users to install Java, Maven, or a local database server.

---

## 👥 Users, Requirements & Constraints

### Users & Stakeholders
- **Store Manager (`admin`):** Full control over products, inventory, reorder thresholds, categories, brands, suppliers, product-supplier links, customers, sales, user accounts, reports, and audit logs.
- **Sales Representative (`sales`):** Views dashboard stats (including estimated 2% sales commission), browses products/inventory/customers, processes POS checkouts, and views/prints invoices.
- **Customers:** Walk-in or registered buyers receiving itemized invoices with warranty validity.

### Functional Requirements
1. **Authentication & RBAC:** Secure sign-in (`PBKDF2WithHmacSHA256` with transparent upgrade for legacy SHA-256 seeds) and active/inactive account checks.
2. **Product Catalog Management:** Polymorphic management of `Smartphone`, `Laptop`, `Tablet`, and `Accessory` models with category-specific specifications and thumbnail images.
3. **Inventory & Low-Stock Monitoring:** Real-time stock additions, configurable reorder levels, low-stock table highlighting, and background monitoring banner.
4. **POS Checkout & Invoice Generation:** Multi-item cart, walk-in/existing/new customer selection, `PaymentMethod` enum (`CASH`, `CARD`, `MOBILE`), unique `invoice_no` generation, `.txt` invoice generation, and transactional sale deletion with stock restoration.
5. **Reporting & Backups:** Sales revenue summaries, CSV exports (sales, inventory, audit logs), and automated periodic inventory CSV backups.

### Non-Functional Requirements & Constraints
- **Security:** Database credentials stored outside source code in `.env` / `~/.nexastock/.env`; remote MySQL connections default to `DB_SSL_MODE=REQUIRED`; prepared statements used for all queries.
- **Reliability & Concurrency:** Transactional checkouts with `FOR UPDATE` row locking and unique invoice constraint (`uq_sales_invoice_no`).
- **Portability:** Runs on Windows and macOS; runtime outputs (`logs`, `backups`, `reports`, `invoices`, `images`) resolve to a writable user-data directory (`~/.nexastock` when installed in read-only app bundles).
- **Constraints:** Desktop UI built in Java Swing + JDBC (no web browser required); requires network connectivity when pointed at a shared Railway MySQL database.

---

## 🧰 Tech Stack

| Technology | Purpose |
|---|---|
| Java 17+ | Core language & OOP design |
| Java Swing | Cross-platform Desktop GUI |
| MySQL 8.x (Local or Railway) | Relational database |
| JDBC (`mysql-connector-j 8.3.0`) | Database connectivity & transactions |
| Maven + `maven-shade-plugin` | Dependency management & executable fat JAR |
| JUnit 5 (`5.10.2`) | Automated unit & service testing |
| `jpackage` + GitHub Actions | Native Windows (`.exe`/`.msi`) & macOS (`.dmg`) installers |

---

## 🏗️ System Architecture & Diagrams

NexaStock follows a layered **MVC + Service + DAO** architecture:

```mermaid
flowchart LR
    UI["Swing Views (LoginForm, Dashboard, SalesForm...)"] --> AC["AppController"]
    UI --> SV["Service Layer (Auth, Product, Inventory, Sales, Report)"]
    AC --> SV
    SV --> DAO["DAO Layer (DAO&lt;T&gt; + PreparedStatements)"]
    DAO --> DB[("MySQL 8.x (Local / Railway TLS)")]
    SV --> FS["FileUtil &amp; InvoiceGenerator (~/.nexastock or project root)"]
```

### Checkout Activity Flow

```mermaid
flowchart TD
    A["Add Products to Cart"] --> B["Select Customer &amp; PaymentMethod (CASH/CARD/MOBILE)"]
    B --> C["SalesService.processCheckout()"]
    C --> D["Start JDBC Transaction (setAutoCommit = false)"]
    D --> E["Lock Inventory Rows (SELECT ... FOR UPDATE)"]
    E -->|"Stock &lt; Requested"| F["Rollback &amp; Throw InsufficientStockException"]
    E -->|"Stock OK"| G["Insert Sale (Retry Invoice No if Concurrent Collision)"]
    G --> H["Insert SaleItems &amp; Deduct Inventory"]
    H --> I["Commit Transaction &amp; Write Invoice .txt + Audit Log"]
```

Design diagrams included in the repository:
- [usecase diagram.drawio](usecase%20diagram.drawio) — Actors and 11 system use cases
- [Sequence Diagram.drawio](Sequence%20Diagram.drawio) — Login, background threads, product/inventory management, POS checkout, and logout sequences
- [class diagram.drawio](class%20diagram.drawio) — Database entity-relationship structure across 12 tables

---

## 🗂️ Project Structure & Modules

```
nexastock-java-desktop/
├── .github/workflows/
│   └── build-installers.yml        # Automated CI build, test, Windows .exe/.msi & macOS .dmg
├── docs/screenshots/               # GUI screenshots embedded in README documentation
├── src/
│   ├── main/
│   │   ├── java/com/gadgetgalaxy/
│   │   │   ├── controller/         # AppController (central service & user session coordinator)
│   │   │   ├── dao/                # Generic DAO<T> + 10 JDBC DAOs
│   │   │   ├── exception/          # Custom exceptions (Auth, DB, Stock, Validation)
│   │   │   ├── main/               # Main.java (Swing UI entry point + shutdown hook)
│   │   │   ├── model/              # Product/User hierarchies, PaymentMethod enum, Entities
│   │   │   ├── service/            # Business logic, RBAC checks, PBKDF2 hashing, reporting
│   │   │   ├── util/               # DBConnection, FileUtil, InvoiceGenerator, ValidationUtil
│   │   │   └── view/               # 14 Swing UI panels, dialogs, custom JRoundedButton
│   │   └── resources/database/
│   │       └── nexastock_db.sql    # Canonical MySQL schema + sample seed data
│   └── test/java/com/gadgetgalaxy/ # JUnit 5 unit & service test suite (10 test classes)
├── .env.example                    # Template for Local / Railway MySQL credentials
├── nexastock_db.sql                # Root copy of MySQL schema & seed data
├── package-mac.sh                  # Local macOS .app & .dmg jpackage script
├── package-win.bat                 # Local Windows .exe jpackage script
├── pom.xml                         # Maven config (compiler, surefire, exec, shade)
└── README.md
```

---

## 🎓 OOP Concepts & Key Algorithms

### OOP Concepts Implemented
| Concept | Where Implemented |
|---|---|
| **Encapsulation** | Private fields with getters/setters across all `model/` classes (`Product`, `User`, `Sale`, `SaleItem`, `Inventory`, `Customer`, `Supplier`, `Category`, `Brand`) |
| **Inheritance** | `Smartphone`, `Laptop`, `Tablet`, `Accessory` extend `Product`; `StoreManager`, `SalesRepresentative` extend `User` |
| **Polymorphism** | `Product` and `User` base references used across `ProductDAO`, `UserDAO`, `ProductForm`, and `Dashboard` |
| **Abstraction** | `abstract class Product` (`getProductType()`) and `abstract class User` (`getRoleName()`) |
| **Interfaces & Generics** | `DAO<T>` implemented by entity DAOs; `SwingWorker<User, Void>` in `LoginForm` |
| **Enumerations** | `PaymentMethod` (`CASH`, `CARD`, `MOBILE`) with `fromString(String)` parser |
| **Static & Final** | Utility classes (`DBConnection`, `FileUtil`, `ValidationUtil`, `InvoiceGenerator`, `UIConstants`) |
| **Exception Handling** | Custom checked exceptions (`AuthenticationException`, `DatabaseException`, `InsufficientStockException`, `ValidationException`) + JDBC cleanup |
| **Multithreading** | `ClockThread` (1s), `LowStockMonitorThread` (30s non-blocking banner), `AutoBackupThread` (60s) cleanly interrupted on logout/exit |

### Core Algorithms
- **Password Security (`AuthenticationService`):** Uses `PBKDF2WithHmacSHA256` (65,536 iterations, 16-byte random `SecureRandom` salt, constant-time `MessageDigest.isEqual`), with transparent migration of legacy SHA-256 seed hashes on login.
- **Transactional Checkout (`SalesDAO.processSaleTransaction`):** Aggregates requested quantities per `product_id`, locks rows with `SELECT quantity_in_stock FROM inventory WHERE product_id = ? FOR UPDATE`, computes `MAX` daily invoice sequence (`INV-yyyyMMdd-XXXX`) with duplicate-key retry, inserts `sales` & `sale_items`, and deducts inventory atomically.
- **Transactional Sale Deletion (`SalesDAO.deleteSaleAndRestoreStock`):** Locks the sale row, restores `inventory.quantity_in_stock` for `COMPLETED` sales, and deletes the sale inside one transaction.
- **Low-Stock Detection (`Inventory.isLowStock`):** Flags items where `quantity_in_stock <= reorder_level`.

---

## 🗄️ Database Design

12 normalized InnoDB tables (`nexastock_db`): `roles`, `users`, `categories`, `brands`, `products`, `inventory`, `customers`, `suppliers`, `product_suppliers`, `sales` (with `CONSTRAINT uq_sales_invoice_no UNIQUE (invoice_no)`), `sale_items`, and `audit_logs`.

> **Security Best Practice for Shared Railway Hosting:** Create a dedicated MySQL user scoped strictly to `nexastock_db` instead of sharing `root` credentials:
> ```sql
> CREATE USER 'nexastock_app'@'%' IDENTIFIED BY 'strong_app_password';
> GRANT SELECT, INSERT, UPDATE, DELETE ON nexastock_db.* TO 'nexastock_app'@'%';
> FLUSH PRIVILEGES;
> ```

---

## 🖥️ GUI Overview

| Screen | Role Access | Capabilities |
|---|---|---|
| **LoginForm** | All | Animated dark UI, show/hide password toggle, async `SwingWorker` login, built-in **Database Settings** modal |
| **Dashboard** | All | Sidebar navigation, live clock, live DB health indicator, non-blocking low-stock banner, role-tailored KPI cards & newest 5 sales |
| **ProductForm** | View: All / Edit: Manager | Search, thumbnail preview, dynamic category-specific device spec inputs (`OS`, `Processor`, `RAM`, `Storage`, `Screen`, `Stylus`, `Wireless`) |
| **InventoryForm** | Add Stock: All / Reorder: Manager | Stock & reorder levels, low-stock orange highlighting, live filtering |
| **SalesForm** | Checkout: All / Delete: Manager | Cart management, walk-in/existing/new customer, `PaymentMethod` selector, invoice preview, stock-restoring sale delete |
| **CustomersForm** | View: All / Edit: Manager | Searchable table + `ValidationUtil` phone/email checks |
| **UserManagementForm** | Manager | Create/edit/toggle/delete staff accounts with PBKDF2 password hashing |
| **ReportsForm** | Manager | Revenue metrics, audit log viewer, CSV exports, manual backup trigger |
| **Category / Brand / Supplier / ProductSupplier Forms** | Manager | Full CRUD & many-to-many supplier mapping |

### Application Screenshots

| Login (`LoginForm`) | Store Manager Dashboard (`Dashboard`) |
|---|---|
| ![LoginForm](docs/screenshots/01-login.png) | ![Store Manager Dashboard](docs/screenshots/02-dashboard-manager.png) |

| Sales Representative Dashboard (`RBAC` & 2% Commission) | Product Catalog (`ProductForm` — Polymorphic Types) |
|---|---|
| ![Sales Representative Dashboard](docs/screenshots/03-dashboard-sales-rep.png) | ![Product Catalog](docs/screenshots/04-products.png) |

| Inventory & Reorder Monitoring (`InventoryForm`) | Point of Sale & History (`SalesForm`) |
|---|---|
| ![Inventory Monitoring](docs/screenshots/05-inventory.png) | ![Sales POS](docs/screenshots/06-sales-pos.png) |

#### Reports, Audit Logs & CSV Exports (`ReportsForm`)
![Reports & Audit Logs](docs/screenshots/07-reports-audit.png)

---

## ⚙️ Setup, Configuration & Run Guide

### Step 1 — Choose Database Hosting (Cloud Railway OR Local MySQL)

#### Option A: Cloud MySQL on Railway (Shared Across Computers)
1. In [railway.app](https://railway.app), deploy a **MySQL** service and copy the **public** connection values from **Variables / Connect** (`MYSQLHOST`, public `MYSQLPORT`, `MYSQLUSER`, `MYSQLPASSWORD`).
2. Create `nexastock_db` and import the schema:
   ```bash
   mysql -h <MYSQLHOST> -P <MYSQLPORT> -u root -p<MYSQLPASSWORD> -e "CREATE DATABASE IF NOT EXISTS nexastock_db CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
   mysql -h <MYSQLHOST> -P <MYSQLPORT> -u root -p<MYSQLPASSWORD> nexastock_db < src/main/resources/database/nexastock_db.sql
   ```

#### Option B: Local MySQL (Homebrew / XAMPP)
```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS nexastock_db;"
mysql -u root -p nexastock_db < src/main/resources/database/nexastock_db.sql
```
*(Windows XAMPP: replace `mysql` with `"C:\xampp\mysql\bin\mysql.exe"`.)*

---

### Step 2 — Configure `.env` (or Use the In-App `Database Settings` Button)

Copy `.env.example` to `.env` (for dev runs) or `~/.nexastock/.env` (used automatically by installed `.app`/`.exe` bundles):

```bash
cp .env.example .env
```

Example `.env` for Railway:
```env
DB_HOST=<MYSQLHOST>
DB_PORT=<MYSQLPORT>
DB_NAME=nexastock_db
DB_USER=nexastock_app
DB_PASSWORD=<YOUR_PASSWORD>
DB_SSL_MODE=REQUIRED
```

> **End Users Using `.exe` / `.dmg`:** Launch NexaStock and click **Database Settings** on the login screen to enter your server details once; settings are saved automatically to `~/.nexastock/.env` (`%USERPROFILE%\.nexastock\.env` on Windows).

---

### Step 3 — Build, Test & Run from Source

```bash
# 1. Compile
mvn clean compile

# 2. Run JUnit 5 test suite
mvn test

# 3. Package executable fat JAR (includes MySQL JDBC driver)
mvn clean package

# 4. Run fat JAR (or use mvn exec:java -Dexec.mainClass=com.gadgetgalaxy.main.Main)
java -jar target/nexastock-java-desktop-1.0-SNAPSHOT.jar
```

*(On Windows PowerShell, wrap `-D` properties in quotes: `mvn exec:java "-Dexec.mainClass=com.gadgetgalaxy.main.Main"`.)*

### Default Login Credentials
| Role | Username | Password |
|---|---|---|
| Store Manager | `admin` | `admin123` |
| Sales Representative | `sales` | `sales123` |

---

## 📦 Native Desktop Installers (Windows `.exe`/`.msi` & macOS `.dmg`)

Users installing the packaged apps do **not** need Java, JDK, Maven, or a local MySQL server installed.

- **macOS (`.app` & `.dmg`):**
  ```bash
  ./package-mac.sh
  ```
  Outputs: `dist/NexaStock.app` and `dist/NexaStock-1.0.0.dmg`. *(Unsigned local builds can be opened via Right-Click → Open on first launch; public distribution requires Apple Developer ID signing + notarization.)*

- **Windows (`.exe` / `.msi`):**
  Requires JDK 17+ and WiX Toolset 3.x:
  ```cmd
  package-win.bat
  ```
  *(Automated CI in [.github/workflows/build-installers.yml](.github/workflows/build-installers.yml) builds both Windows `.exe`/`.msi` and macOS `.dmg` with SHA-256 checksums on `windows-latest` and `macos-latest` runners, and attaches them to GitHub Releases on `v*` tags.)*

---

## 🧪 Testing Methodology & Results

Unit and service tests use **JUnit 5 (`5.10.2`)** with DAO test doubles so business rules, calculations, validation, and configuration logic run deterministically without requiring a live MySQL instance.

Latest verified `mvn -B test` execution:
- **Total:** `28` tests run, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESS`)
  - `ValidationUtilTest`: 6 passed (empty, email, phone, positive/non-negative bounds, password strength)
  - `DBConnectionTest`: 3 passed (`.env` parsing with `#` in passwords, SSL mode defaults, JDBC URL construction)
  - `InvoiceCalculationTest`: 2 passed (`SaleItem` subtotal updates, invoice grand total & `PaymentMethod` formatting)
  - `InventoryTest`: 3 passed (`isLowStock` below/at/above reorder threshold)
  - `PaymentMethodTest`: 2 passed (case-insensitive parsing, invalid/blank rejection)
  - `ProductServiceTest`: 2 passed (manager RBAC enforcement, duplicate code rejection, spec serialization & inventory init)
  - `AuthenticationServiceTest`: 4 passed (missing user, wrong password, inactive user, legacy SHA-256 → PBKDF2 auto-upgrade)
  - `ReportServiceTest`: 1 passed (sales revenue, completed/cancelled count, average order value)
  - `InventoryServiceTest`: 2 passed (stock increment, manager RBAC & negative reorder validation)
  - `SalesServiceTest`: 3 passed (insufficient-stock propagation, empty cart/null payment rejection, manager-only sale deletion & stock restoration)

---

## 🛠️ Troubleshooting & Conclusions

### Troubleshooting
| Problem | Solution |
|---|---|
| `Communications link failure` | Check MySQL service or click **Database Settings** on Login to verify Railway host/port |
| `Access denied for user` | Check `DB_USER` / `DB_PASSWORD` in `.env` or `~/.nexastock/.env` |
| `Invalid username or password` | Verify `nexastock_db.sql` was imported cleanly into `nexastock_db` |
| PowerShell `BUILD FAILURE` | Quote Maven `-D` flags: `"-Dexec.mainClass=com.gadgetgalaxy.main.Main"` |

### Conclusions
NexaStock delivers a complete electronics inventory and POS desktop workflow combining layered Java OOP architecture, Swing UI, transactional JDBC persistence over TLS, JUnit 5 verification, and automated cross-platform desktop packaging.
