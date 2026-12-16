package fleet.vehicles;

import fleet.exceptions.FuelExhaustionException;
import fleet.exceptions.MaintenanceOverdueException;

public final class Van extends Vehicle {
    private static final int MAINTENANCE_INTERVAL_KM = 15_000;

    public Van(String registrationNumber, Double fuelLevel) {
        this(registrationNumber, fuelLevel, 0, 0);
    }

    public Van(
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
                    getRegistrationNumber() + " ran out of fuel; "
                            + amount + "% was needed for this telemetry step.");
        }
        setEnergyLevel(getFuelOrBatteryLevel() - amount);
    }

    @Override
    public String getEnergySourceName() {
        return "Fuel";
    }

    @Override
    public synchronized void performMaintenanceCheck() throws MaintenanceOverdueException {
        super.performMaintenanceCheck();
        appendRouteLog("Van checks passed: cargo area, sliding doors, and tires.");
    }

    @Override
    public synchronized void performMaintenanceService() {
        super.performMaintenanceService();
        appendRouteLog("Van service completed: cargo, sliding-door, and tire inspection.");
    }
}
