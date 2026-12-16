package fleet.tracking;

import fleet.exceptions.FuelExhaustionException;
import fleet.exceptions.MaintenanceOverdueException;
import fleet.vehicles.Vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class TelemetrySimulator {
    private static final String[] SAMPLE_COORDINATES = {
            "12.9716, 77.5946",
            "LAT:12.9750|LON:77.6000",
            "12.9800, 77.6050",
            "LAT:12.9850|LON:77.6100"
    };

    private TelemetrySimulator() {
    }

    public static void run(Fleet<Vehicle> fleet, int cycles)
            throws InterruptedException, ExecutionException {
        if (cycles <= 0) {
            throw new IllegalArgumentException("Simulation cycles must be greater than zero.");
        }

        ExecutorService executor = Executors.newFixedThreadPool(
                Math.max(1, fleet.getVehicles().size()));
        try {
            List<Future<?>> tasks = new ArrayList<>();
            for (Vehicle vehicle : fleet.getVehicles()) {
                tasks.add(executor.submit(() -> simulateVehicle(vehicle, cycles)));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        } finally {
            executor.shutdown();
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
                if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Telemetry workers did not terminate.");
                }
            }
        }
    }

    private static void simulateVehicle(Vehicle vehicle, int cycles) {
        for (int cycle = 0; cycle < cycles; cycle++) {
            String coordinate = SAMPLE_COORDINATES[cycle % SAMPLE_COORDINATES.length];
            try {
                vehicle.simulateTelemetryStep(coordinate, 12, energyUsePerStep(vehicle));
                sleepBetweenTicks();
            } catch (FuelExhaustionException exception) {
                vehicle.recordIncident(exception.getMessage());
                vehicle.finishRoute();
                System.out.println("Handled fuel/energy exception: " + exception.getMessage());
                return;
            } catch (MaintenanceOverdueException exception) {
                vehicle.markForMaintenance(exception.getMessage());
                System.out.println("Handled maintenance exception: " + exception.getMessage());
                return;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                vehicle.recordIncident("Telemetry worker was interrupted.");
                vehicle.finishRoute();
                return;
            }
        }
        vehicle.finishRoute();
    }

    private static double energyUsePerStep(Vehicle vehicle) {
        switch (vehicle.getEnergySourceName()) {
            case "Diesel Fuel":
                return 12.0;
            case "Battery Charge":
                return 4.0;
            default:
                return 3.0;
        }
    }

    private static void sleepBetweenTicks() throws InterruptedException {
        Thread.sleep(100);
    }
}
