# Employee API performance test

The JMeter plan exercises employee create, get-by-ID, get-all, pagination, update, and delete against the local API. Each iteration creates an employee with a unique email and deletes that employee before continuing.

## Prerequisites

- Apache JMeter 5.6.3 or later on `PATH`.
- Java 21.
- A locally running Employee Management API backed by its configured in-memory H2 database.
- At least 1 GB of available memory for JMeter and report generation.

## Start the API

From the repository root, start the API on its default address (`127.0.0.1:8080`):

```powershell
.\mvnw.cmd spring-boot:run
```

To use port `8081`, start a packaged application with:

```powershell
java -jar target\employee-management-api-0.0.1-SNAPSHOT.jar --server.port=8081
```

Keep the API running in a separate terminal for the entire test. The JMeter plan defaults to `127.0.0.1:8080`; use `-Jhost` and `-Jport` to override those values.

## Run the performance test

From the repository root, run JMeter in non-GUI mode and create a JTL result file plus an HTML dashboard:

```powershell
$run = Get-Date -Format "yyyyMMdd-HHmmss"
jmeter -n -t performance\employee-api.jmx `
  -Jhost=127.0.0.1 -Jport=8080 `
  -l "performance\results-$run.jtl" `
  -e -o "performance\report-$run"
```

For an API listening on port `8081`, change `-Jport=8080` to `-Jport=8081`. The plan uses 20 threads, ramps them up over 30 seconds, then keeps the test running for 330 seconds total (30 seconds ramp-up followed by 300 seconds steady state). It applies 250 ms of think time after each HTTP request.

The plan asserts response statuses, parses employee and page JSON, checks required employee fields, and extracts the create response's generated ID for subsequent GET, PUT, and DELETE requests. Its teardown thread calculates the 95th-percentile latency across API HTTP samples and records a failed `P95 must be below 2000 ms` sample when the threshold is not met.

### Enforce the p95 result in PowerShell

The following gate reads only API HTTP samples from the JTL (not the plan's p95 assertion sample) and exits with an error when p95 is 2000 ms or higher:

```powershell
$jtl = "performance\results-$run.jtl"
$times = @(
  Import-Csv $jtl |
    Where-Object { $_.label -like "API -*" -and $_.elapsed -match "^\d+$" } |
    ForEach-Object { [long]$_.elapsed } |
    Sort-Object
)
if ($times.Count -eq 0) {
  throw "No API response times were found in $jtl"
}
$rank = [Math]::Ceiling($times.Count * 0.95) - 1
$p95 = $times[$rank]
Write-Host ("API samples: {0}; p95: {1} ms" -f $times.Count, $p95)
if ($p95 -ge 2000) {
  throw "Performance check failed: p95 must be strictly below 2000 ms"
}
```

Run this after JMeter exits. A failed gate returns a non-zero PowerShell result for a separate performance workflow or release check.

## Generate and inspect the HTML report

The command above generates an HTML dashboard in `performance\report-<run timestamp>\`. Open its `index.html` in a browser. The JTL file contains sample elapsed time, latency, success, labels, response codes, throughput inputs, and thread counts.

## Interpret results

- **Response times:** Review median, 90th, 95th, and 99th percentile latency in the dashboard. The acceptance threshold is strictly **p95 < 2000 ms**.
- **Throughput:** Review requests per second by sampler and overall. The load profile targets 20 concurrent users, not a fixed request rate.
- **Error rate:** Investigate failed samples and assertion failures. Any status, JSON-shape, or cleanup assertion failure indicates an API/test issue even if p95 passes.
- **P95 gate:** The JMX teardown records the measured API p95 as a sample; the PowerShell gate independently calculates p95 from only `API - ...` request rows and fails at or above 2000 ms.
- **Comparisons:** Retain the JTL and dashboard for each run. Compare results only when API build, host environment, and load profile are equivalent.

The test uses disposable synthetic employee data. Employees are deleted in each request sequence, and the API's in-memory H2 state is cleared when the application restarts. Stop the test and restart the local API if an interrupted run leaves data behind.
