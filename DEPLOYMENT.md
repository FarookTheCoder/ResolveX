# ResolveX deployment guide

This guide describes a generic Linux VM or private server deployment. The same environment variables can be configured in a container platform or managed hosting service.

## 1. Deployment components

ResolveX requires:

- A Java 17+ runtime
- A MySQL database reachable by the application
- SMTP credentials for invitation and password-reset email
- An Ollama service and the configured model if AI chat is enabled
- Persistent storage for the `uploads/` directory

The application listens on `PORT` (default `8082`). Put it behind a reverse proxy or load balancer that provides HTTPS.

## 2. Build the application

Build the JAR in a trusted build environment:

```bash
./mvnw clean test
./mvnw clean package
```

Copy the generated JAR from `target/` to the deployment host. Do not copy `.env`, IDE metadata, `target/`, or local `uploads/` into the Git repository.

## 3. Configure environment variables

Configure these values in the hosting platform's secret/environment-variable manager. Do not store production secrets in Git.

```text
SPRING_PROFILES_ACTIVE=prod
PORT=8082
DB_URL=jdbc:mysql://<MYSQL_HOST>:3306/supporthub_db
DB_USERNAME=<DB_USER>
DB_PASSWORD=<DB_PASSWORD>
MAIL_USERNAME=<SMTP_USERNAME>
MAIL_PASSWORD=<SMTP_PASSWORD>
OLLAMA_BASE_URL=http://<OLLAMA_HOST>:11434
OLLAMA_MODEL=qwen2.5:3b
```

For the first startup of a brand-new database only, temporarily set:

```text
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_ENABLED=true
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_NAME=<INITIAL_ADMIN_NAME>
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_EMAIL=<INITIAL_ADMIN_EMAIL>
RESOLVEX_BOOTSTRAP_SUPER_ADMIN_PASSWORD=<UNIQUE_STRONG_PASSWORD>
```

After the first successful startup and login, set the bootstrap flag to `false` and remove the bootstrap password and other bootstrap values from the hosting configuration. If the database already contains a Super Admin, leave bootstrap disabled.

## 4. Database schema mode

`application-prod.properties` defaults `JPA_DDL_AUTO` to `validate`. This is the safer setting for a database whose schema has already been initialized.

For a first deployment to an empty database, either:

1. Run a controlled initialization with `JPA_DDL_AUTO=update`, then switch it back to `validate`; or
2. Provision the schema from a separately reviewed SQL migration before starting with `validate`.

Back up the database before every schema-changing release. Do not leave automatic schema updates enabled indefinitely for a production system without a deliberate migration strategy.

## 5. Start the application

```bash
java -jar SupportHub_IT_Service_ManagementSystem-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

Confirm that the application connects to MySQL and that the login page is available through the HTTPS reverse-proxy URL.

## 6. Ollama and AI chat

The Ollama URL must be reachable from the application server, not merely from a developer's laptop. Install Ollama on a suitable host, pull the configured model, and set `OLLAMA_BASE_URL` to the private address of that service.

If no Ollama service is available, disable access to the AI feature through deployment/network configuration or provide a reachable Ollama service before enabling AI chat for employees.

## 7. Persistent uploads

Mount or configure persistent storage for the application working directory's `uploads/` folder. Preserve both:

```text
uploads/profiles/
uploads/backgrounds/
```

Do not store uploaded images only in an ephemeral container filesystem. Include the upload directory in the backup plan, with access restricted to the application service account.

## 8. Reverse proxy and HTTPS

Terminate HTTPS at a reverse proxy or managed load balancer. Forward requests to the application's internal port and preserve the original host/protocol headers. The production profile enables Spring's forwarded-header strategy.

Keep MySQL and Ollama on private network interfaces. Do not expose database ports or the Ollama API to the public internet.

## 9. Operational checklist

- [ ] JDK/runtime version is 17 or later.
- [ ] Production database is reachable and backed up.
- [ ] `JPA_DDL_AUTO=validate` is active after schema initialization.
- [ ] SMTP credentials are configured and invitation/password-reset mail is tested.
- [ ] Initial Super Admin is created and bootstrap is disabled afterwards.
- [ ] HTTPS is configured at the reverse proxy/load balancer.
- [ ] Ollama and the selected model are reachable, if AI chat is enabled.
- [ ] `uploads/` uses persistent storage.
- [ ] Database and upload backups are scheduled and restoration is documented.
- [ ] Logs and monitoring are configured without logging passwords, OTP values or other secrets.
