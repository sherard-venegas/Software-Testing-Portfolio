package de.campusshop.dispatch.mapper;



import de.campusshop.dispatch.dto.ParcelCharge;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.model.*;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class ManifestMapperTest {
    private final ManifestMapper manifestMapper = new ManifestMapper();

    @Test
    public void toTariff() {
        // TODO: TEST TARIFFRESPONSE TO TARIFF
        //Tariff response to test
        TariffResponse testRes = new TariffResponse("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                "THE SERVICE", new BigDecimal("12.90"), new BigDecimal("1.20"),
                new BigDecimal("0.25"), 123 );

        //Expected value for the test
        Tariff expectedTar = new Tariff("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "THE SERVICE",
                new BigDecimal("12.90"), new BigDecimal("1.20"), new BigDecimal("0.25") );

        Tariff actualTar = manifestMapper.toTariff(testRes);

        assertEquals(expectedTar, actualTar);
    }

    @Test
    public void toParcelCharge() {
        // TODO: TEST UNRATED AND RATED PARCELS BECOMING PARCEL CHARGE
        //Unrated parcel to test correct output
        RatedParcel unratedP = new RatedParcel(1, "TRF-1", new BigDecimal("10"), null,
                new BigDecimal("100"));

        //Creating the rated parcel with a non-null tariff
        Tariff tariffRat = new Tariff("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "THE SERVICE",
                new BigDecimal("12.90"), new BigDecimal("1.20"), new BigDecimal("0.25") );

        RatedParcel ratedP = new RatedParcel(2, "TRF-2", new BigDecimal("10"), tariffRat,
                new BigDecimal("10"));

        //The expected values of the mappings
        ParcelCharge expectedUnP = new ParcelCharge(1, "TRF-1", null, new BigDecimal("10"),
                null, null, null, null, Rating.UNRATED);

        ParcelCharge expectedRatedP = new ParcelCharge(2, "TRF-2", "THE SERVICE",
                new BigDecimal("10"), new BigDecimal("12.90"), new BigDecimal("1.20"),
                new BigDecimal("0.25"), new BigDecimal("10"), Rating.RATED);

        //Asserts to see if they are correct
        ParcelCharge actualUnP = manifestMapper.toParcelCharge(unratedP);
        ParcelCharge actualRatedP = manifestMapper.toParcelCharge(ratedP);

        assertEquals(expectedRatedP,  actualRatedP);
        assertEquals(expectedUnP,  actualUnP);
    }

    @Test
    public void toRecordTest() {
        //TODO: TEST THAT SHIPMENTITEM AND RATED PARCEL LIST BECOMES A RECORD
        ShipmentItem testItem = new ShipmentItem("11111111-4d3e-4f21-1111-1c2d3e4f5a6b",
                "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8", "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b",
                LocalDate.parse("2026-11-19"), Instant.parse("2026-11-20T09:16:00Z"), ShipmentState.REGISTERED,
                2, new BigDecimal("23.56"), "1");

        // we create all of these as we only want to test toRecord and not have any other function mess it up
        Tariff tariffRat = new Tariff("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "THE SERVICE",
                new BigDecimal("12.90"), new BigDecimal("1.20"), new BigDecimal("0.25") );

        RatedParcel ratedP = new RatedParcel(2, "TRF-2", new BigDecimal("10"), tariffRat,
                new BigDecimal("10"));

        RatedParcel unratedP = new RatedParcel(1, "TRF-1", new BigDecimal("10"), null,
                new BigDecimal("100"));

        List<RatedParcel> ratParcList = List.of(ratedP, unratedP);

        ParcelCharge UnPC = new ParcelCharge(1, "TRF-1", null, new BigDecimal("10"),
                null, null, null, null, Rating.UNRATED);

        ParcelCharge RatedPC = new ParcelCharge(2, "TRF-2", "THE SERVICE",
                new BigDecimal("10"), new BigDecimal("12.90"), new BigDecimal("1.20"),
                new BigDecimal("0.25"), new BigDecimal("10"), Rating.RATED);

        List<ParcelCharge> parChargeList = List.of(RatedPC, UnPC);

        //Expected and actual mapper conversion
        ShipmentRecord expectedRecord = new ShipmentRecord("11111111-4d3e-4f21-1111-1c2d3e4f5a6b",
                "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8", "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b",
                LocalDate.parse("2026-11-19"), Instant.parse("2026-11-20T09:16:00Z"), ShipmentState.REGISTERED,
                2, new BigDecimal("23.56"), "1", parChargeList);

        ShipmentRecord actualRecord = manifestMapper.toRecord(testItem, ratParcList);

        assertEquals(expectedRecord, actualRecord);
    }

    @Test
    void toSummaryTest(){
        //TODO: Test if mapper successfully maps a ShipmentItem to a ShipmentSummary
        ShipmentItem testItem = new ShipmentItem("11111111-4d3e-4f21-1111-1c2d3e4f5a6b",
                "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8", "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b",
                LocalDate.parse("2026-11-19"), Instant.parse("2026-11-20T09:16:00Z"), ShipmentState.REGISTERED,
                2, new BigDecimal("23.56"), "1");

        ShipmentSummary expectedSum = new ShipmentSummary("11111111-4d3e-4f21-1111-1c2d3e4f5a6b",
                "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8", "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b",
                LocalDate.parse("2026-11-19"), Instant.parse("2026-11-20T09:16:00Z"), ShipmentState.REGISTERED,
                2, new BigDecimal("23.56"), "1");

        ShipmentSummary actualSum = manifestMapper.toSummary(testItem);

        assertEquals(expectedSum, actualSum);
    }
}
