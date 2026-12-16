package fleet.tracking;

import fleet.exceptions.MaintenanceOverdueException;
import fleet.vehicles.Vehicle;
import fleet.vehicles.VehicleStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public final class Fleet<T extends Vehicle> {
    private final CopyOnWriteArrayList<T> vehicles = new CopyOnWriteArrayList<>();

    public synchronized void registerVehicle(T vehicle) {
        Objects.requireNonNull(vehicle, "Vehicle cannot be null.");
        if (findByRegistration(vehicle.getRegistrationNumber()).isPresent()) {
            throw new IllegalArgumentException(
                    "A vehicle with registration " + vehicle.getRegistrationNumber()
                            + " is already registered.");
        }
        vehicles.add(vehicle);
    }

    public List<T> getVehicles() {
        return Collections.unmodifiableList(new ArrayList<>(vehicles));
    }

    public List<T> getVehiclesByStatus(VehicleStatus status) {
        Objects.requireNonNull(status, "Vehicle status cannot be null.");
        return vehicles.stream()
                .filter(vehicle -> vehicle.getStatus() == status)
                .collect(Collectors.toList());
    }

    public Optional<T> findByRegistration(String registrationNumber) {
        return vehicles.stream()
                .filter(vehicle -> vehicle.getRegistrationNumber().equals(registrationNumber))
                .findFirst();
    }

    public void runMaintenanceChecks() {
        for (T vehicle : vehicles) {
            try {
                vehicle.performMaintenanceCheck();
            } catch (MaintenanceOverdueException exception) {
                vehicle.markForMaintenance(exception.getMessage());
            }
        }
    }

    public void printRouteHistoryLogs() {
        for (T vehicle : vehicles) {
            System.out.println("=== " + vehicle.getRegistrationNumber() + " ===");
            System.out.print(vehicle.getRouteHistoryLog());
        }
    }
}
