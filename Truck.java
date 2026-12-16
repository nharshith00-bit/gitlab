package fleet.vehicles;

import fleet.exceptions.FuelExhaustionException;
import fleet.exceptions.MaintenanceOverdueException;

public final class Truck extends Vehicle {
    private static final int MAINTENANCE_INTERVAL_KM = 30_000;

    public Truck(String registrationNumber, Double fuelLevel) {
        this(registrationNumber, fuelLevel, 0, 0);
    }

    public Truck(
            String registrationNumber,
            Double fuelLevel,
            int odometerKm,
            int lastMaintenanceKm) {
        super(registrationNumber, fuelLevel, odometerKm, lastMaintenanceKm,
                MAINTENANCE_INTERVAL_KM);
    }

    @Override
    public synchronized void consumeEnergyForStep(double amount) throws FuelExhaustionException {
        if (!Double.isFinite(amount) || amount < 0.0) {
            throw new IllegalArgumentException("Energy use must be a non-negative number.");
        }
        if (getFuelOrBatteryLevel() < amount) {
            setEnergyLevel(0.0);
            throw new FuelExhaustionException(
                    getRegistrationNumber() + " ran out of diesel fuel; "
                            + amount + "% was needed for this telemetry step.");
        }
        setEnergyLevel(getFuelOrBatteryLevel() - amount);
    }

    @Override
    public String getEnergySourceName() {
        return "Diesel Fuel";
    }

    @Override
    public synchronized void performMaintenanceCheck() throws MaintenanceOverdueException {
        super.performMaintenanceCheck();
        appendRouteLog("Truck checks passed: heavy load, brakes, and axles.");
    }

    @Override
    public synchronized void performMaintenanceService() {
        super.performMaintenanceService();
        appendRouteLog("Truck service completed: heavy-load, brake, and axle inspection.");
    }
}
