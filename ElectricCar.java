package fleet.vehicles;

import fleet.exceptions.FuelExhaustionException;
import fleet.exceptions.MaintenanceOverdueException;

public final class ElectricCar extends Vehicle {
    private static final int MAINTENANCE_INTERVAL_KM = 20_000;

    public ElectricCar(String registrationNumber, Double batteryLevel) {
        this(registrationNumber, batteryLevel, 0, 0);
    }

    public ElectricCar(
            String registrationNumber,
            Double batteryLevel,
            int odometerKm,
            int lastMaintenanceKm) {
        super(registrationNumber, batteryLevel, odometerKm, lastMaintenanceKm,
                MAINTENANCE_INTERVAL_KM);
    }

    @Override
    public synchronized void consumeEnergyForStep(double amount) throws FuelExhaustionException {
        if (!Double.isFinite(amount) || amount < 0.0) {
            throw new IllegalArgumentException("Energy use must be a non-negative number.");
        }
        double regenerativeCredit = amount * 0.15;
        double netDraw = amount - regenerativeCredit;
        if (getFuelOrBatteryLevel() < netDraw) {
            setEnergyLevel(0.0);
            throw new FuelExhaustionException(
                    getRegistrationNumber() + " battery is depleted; "
                            + netDraw + "% was needed after regenerative recovery.");
        }
        setEnergyLevel(getFuelOrBatteryLevel() - netDraw);
    }

    @Override
    public String getEnergySourceName() {
        return "Battery Charge";
    }

    @Override
    public synchronized void performMaintenanceCheck() throws MaintenanceOverdueException {
        super.performMaintenanceCheck();
        appendRouteLog("Electric-car checks passed: battery health and thermal system.");
    }

    @Override
    public synchronized void performMaintenanceService() {
        super.performMaintenanceService();
        appendRouteLog("Electric-car service completed: battery-health and thermal inspection.");
    }
}
