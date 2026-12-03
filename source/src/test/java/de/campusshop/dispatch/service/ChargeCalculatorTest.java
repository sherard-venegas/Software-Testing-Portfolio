package de.campusshop.dispatch.service;


import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ChargeCalculatorTest {

    private final ChargeCalculator chargeCalculator = new ChargeCalculator();

    @Test
    public void testCalculateCharge() {
        BigDecimal firstWeight = new BigDecimal("1.00");
        BigDecimal secondWeight = new BigDecimal("99.00");
        BigDecimal thirdWeight = new BigDecimal("1000.00");
        BigDecimal fourthWeight = new BigDecimal("0.00");
        BigDecimal fifthWeight = new BigDecimal("-10.00");
        BigDecimal sixthWeight = new BigDecimal("-150.00");

        //Testing with simple tariff numbers with other place holders for the code and name
        //This is done so that we do not need to worry about rounding in this portion
        Tariff tariff = new Tariff("1", "name", new BigDecimal("0"), new BigDecimal("1"),
                new BigDecimal("0.50"));

        //Expected and actual sums
        BigDecimal expectedSum1 = new BigDecimal("1.50");
        BigDecimal actualSum1 = chargeCalculator.charge(tariff, firstWeight);
        BigDecimal expectedSum2 = new BigDecimal("148.50");
        BigDecimal actualSum2 = chargeCalculator.charge(tariff, secondWeight);
        BigDecimal expectedSum3 = new BigDecimal("1500.00");
        BigDecimal actualSum3 = chargeCalculator.charge(tariff, thirdWeight);
        BigDecimal expectedSum4 = new BigDecimal("0.00");
        BigDecimal actualSum4 = chargeCalculator.charge(tariff, fourthWeight);
        BigDecimal expectedSum5 = new BigDecimal("-15.00");
        BigDecimal actualSum5 = chargeCalculator.charge(tariff, fifthWeight);
        BigDecimal expectedSum6 = new BigDecimal("-225.00");
        BigDecimal actualSum6 = chargeCalculator.charge(tariff, sixthWeight);

        //testing
        assertEquals(expectedSum1, actualSum1);
        assertEquals(expectedSum2, actualSum2);
        assertEquals(expectedSum3, actualSum3);
        assertEquals(expectedSum4, actualSum4);
        assertEquals(expectedSum5, actualSum5);
        assertEquals(expectedSum6, actualSum6);
    }

    @Test
    public void testCalculateChargeRounding() {
        //has more weights and tariffs as to test the different kinds of ways
        //that rounding to 2 decimal places can come from
        BigDecimal firstWeight = new BigDecimal("1.00");
        BigDecimal secondWeight = new BigDecimal("99.00");
        BigDecimal thirdWeight = new BigDecimal("1000.00");
        BigDecimal fourthWeight = new BigDecimal("0.00");
        BigDecimal fifthWeight = new BigDecimal("-10.00");
        BigDecimal sixthWeight = new BigDecimal("-150.00");
        BigDecimal seventhWeight = new BigDecimal("15000.0");
        BigDecimal eigthWeight = new BigDecimal("15000.0000000000001");

        //Testing with simple tariff numbers with other place holders for the code and name
        //This is done so that we do not need to worry about rounding in this portion
        Tariff tariff1 = new Tariff("1", "name1", new BigDecimal("0"), new BigDecimal("1"),
                new BigDecimal("0.5050238402431"));
        Tariff tariff2 = new Tariff("2", "name2", new BigDecimal("0"), new BigDecimal("1.5012345"),
                new BigDecimal("0.50"));
        Tariff tariff3 = new Tariff("2", "name2", new BigDecimal("0"), new BigDecimal("1"),
                new BigDecimal("0.0"));

        //Expected and actual sums
        BigDecimal expectedSum1 = new BigDecimal("1.51");
        BigDecimal actualSum1 = chargeCalculator.charge(tariff1, firstWeight);
        BigDecimal expectedSum2 = new BigDecimal("149.00");
        BigDecimal actualSum2 = chargeCalculator.charge(tariff1, secondWeight);
        BigDecimal expectedSum3 = new BigDecimal("1505.02");
        BigDecimal actualSum3 = chargeCalculator.charge(tariff1, thirdWeight);
        BigDecimal expectedSum4 = new BigDecimal("0.00");
        BigDecimal actualSum4 = chargeCalculator.charge(tariff1, fourthWeight);
        BigDecimal expectedSum5 = new BigDecimal("-15.05");
        BigDecimal actualSum5 = chargeCalculator.charge(tariff1, fifthWeight);
        BigDecimal expectedSum6 = new BigDecimal("-225.75");
        BigDecimal actualSum6 = chargeCalculator.charge(tariff1, sixthWeight);

        BigDecimal expectedSum7 = new BigDecimal("2.25");
        BigDecimal actualSum7 = chargeCalculator.charge(tariff2, firstWeight);
        BigDecimal expectedSum8 = new BigDecimal("222.93");
        BigDecimal actualSum8 = chargeCalculator.charge(tariff2, secondWeight);
        BigDecimal expectedSum9 = new BigDecimal("2251.85");
        BigDecimal actualSum9 = chargeCalculator.charge(tariff2, thirdWeight);
        BigDecimal expectedSum10 = new BigDecimal("0.00");
        BigDecimal actualSum10 = chargeCalculator.charge(tariff2, fourthWeight);
        BigDecimal expectedSum11 = new BigDecimal("-22.52");
        BigDecimal actualSum11 = chargeCalculator.charge(tariff2, fifthWeight);
        BigDecimal expectedSum12 = new BigDecimal("-337.78");
        BigDecimal actualSum12 = chargeCalculator.charge(tariff2, sixthWeight);

        BigDecimal expectedSum13and14 = new BigDecimal("15000.00");
        BigDecimal actualSum13 = chargeCalculator.charge(tariff3, seventhWeight);
        BigDecimal actualSum14 = chargeCalculator.charge(tariff3, eigthWeight);


        assertEquals(expectedSum1, actualSum1);
        assertEquals(expectedSum2, actualSum2);
        assertEquals(expectedSum3, actualSum3);
        assertEquals(expectedSum4, actualSum4);
        assertEquals(expectedSum5, actualSum5);
        assertEquals(expectedSum6, actualSum6);
        assertEquals(expectedSum7, actualSum7);
        assertEquals(expectedSum8, actualSum8);
        assertEquals(expectedSum9, actualSum9);
        assertEquals(expectedSum10, actualSum10);
        assertEquals(expectedSum11, actualSum11);
        assertEquals(expectedSum12, actualSum12);
        assertEquals(expectedSum13and14, actualSum13);
        assertEquals(expectedSum13and14, actualSum14);
    }
}
