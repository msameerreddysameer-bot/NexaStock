# 📱 NexaStock — Electronics Inventory & Sales Manager

A desktop-based Inventory and Sales Management System for an electronics retail store, built with **Pure Java**, **Java Swing**, **JDBC**, and **MySQL**. Demonstrates core and advanced OOP concepts including encapsulation, inheritance, polymorphism, abstraction, interfaces, multithreading, exception handling, collections framework, and file handling. Follows **MVC architecture** with role-based access control.

---

## 🧰 Tech Stack

| Technology | Purpose |
|---|---|
| Java 17+ | Core language |
| Java Swing | Desktop GUI |
| MySQL 8.x | Database |
| JDBC | Database connectivity |
| Maven | Build & dependency management |
| JUnit 5 | Unit testing |
| MVC Architecture | Code structure pattern |
| Java Collections Framework | Data management |
| Multithreading | Clock, stock monitor, auto-backup |
| File Handling | Audit log file output |

---

## ✅ Prerequisites

Before running this project, make sure you have the following installed:

- **Java JDK 17 or higher** → https://www.oracle.com/java/technologies/downloads/
- **Apache Maven 3.6+** → https://maven.apache.org/download.cgi
- **XAMPP** (for MySQL) → https://www.apachefriends.org/ *(or any MySQL 8.x server)*

Verify installations by running:
```bash
java -version
mvn -version
```

---

## 🗂️ Project Structure

```
nexastock-java-desktop/
├── src/
│   └── main/
│       ├── java/com/gadgetgalaxy/
│       │   ├── controller/       # AppController (MVC Controller)
│       │   ├── dao/              # Data Access Objects (DB queries)
│       │   ├── exception/        # Custom exceptions
│       │   ├── main/             # Main.java (entry point)
│       │   ├── model/            # Entity classes (Product, Sale, User...)
│       │   ├── service/          # Business logic layer
│       │   ├── util/             # DBConnection, FileUtil, InvoiceGenerator
│       │   └── view/             # Swing UI forms (Dashboard, LoginForm...)
│       └── resources/
│           └── database/
│               └── nexastock_db.sql    # Database schema + sample data
├── pom.xml                       # Maven build config
└── README.md
```

---

## ⚙️ Setup & Run Guide (A to Z)

### Step 1 — Start MySQL via XAMPP

1. Open **XAMPP Control Panel**
2. Click **Start** next to **MySQL**
3. Confirm it shows green / "Running"

> By default, XAMPP MySQL runs on port `3306` with username `root` and **no password**.

---

### Step 2 — Import the Database Schema

Create the `nexastock_db` database and import `src/main/resources/database/nexastock_db.sql`:

**On macOS / Linux:**
```bash
mysql -u root -e "CREATE DATABASE IF NOT EXISTS nexastock_db;"
mysql -u root nexastock_db < src/main/resources/database/nexastock_db.sql
```

**On Windows (XAMPP):**
```bash
"C:\xampp\mysql\bin\mysql.exe" -u root -e "CREATE DATABASE IF NOT EXISTS nexastock_db;"
"C:\xampp\mysql\bin\mysql.exe" -u root nexastock_db < "src\main\resources\database\nexastock_db.sql"
```

Or use **phpMyAdmin**:
1. Open browser → go to `http://localhost/phpmyadmin`
2. Create a database named `nexastock_db` and select it
3. Click **Import** tab
4. Choose file: `src/main/resources/database/nexastock_db.sql`
5. Click **Go**

This will populate the `nexastock_db` database with all tables and sample data.

---

### Step 3 — Configure Database Connection (`.env`)

`DBConnection.java` reads database credentials from a `.env` file (checking the current working directory, the JAR directory, and `~/.nexastock/.env` for installed `.app`/`.exe` bundles).

Copy `.env.example` to `.env` and fill in your credentials:

```bash
cp .env.example .env
```

**Local MySQL (`.env`):**
```env
DB_HOST=localhost
DB_PORT=3306
DB_NAME=nexastock_db
DB_USER=root
DB_PASSWORD=your_mysql_password
DB_USE_SSL=false
```

---

### Hosting MySQL on Railway (Optional Cloud Database)

