package fleet.tracking;

import fleet.vehicles.ElectricCar;
import fleet.vehicles.Truck;
import fleet.vehicles.Van;
import fleet.vehicles.Vehicle;
import fleet.vehicles.VehicleStatus;

import java.util.concurrent.ExecutionException;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        Fleet<Vehicle> fleet = new Fleet<>();
        Truck truck = new Truck("TRK-101", 85.0, 30_001, 0);
        Van van = new Van("VAN-202", 5.0);
        ElectricCar electricCar = new ElectricCar("EV-303", 80.0);

        fleet.registerVehicle(truck);
        fleet.registerVehicle(van);
        fleet.registerVehicle(electricCar);

        System.out.println("GPS parsing examples:");
        System.out.println(truck.getRegistrationNumber() + ": "
                + truck.parseGpsCoordinates("12.9716, 77.5946"));
        System.out.println(van.getRegistrationNumber() + ": "
                + van.parseGpsCoordinates("LAT:12.9750|LON:77.6000"));

        System.out.println("\nRunning concurrent telemetry...");
        TelemetrySimulator.run(fleet, 4);

        System.out.println("\nFleet maintenance checks:");
        fleet.runMaintenanceChecks();
        for (Vehicle vehicle : fleet.getVehicles()) {
            System.out.println(vehicle.getRegistrationNumber() + " -> " + vehicle.getStatus());
        }

        System.out.println("\nFleet summary:");
        System.out.println("Total vehicles: " + fleet.getVehicles().size());
        System.out.println("Idle: " + fleet.getVehiclesByStatus(VehicleStatus.IDLE).size());
        System.out.println("En route: " + fleet.getVehiclesByStatus(VehicleStatus.EN_ROUTE).size());
        System.out.println("Maintenance: "
                + fleet.getVehiclesByStatus(VehicleStatus.MAINTENANCE).size());
        System.out.println("\nRoute history:");
        fleet.printRouteHistoryLogs();
    }
}
