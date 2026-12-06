# ResolveX – Enterprise IT Service Management System

ResolveX is a role-based IT service management application for handling employee support requests, support-agent workflows, administrator operations, SLA monitoring, escalations, notifications, audit history and AI-assisted troubleshooting.

## Technology stack

- Java 17
- Spring Boot 4.1.2
- Spring MVC and Thymeleaf
- Spring Security with BCrypt password hashing and role-based access control
- Spring Data JPA / Hibernate
- MySQL
- Spring Mail (SMTP)
- Ollama with `qwen2.5:3b` by default
- Maven Wrapper

## Main capabilities

- Four roles: `SUPER_ADMIN`, `ADMIN`, `SUPPORT_AGENT` and `EMPLOYEE`
- Invitation-based account creation with 24-hour, single-use invitation links
- OTP-based password reset with expiry, attempt limits and resend cooldown
- Ticket creation, assignment, reassignment, comments and internal notes
- Ticket lifecycle: created, assigned, in progress, resolved, closed and reopened
- Priority-based response and resolution SLAs
- Scheduled SLA breach detection and escalation tracking
- In-app notifications and audit logs
- User profile and background image uploads
- Employee AI assistant powered by a locally running Ollama service
- Persistent AI conversation history, with the latest 10 messages supplied as context for a new AI response

## Requirements

1. JDK 17 or later
2. MySQL server
3. Git (for cloning the repository)
4. Ollama (only if the AI assistant is required)
5. A Gmail account with an App Password, or another SMTP service, for invitation and password-reset emails

The included Maven Wrapper downloads the configured Maven distribution on first use, so a separate Maven installation is not required when network access is available.

## Get the source code

```bash
git clone https://github.com/FarookTheCoder/ResolveX.git
cd ResolveX
```

The repository is private unless its owner changes the GitHub visibility. Anyone cloning it must have repository access.

## Database setup

Create the database in MySQL:

```sql
CREATE DATABASE supporthub_db;
```

The application uses the following default local URL:

```text
jdbc:mysql://localhost:3306/supporthub_db
```

The application uses Hibernate schema update (`JPA_DDL_AUTO=update` by default) to create/update tables during local development. Back up an existing database before running a new application version that changes entity mappings.

## Local configuration

Copy `.env.example` to `.env` in the project root and provide your own values:

```text
DB_URL=jdbc:mysql://localhost:3306/supporthub_db
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
MAIL_USERNAME=your_email@gmail.com
MAIL_PASSWORD=your_gmail_app_password
OLLAMA_BASE_URL=http://localhost:11434
OLLAMA_MODEL=qwen2.5:3b
```

Do not put your normal Gmail account password in `MAIL_PASSWORD`. Use a Gmail App Password when Gmail SMTP is used. Keep `.env` private; it is excluded by `.gitignore`.

### First Super Admin account

A new database needs an initial Super Admin. ResolveX supports a one-time bootstrap that is **disabled by default**.

For the first startup only, add these values to `.env`:

```text
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_ENABLED=true
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_NAME=Your Name
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_EMAIL=you@example.com
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_PASSWORD=use-a-strong-unique-password
```

The bootstrap creates a `SUPER_ADMIN` only when no Super Admin already exists. The password is stored using BCrypt. Passwords must contain at least 8 characters and must not exceed 72 bytes when encoded as UTF-8.

After the first successful startup:

1. Sign in using the configured Super Admin email and password.
2. Confirm the account exists and can open the Super Admin pages.
3. Set `RESOLVEX_BOOTSTRAP_SUPER_ADMIN_ENABLED=false`.
4. Remove the bootstrap password and other bootstrap values from `.env`.
5. Restart the application.

Do not enable bootstrap on an existing installation unless you specifically intend to initialize a database that has no Super Admin.

## Configure Ollama (AI assistant)

Install Ollama, then download the model configured by default:

```bash
ollama pull qwen2.5:3b
```

Make sure the Ollama service is running and reachable at `http://localhost:11434`. To use a different installed model, change `OLLAMA_MODEL` in `.env` to that model's exact Ollama name.

The main ticketing application can still be used without the AI assistant, but AI chat requests require a reachable Ollama service and an installed model.

## Run from the command line

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Alternatively, import the project into Spring Tool Suite as an Existing Maven Project, set the environment values, and run `SupportHubItServiceManagementSystemApplication`.

Open:

```text
http://localhost:8082
```

The root URL redirects through the dashboard route; unauthenticated visitors are directed to the login page.

## Account and access model

- The initial `SUPER_ADMIN` is created through the explicit bootstrap configuration above.
- A Super Admin can manage regular Admin accounts.
- Admins and Super Admins can invite employees and support agents.
- Only a Super Admin can invite or create a regular Admin.
- The invitation service does not allow a `SUPER_ADMIN` invitation.
- Users sign in through the application login page. There is no public Super Admin registration page.

## Uploaded files and runtime data

Profile and background images are stored under the application working directory in `uploads/profiles` and `uploads/backgrounds`. These folders are runtime data, not source code. They are excluded from Git. Back them up separately and use persistent storage when deploying the application.

The MySQL database contains users, tickets, comments, internal notes, notifications, audit records, invitation records, password-reset records and AI conversation history. Back up the database regularly.

## Build and verify

```bash
./mvnw clean test
```

On Windows:

```powershell
.\mvnw.cmd clean test
```

To build the executable JAR:

```bash
./mvnw clean package
```

The JAR is produced under `target/`. Run the packaged application with:

```bash
java -jar target/SupportHub_IT_Service_ManagementSystem-0.0.1-SNAPSHOT.jar
```

## Project structure

```text
src/main/java/com/supporthub
  config/       Application, security, SLA and bootstrap configuration
  controller/   MVC and REST controllers
  dto/          Request/response data transfer objects
  entity/       JPA entities
  enums/        Roles, ticket statuses, categories and priorities
  repository/   Spring Data repositories
  service/      Service interfaces and implementations

src/main/resources
  application.properties
  application-prod.properties
  templates/    Thymeleaf pages
```

## Security and release notes

- Keep `.env`, application secrets, uploaded files, logs and build output out of Git.
- Use unique production credentials and HTTPS.
- Keep the database and Ollama service on trusted networks; do not expose them publicly without appropriate network controls.
- Store uploads on persistent storage and back up uploads separately from the source repository.
- Configure a production SMTP account and verify invitation/password-reset delivery before opening the service to users.
- For production, use the `prod` profile and follow [DEPLOYMENT.md](DEPLOYMENT.md).

## License

Add the license selected for this project before distributing it publicly.