1. Sign in at [railway.app](https://railway.app), open your project, and click **+ New** → **Database** → **Add MySQL**.
2. Open the new **MySQL** service → **Variables** (or **Connect**) tab and copy the **public** connection values:
   - `MYSQLHOST` (e.g. `junction.proxy.rlwy.net`)
   - `MYSQLPORT` (public proxy port, e.g. `41234`)
   - `MYSQLDATABASE` (usually `railway`)
   - `MYSQLUSER` (usually `root`)
   - `MYSQLPASSWORD`
3. Import the schema and sample data into Railway MySQL:
   ```bash
   mysql -h <MYSQLHOST> -P <MYSQLPORT> -u <MYSQLUSER> -p<MYSQLPASSWORD> <MYSQLDATABASE> < src/main/resources/database/nexastock_db.sql
   ```
4. Update `.env` (or `~/.nexastock/.env` when launching the packaged `.app`/`.exe`) with your Railway values:
   ```env
   DB_HOST=<MYSQLHOST>
   DB_PORT=<MYSQLPORT>
   DB_NAME=<MYSQLDATABASE>
   DB_USER=<MYSQLUSER>
   DB_PASSWORD=<MYSQLPASSWORD>
   DB_USE_SSL=false
   ```

---

### Step 4 — Build the Project

In the project root directory, run:

```bash
mvn clean compile
```

Expected output:
```
[INFO] BUILD SUCCESS
```

---

### Step 5 — Run the Tests

Run the JUnit 5 test suite:

```bash
mvn test
```

---

### Step 6 — Run the Application

**On Windows PowerShell:**
```powershell
mvn exec:java "-Dexec.mainClass=com.gadgetgalaxy.main.Main"
```

**On Windows CMD / macOS / Linux:**
```bash
mvn exec:java -Dexec.mainClass=com.gadgetgalaxy.main.Main
```

The login window will open.

---

## 🔐 Default Login Credentials

| Role | Username | Password |
|---|---|---|
| Store Manager | `admin` | `admin123` |
| Sales Representative | `sales` | `sales123` |

> Passwords are stored as **SHA-256 hashes** in the database.

---

## 🖥️ Features by Role

### Store Manager (`admin`)
- Full Dashboard with revenue, sales, product, and stock stats
- Product management (Add / Edit / Delete)
- Inventory management with low stock alerts
- Sales processing and invoice generation
- User account management
- Sales & inventory reports
- Audit log viewer

### Sales Representative (`sales`)
- Dashboard overview
- Browse products and inventory
- Process sales transactions
- Generate customer invoices

---

## 🧵 Background Threads

The application runs 3 daemon threads automatically after login:

| Thread | Interval | Purpose |
|---|---|---|
| Clock Thread | Every 1 second | Updates live clock in top bar |
| Low Stock Monitor | Every 30 seconds | Alerts if any product is below reorder level |
| Auto-Backup Thread | Every 60 seconds | Backs up inventory data to file |

---

## 📄 Invoice & File Output

- Invoices are generated as `.txt` files upon completing a sale
- Audit logs are written to a local log file via `FileUtil`
- Default output directory: project root `/invoices/` and `/logs/`

---

## 🛠️ Troubleshooting

| Problem | Solution |
|---|---|
| `Communications link failure` | MySQL is not running — start it in XAMPP Control Panel |
| `Access denied for user 'root'` | Wrong password in `.env` — set `DB_PASSWORD` in `.env` (or `~/.nexastock/.env`) |
| `Invalid username or password` on login | Password hash mismatch — re-run `nexastock_db.sql` to reset user data |
| Icons not showing | Requires Windows 10/11 with **Segoe UI Emoji** font (built-in) |
| `BUILD FAILURE` on PowerShell | Wrap the `-D` argument in quotes: `"-Dexec.mainClass=..."` |
| `Unknown lifecycle phase` error | Same as above — PowerShell parses `=` differently |

---

## 🎓 OOP Concepts Demonstrated

| Concept | Where Used |
|---|---|
| **Encapsulation** | All model classes (`Product`, `User`, `Sale`, etc.) |
| **Inheritance** | `Smartphone`, `Laptop`, `Tablet`, `Accessory` extend `Product`; `StoreManager`, `SalesRepresentative` extend `User` |
| **Polymorphism** | `Product` references used for all product subtypes |
| **Abstraction** | Abstract `Product` and `User` base classes |
| **Interfaces** | `DAO<T>` generic interface implemented by all DAOs |
| **Multithreading** | Clock, LowStockMonitor, AutoBackup threads in `Dashboard` |
| **Exception Handling** | Custom exceptions: `DatabaseException`, `AuthenticationException`, `ValidationException`, `InsufficientStockException` |
| **Collections Framework** | `List`, `Queue` used throughout services and connection pool |
| **File Handling** | `FileUtil` for audit logs, `InvoiceGenerator` for invoice `.txt` files |

---

## 📦 Build & Package (Fat JAR, macOS `.dmg`/`.app`, Windows `.exe`)

### 1. Executable Fat JAR (Cross-Platform)
Build a self-contained JAR (including `mysql-connector-j`) and run it:
```bash
mvn clean package
java -jar target/nexastock-java-desktop-1.0-SNAPSHOT.jar
```
Output JAR: `target/nexastock-java-desktop-1.0-SNAPSHOT.jar`

### 2. Native macOS Installer (`.app` & `.dmg` with Bundled Java Runtime)
Run on macOS (JDK 17+):
```bash
./package-mac.sh
```
Outputs in `dist/`:
- `dist/NexaStock.app`
- `dist/NexaStock-1.0.0.dmg`

### 3. Native Windows Installer (`.exe` with Bundled Java Runtime)
Run on Windows (JDK 17+ and WiX Toolset 3.x):
```cmd
package-win.bat
```
Output in `dist/`:
- `dist\NexaStock-1.0.0.exe`

### 4. Automated GitHub Actions Build (Windows `.exe` + macOS `.dmg`)
Push to `main` (or push a tag like `v1.0.0`, or trigger **Run workflow** manually) to run [build-installers.yml](.github/workflows/build-installers.yml), which builds and uploads both `NexaStock-Windows-Installer` (`.exe`) and `NexaStock-macOS-Installer` (`.dmg`) artifacts.

> **Using `.env` with `.app` / `.exe`:** Save your `.env` at `~/.nexastock/.env` (`%USERPROFILE%\.nexastock\.env` on Windows) so the installed desktop app can find your Local or Railway credentials regardless of launch directory.

---

*Developed as a Java OOP course project demonstrating enterprise-level desktop application design patterns.*
