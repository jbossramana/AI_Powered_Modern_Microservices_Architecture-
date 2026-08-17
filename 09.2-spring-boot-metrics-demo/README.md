# Spring Boot REST API + Prometheus + Grafana Monitoring

A ready-to-run Spring Boot 4 project with a small REST API (`/api/users`, `/api/hello`),
Actuator + Micrometer wired up to expose Prometheus metrics, plus config and steps to
run Prometheus and Grafana on Windows and build a dashboard.

## Project layout

```
springboot-metrics-demo/
├── pom.xml
├── src/main/java/com/example/metricsdemo/
│   ├── MetricsDemoApplication.java
│   ├── controller/HelloController.java
│   ├── controller/UserController.java
│   ├── model/User.java
│   └── service/UserService.java        # includes custom counters/gauge
├── src/main/resources/application.yml
└── prometheus/prometheus.yml           # scrape config -> localhost:8080
```

## 1. Requirements

- Java 21+ (`java -version`)
- Maven 3.9+ (or just open the folder in IntelliJ / VS Code with the Java extension —
  both will download dependencies automatically)

## 2. Run the Spring Boot app

From the project folder:

```
mvn spring-boot:run
```

or build a jar and run it:

```
mvn clean package
java -jar target/metrics-demo.jar
```

The app starts on **http://localhost:8080**.

Try it out:

1. Get All Users
curl "http://localhost:8080/api/users"

2. Create a New User
curl -X POST "http://localhost:8080/api/users" ^
  -H "Content-Type: application/json" ^
  -d "{\"name\":\"Alice\",\"email\":\"alice@test.com\"}"
  
3. Health Check
curl "http://localhost:8080/actuator/health"

4. Prometheus Metrics
curl "http://localhost:8080/actuator/prometheus"


Custom metrics exposed (in addition to the standard JVM/HTTP ones):
- `app_users_created_total`
- `app_users_deleted_total`
- `app_users_current`

## 3. Install & run Prometheus on Windows

1. Download the Windows zip from the official releases page:
   https://prometheus.io/download/ (grab `prometheus-*.windows-amd64.zip`)
2. Extract it, e.g. to `C:\prometheus`.
3. Copy this project's `prometheus\prometheus.yml` into that folder, replacing the
   default one (it's already set up to scrape `localhost:8080/actuator/prometheus`
   every 5 seconds).
4. Open **Command Prompt** or **PowerShell** in `C:\prometheus` and run:
   ```
   prometheus.exe --config.file=prometheus.yml
   ```
5. Prometheus is now running at **http://localhost:9090**.
   - Go to `Status → Targets` and confirm `spring-boot-metrics-demo` shows **UP**
     (make sure the Spring Boot app is running first).
   - Try a query like `app_users_created_total` or `http_server_requests_seconds_count`
     in the Graph tab.

> If Windows Defender/Firewall prompts you, allow access so Prometheus can bind to its port.

## 4. Install & run Grafana on Windows

1. Download the Windows installer or zip from:
   https://grafana.com/grafana/download?platform=windows
2. **Installer route (easiest):** run the `.msi`, accept defaults. It installs Grafana
   as a Windows service and starts it automatically.
   **Zip route:** extract, e.g. to `C:\grafana`, then from that folder run:
   ```
   .\bin\grafana-server.exe
   ```
3. Open a browser to **http://localhost:3000**.
4. Log in with the default credentials `admin` / `admin` (it will ask you to set a new
   password on first login).

## 5. Connect Grafana to Prometheus

1. In Grafana, go to **Connections → Data sources → Add data source**.
2. Choose **Prometheus**.
3. Set the URL to `http://localhost:9090`.
4. Click **Save & Test** — you should see a success message.

## 6. Build a dashboard

1. Go to **Dashboards → New → New Dashboard → Add visualization**.
2. Pick the Prometheus data source.
3. Add panels with queries such as:
   - `rate(http_server_requests_seconds_count[1m])` — request rate
   - `http_server_requests_seconds_sum / http_server_requests_seconds_count` — avg latency
   - `app_users_created_total` — custom counter from this app
   - `app_users_current` — custom gauge from this app
   - `jvm_memory_used_bytes{area="heap"}` — JVM heap usage
   - `process_cpu_usage` — CPU usage
4. Save the dashboard.

Optional shortcut: Grafana has a ready-made **JVM (Micrometer)** dashboard you can
import instead of building one from scratch — go to **Dashboards → New → Import** and
use ID `4701` (JVM Micrometer) from grafana.com.

## 7. Generate some traffic to see metrics move

While the app is running, hit the API a few times (PowerShell example):

```powershell
1..20 | ForEach-Object {
  Invoke-RestMethod -Uri "http://localhost:8080/api/hello?name=test$_" -Method GET
}
```

Then watch the graphs update in Grafana within a few seconds (matches the 5s scrape interval).

## Stopping everything

- Spring Boot: `Ctrl+C` in its terminal
- Prometheus: `Ctrl+C` in its terminal
- Grafana: `Ctrl+C` in its terminal (zip route) or `net stop grafana` (if installed as a service)
