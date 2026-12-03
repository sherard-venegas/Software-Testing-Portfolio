package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.CarrierDto;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.Tariff;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ShipmentRegistrationService} with <b>mocked</b> repository, archive and
 * tariff client. Cover the success path, the UNRATED path, the duplicate path and the clean-up when
 * the DynamoDB write fails. The mocks are wired for you below.
 */
@ExtendWith(MockitoExtension.class)
class ShipmentRegistrationServiceTest {

    @Mock
    private ShipmentRepository shipments;
    @Mock
    private ManifestArchive archive;
    @Mock
    private TariffClient tariffClient;

    private ShipmentRegistrationService service;

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T09:15:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        service = new ShipmentRegistrationService(shipments, archive, tariffClient, new ChargeCalculator(),
                new ManifestMapper(), clock);
    }

    @Test
    //@Disabled("TODO: implement")
    void registersArchivesAndIndexesAShipment() {
        // TODO: stub tariffClient.findTariff(...), call register(...), assert the charges, the total and
        //       that archive.archive(...) and shipments.put(...) were called
        ChargeCalculator chargeCalculator = new ChargeCalculator();
        Tariff tariff1 = new Tariff("TRF-1", "some service",
                new BigDecimal("12.99"), new BigDecimal("1.50"), new BigDecimal("0.15"));
        Tariff tariff2 = new Tariff("TRF-2", "some service",
                new BigDecimal("9.99"), new BigDecimal("0.75"), new BigDecimal("0.15"));

        when( tariffClient.findTariff( "TRF-1" ) ).thenReturn(Optional.of(tariff1));
        when( tariffClient.findTariff( "TRF-2" ) ).thenReturn(Optional.of(tariff2));

        ParcelDto parcelDto1 = new ParcelDto("TRF-1", new BigDecimal("5"));
        ParcelDto parcelDto2 = new ParcelDto("TRF-2", new BigDecimal("3"));
        List<ParcelDto> parcelDtos = List.of(parcelDto1, parcelDto2);

        CarrierDto carrierDto = new CarrierDto("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                "Malcom Todd", "MalcomTodd@gmail.com");

        DispatchManifest testManifest = new DispatchManifest("3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                carrierDto, LocalDate.parse("2026-11-19"), "EDI-1", parcelDtos);

        ShipmentRecord retRecord = service.register(testManifest, new byte[0]);

        //parcel 1 total price should be 23.56, parcel 2 total price should be 14.08, together = 37.64
        assertEquals(2, retRecord.parcelCount()); //ensuring the right number of parcels has been added
        assertEquals(new BigDecimal("23.56"), chargeCalculator.charge(tariff1, parcelDto1.weightKg()));//parcel 1
        assertEquals(new BigDecimal("14.08"), chargeCalculator.charge(tariff2, parcelDto2.weightKg()));//parcel 2
        assertEquals(new BigDecimal("37.64"), retRecord.totalCharge()); // checking if final calculation is correct

        //making sure that the functions for s3 and dynamo are only run once each, ensuring that it has been properly added
        verify(archive, times(1))   .   archive(any(), any());
        verify(archive, never()).remove(any());//just double checking, but is not needed because of next line
        verify(shipments, times(1)).put(any());
    }

    @Test
    //@Disabled("TODO: implement")
    void unknownTariffLeavesTheParcelUnrated() {
        // TODO: make tariffClient.findTariff(...) return Optional.empty() for one parcel and assert it is
        //       UNRATED, still counted in parcelCount and left out of totalCharge
        ChargeCalculator chargeCalculator = new ChargeCalculator();

        Tariff tariff1 = new Tariff("TRF-1", "some service",
                new BigDecimal("12.99"), new BigDecimal("1.50"), new BigDecimal("0.15"));

        when( tariffClient.findTariff( "TRF-1" ) ).thenReturn(Optional.of(tariff1));
        when( tariffClient.findTariff( "TRF-2" ) ).thenReturn(Optional.empty());

        ParcelDto parcelDto1 = new ParcelDto("TRF-1", new BigDecimal("5"));
        ParcelDto parcelDto2 = new ParcelDto("TRF-2", new BigDecimal("3"));
        List<ParcelDto> parcelDtos = List.of(parcelDto1, parcelDto2);

        CarrierDto carrierDto = new CarrierDto("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                "Malcom Todd", "MalcomTodd@gmail.com");

        DispatchManifest testManifest = new DispatchManifest("3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                carrierDto, LocalDate.parse("2026-11-19"), "EDI-1", parcelDtos);

        ShipmentRecord retRecord = service.register(testManifest, new byte[0]);

        //parcel 1 total price should be 23.56, parcel 2 total price should be 0, together = 23.56
        assertEquals(2, retRecord.parcelCount()); //ensuring the right number of parcels has been added
        assertEquals(new BigDecimal("23.56"), chargeCalculator.charge(tariff1, parcelDto1.weightKg()));
        assertEquals(new BigDecimal("23.56"), retRecord.totalCharge()); // checking if final calculation is correct
    }

    @Test
    //@Disabled("TODO: implement")
    void duplicateManifestIsRejectedBeforeAnythingIsWritten() {
        // TODO: stub shipments.manifestExists(...) = true, expect DuplicateManifestException and verify
        //       that nothing was archived or put
        ParcelDto parcelDto1 = new ParcelDto("TRF-1", new BigDecimal("5"));
        ParcelDto parcelDto2 = new ParcelDto("TRF-2", new BigDecimal("3"));

        List<ParcelDto> parcelDtos = List.of(parcelDto1, parcelDto2);

        CarrierDto carrierDto = new CarrierDto("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                "Malcom Todd", "MalcomTodd@gmail.com");

        DispatchManifest testManifest = new DispatchManifest("3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                carrierDto, LocalDate.parse("2026-11-19"), "EDI-1", parcelDtos);

        when( shipments.manifestExists( any() )).thenReturn(true);//stubs it so we dont need to do anything else

        assertThatThrownBy(() -> service.register(testManifest, new byte[0]))
                .isInstanceOf(DuplicateManifestException.class);// should throw an error of duplicate manifest

        //ensures nothing is being written in the database and archive when doing a duplicate manifest
        verify(archive, never()).archive(any(), any());
        verify(shipments, never()).put(any());
    }

    @Test
    //@Disabled("TODO: implement")
    void failedIndexWriteRemovesTheArchivedManifest() {
        // TODO: make shipments.put(...) throw and verify archive.remove(...) with the archived key
        Tariff tariff1 = new Tariff("TRF-1", "some service",
                new BigDecimal("12.99"), new BigDecimal("1.50"), new BigDecimal("0.15"));
        Tariff tariff2 = new Tariff("TRF-2", "some service",
                new BigDecimal("9.99"), new BigDecimal("0.75"), new BigDecimal("0.15"));

        when( tariffClient.findTariff( "TRF-1" ) ).thenReturn(Optional.of(tariff1));
        when( tariffClient.findTariff( "TRF-2" ) ).thenReturn(Optional.of(tariff2));

        ParcelDto parcelDto1 = new ParcelDto("TRF-1", new BigDecimal("5"));
        ParcelDto parcelDto2 = new ParcelDto("TRF-2", new BigDecimal("3"));
        List<ParcelDto> parcelDtos = List.of(parcelDto1, parcelDto2);

        CarrierDto carrierDto = new CarrierDto("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                "Malcom Todd", "MalcomTodd@gmail.com");

        DispatchManifest testManifest = new DispatchManifest("3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                carrierDto, LocalDate.parse("2026-11-19"), "EDI-1", parcelDtos);

        //makes the shipments.put throw an error
        willThrow(new RuntimeException()).given(shipments).put(any());

        //checks that a run time exception has occured
        assertThatThrownBy(() -> service.register(testManifest, new byte[0]))
                .isInstanceOf(RuntimeException.class);

        //verifies the input has actually been removed
        verify(archive, times(1)).remove(any());
    }
}
