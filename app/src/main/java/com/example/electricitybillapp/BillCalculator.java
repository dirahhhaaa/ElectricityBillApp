package com.example.electricitybillapp;

// This class contains ONLY the billing calculation logic
// It has no Android code — pure Java math
public class BillCalculator {

    // Rate constants from the assignment table (in Ringgit, not sen)
    // 21.8 sen = RM 0.218
    private static final double RATE_BLOCK1 = 0.218; // 1 - 200 kWh
    private static final double RATE_BLOCK2 = 0.334; // 201 - 300 kWh
    private static final double RATE_BLOCK3 = 0.516; // 301 - 600 kWh
    private static final double RATE_BLOCK4 = 0.546; // 601 - 1000 kWh

    // Block boundaries
    private static final double BLOCK1_LIMIT = 200;
    private static final double BLOCK2_LIMIT = 300;
    private static final double BLOCK3_LIMIT = 600;

    // =============================================
    // Calculate total charges based on tiered rates
    // Example: 250 kWh → (200 * 0.218) + (50 * 0.334) = 60.30
    // =============================================
    public static double calculateTotalCharges(double units) {
        double total = 0;

        if (units <= 0) return 0;

        // Block 1: First 200 kWh
        if (units <= BLOCK1_LIMIT) {
            // All units fall in block 1
            total = units * RATE_BLOCK1;
        }
        // Block 2: 201 - 300 kWh
        else if (units <= BLOCK2_LIMIT) {
            total = BLOCK1_LIMIT * RATE_BLOCK1;                    // full block 1
            total += (units - BLOCK1_LIMIT) * RATE_BLOCK2;        // remainder in block 2
        }
        // Block 3: 301 - 600 kWh
        else if (units <= BLOCK3_LIMIT) {
            total = BLOCK1_LIMIT * RATE_BLOCK1;                    // full block 1: 200 units
            total += (BLOCK2_LIMIT - BLOCK1_LIMIT) * RATE_BLOCK2; // full block 2: 100 units
            total += (units - BLOCK2_LIMIT) * RATE_BLOCK3;        // remainder in block 3
        }
        // Block 4: 601 - 1000 kWh
        else {
            total = BLOCK1_LIMIT * RATE_BLOCK1;                    // full block 1: 200 units
            total += (BLOCK2_LIMIT - BLOCK1_LIMIT) * RATE_BLOCK2; // full block 2: 100 units
            total += (BLOCK3_LIMIT - BLOCK2_LIMIT) * RATE_BLOCK3; // full block 3: 300 units
            total += (units - BLOCK3_LIMIT) * RATE_BLOCK4;        // remainder in block 4
        }

        return total;
    }

    // =============================================
    // Calculate final cost after applying rebate
    // finalCost = totalCharges - (totalCharges * rebate%)
    // Example: RM32 with 5% rebate → 32 - (32 * 0.05) = RM30.40
    // =============================================
    public static double calculateFinalCost(double totalCharges, double rebatePercent) {
        double rebateAmount = totalCharges * (rebatePercent / 100.0);
        return totalCharges - rebateAmount;
    }
}