# Fleet Management & Vehicle Tracking

A Java 17 example project for managing a mixed fleet, parsing GPS telemetry,
tracking energy and maintenance, and processing vehicle updates concurrently.
Vehicle state changes and route-history writes are synchronized; the fleet uses
a `CopyOnWriteArrayList` for safe iteration while registrations change.

## Project layout

```text
src/
  fleet/
    exceptions/
      FuelExhaustionException.java
      MaintenanceOverdueException.java
    tracking/
      Fleet.java
      Main.java
      TelemetrySimulator.java
    vehicles/
      ElectricCar.java
      Truck.java
      Van.java
      Vehicle.java
      VehicleStatus.java
```

## Run in VS Code

1. Install a JDK (17 or later) and the **Extension Pack for Java** in VS Code.
2. Open this folder in VS Code. The `src` directory is the Java source root;
   no external libraries or build system are needed.
3. In a PowerShell terminal, compile and run:

   ```powershell
   New-Item -ItemType Directory -Force out | Out-Null
   $sources = Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName }
   javac -d out $sources
   if ($LASTEXITCODE -eq 0) { java -cp out fleet.tracking.Main }
   ```

Alternatively, open `src/fleet/tracking/Main.java` and use **Run Java** above
the `main` method.

## Example console output

Timestamps and the interleaving of telemetry messages vary between runs.

```text
GPS parsing examples:
TRK-101: 12.9716, 77.5946
VAN-202: 12.975, 77.6

Running concurrent telemetry...
Handled maintenance exception: TRK-101 is overdue for maintenance: 30001 km since service; interval is 30000 km.
Handled fuel/energy exception: VAN-202 ran out of fuel; 3.0% was needed for this telemetry step.

Fleet maintenance checks:
TRK-101 -> MAINTENANCE
VAN-202 -> IDLE
EV-303 -> IDLE

Fleet summary:
Total vehicles: 3
Idle: 2
En route: 0
Maintenance: 1

Route history:
=== TRK-101 ===
[timestamp] Registered with 85.0% Diesel Fuel.
[timestamp] GPS location: 12.9716, 77.5946
[timestamp] Maintenance required: TRK-101 is overdue for maintenance...
...
=== VAN-202 ===
[timestamp] Base maintenance check passed at 0 km.
[timestamp] Van checks passed: cargo area, sliding doors, and tires.
[timestamp] GPS location: 12.9716, 77.5946
[timestamp] Telemetry step completed: +12 km, 2.0% Fuel remaining.
[timestamp] Incident: VAN-202 ran out of fuel...
...
=== EV-303 ===
[timestamp] Base maintenance check passed at 0 km.
[timestamp] Electric-car checks passed: battery health and thermal system.
[timestamp] Telemetry step completed: +12 km, 66.4% Battery Charge remaining.
...
```

Each subclass calls `super.performMaintenanceCheck()` before its domain-specific
inspection and `super.performMaintenanceService()` during servicing. Expected
fuel and maintenance failures are handled per vehicle, so they do not stop the
other telemetry workers.
