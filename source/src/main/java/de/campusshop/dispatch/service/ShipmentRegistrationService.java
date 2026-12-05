package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.exception.ManifestValidationException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import de.campusshop.dispatch.model.Tariff;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ManifestKeys;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.Clock;

/**
 * Registers a validated manifest. Dependencies are wired for you through constructor injection.
 *
 * <p>TODO (student): implement {@link #register} in the order of CW2 spec §4.0 — duplicate check,
 * archive in S3, price every parcel, index in DynamoDB, and remove the archived object again if the
 * DynamoDB write fails.
 */
@Service
public class ShipmentRegistrationService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentRegistrationService.class);

    private final ShipmentRepository shipments;
    private final ManifestArchive archive;
    private final TariffClient tariffClient;
    private final ChargeCalculator calculator;
    private final ManifestMapper mapper;
    private final Clock clock;

    public ShipmentRegistrationService(ShipmentRepository shipments, ManifestArchive archive, TariffClient tariffClient,
                                       ChargeCalculator calculator, ManifestMapper mapper, Clock clock) {
        this.shipments = shipments;
        this.archive = archive;
        this.tariffClient = tariffClient;
        this.calculator = calculator;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * @param manifest    the parsed and validated manifest
     * @param rawManifest the request body exactly as received; this is what goes to S3
     */
    public ShipmentRecord register(DispatchManifest manifest, byte[] rawManifest) {
        // TODO: implement
        if(shipments.manifestExists(manifest.manifestNo())){
            log.error("Manifest number already exists, manifestNo={}", manifest.manifestNo());
            throw new DuplicateManifestException(manifest.manifestNo());
        }
        String shipmentRef = UUID.randomUUID().toString();
        String manNo = manifest.manifestNo();
        String carrierId = manifest.carrier().carrierId();
        String manifestKey = ManifestKeys.keyFor(carrierId, shipmentRef);
        archive.archive(manifestKey,  rawManifest);
        log.info("Stored raw manifest with key {}", manifestKey);
        LocalDate dispatchDate = manifest.dispatchDate();

        List<ParcelDto> manParcels = manifest.parcels();
        int parcAmnt = manParcels.size();

        List<RatedParcel> ratParcel = new ArrayList<>();

        BigDecimal tot = BigDecimal.ZERO;

        for(int i = 0; i < manParcels.size(); i++){
            ParcelDto curPDTO = manParcels.get(i);
            Tariff curT = tariffClient.findTariff(curPDTO.tariffCode()).orElse(null);

            if(curT == null){
                ratParcel.add(new RatedParcel(i + 1, curPDTO.tariffCode(), curPDTO.weightKg(), null, null));
                continue;
            }

            BigDecimal charge = calculator.charge(curT, curPDTO.weightKg());
            ratParcel.add(new RatedParcel(i + 1, curPDTO.tariffCode(), curPDTO.weightKg(), curT, charge));
            tot = tot.add(charge);
        }

        ShipmentItem newShipment = new ShipmentItem(
                shipmentRef,
                manNo,
                carrierId,
                dispatchDate,
                Instant.now(clock),
                ShipmentState.REGISTERED,
                parcAmnt,
                tot,
                manifestKey
        );

        try{
            shipments.put(newShipment);
        }catch (RuntimeException e){
            try{
                archive.remove(manifestKey);
                log.info("Stored raw manifest with key {} removed", manifestKey);
            } catch (RuntimeException f){
                log.error("could not remove manifest key {}", manifestKey);
            }

            throw new  RuntimeException(e);
        }

        return mapper.toRecord(newShipment, ratParcel);
    }
}
