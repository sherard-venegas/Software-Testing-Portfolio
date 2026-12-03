package de.campusshop.dispatch.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Drives the whole API in-process with the {@code inmemory} profile (in-memory S3 and DynamoDB
 * replacements) and simulated tariffs, so no Docker is needed.
 */
@SpringBootTest(properties = "tariff-service.mode=simulation")
@ActiveProfiles("inmemory")
@AutoConfigureMockMvc
class ShipmentApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    //@Disabled("TODO: implement")
    void registerReadListAndDelete() throws Exception {
        // TODO: POST /dispatch/manifests (201), then GET /shipments/{ref}, GET /shipments/{ref}/manifest,
        //       GET /carriers/{carrierId}/shipments and DELETE /shipments/{ref}; finally expect 404
        String test_JO = """
                {
                  "manifestNo": "3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Jenna Ortega", "contactEmail": "JenOrtega1990@gmil.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-1", "weightKg": 500 } ]
                }
                """;

        MvcResult ret = mvc.perform(post("/dispatch/manifests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(test_JO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.manifestNo").value("3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8"))
                .andReturn();

        //making sure that the appropriate status codes are being returned before and after a delete
        String shipment = JsonPath.read(ret.getResponse().getContentAsString(), "$.shipmentRef");
        String uriFroShip = String.format("/shipments/%s", shipment);
        String uriToManiSR = String.format("/shipments/%s/manifest", shipment);

        mvc.perform(get(uriFroShip)).andExpect(status().isOk());
        mvc.perform(get(uriToManiSR)).andExpect(status().isOk());

        String carrierId = JsonPath.read(ret.getResponse().getContentAsString(), "$.carrierId");
        String uriToCar = String.format("/carriers/%s/shipments", carrierId);

        mvc.perform(get(uriToCar)).andExpect(status().isOk());

        mvc.perform(delete(uriFroShip)).andExpect(status().isNoContent());//204 for hard delete policy

        mvc.perform(get(uriFroShip)).andExpect(status().isNotFound());//should be 404 as the shipment should not be found
        mvc.perform(get(uriToManiSR)).andExpect(status().isNotFound());//as it has been deleted
    }

    @Test
    //@Disabled("TODO: implement")
    void invalidManifestsAreRejected() throws Exception{
        // TODO: missing carrier.carrierId, invalid contactEmail, empty parcels, weightKg <= 0 -> 400
        //Some of these tests are done with the same manifest number, this is due to the fact that if it was writing
        //With DynamoDB and S3 client, it would cause an error of getting a duplicate manifest number

        //INVALID CARRIER ID(null)
        String test_SM = """
                {
                  "manifestNo": "3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": null, "name": "Steve Minecraft", "contactEmail": "SteveM34867@gmail.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-1", "weightKg": 20 } ]
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_SM))
                .andExpect(status().isBadRequest());

        //INVALID CONTACT EMAIL
        String test_ST = """
                {
                  "manifestNo": "3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Steve Todd", "contactEmail": null },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-2", "weightKg": 20 } ]
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_ST))
                .andExpect(status().isBadRequest());

        //NO PARCELS TEST
        String test_MG = """
                {
                  "manifestNo": "3d2d2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Michael Glienecke", "contactEmail": "MichaelG123@gmail.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": []
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_MG))
                .andExpect(status().isBadRequest());

        //0 WEIGHT TEST
        String test_MS = """
                {
                  "manifestNo": "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b", "name": "Michael Smith", "contactEmail": "MichaelS123@gmail.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-4", "weightKg": 0 } ]
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_MS))
                .andExpect(status().isBadRequest());

        //LESS THAN 0 WEIGHT TEST
        String test_ME = """
                {
                  "manifestNo": "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b", "name": "Maddie Evelyn", "contactEmail": "MadEv@gmail.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-5", "weightKg": -1 } ]
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_ME))
                .andExpect(status().isBadRequest());

        //LESS 0 WEIGHT TEST, ONE VALID WEIGHT ITEM FIRST
        String test_ER = """
                {
                  "manifestNo": "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b", "name": "Evie Read", "contactEmail": "ERead@gmail.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-6", "weightKg": 10 }, { "tariffCode": "TRF-7", "weightKg": 0 } ]
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_ER))
                .andExpect(status().isBadRequest());

        //LESS THAN 0 WEIGHT TEST, ONE VALID WEIGHT ITEM FIRST
        String test_STe = """
                {
                  "manifestNo": "3d2d1c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d4e-4f21-9a0b-1c2d3e4f5a6b", "name": "Steve Ten", "contactEmail": "STen@gmail.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-6", "weightKg": 10 }, { "tariffCode": "TRF-7", "weightKg": -1 } ]
                }
                """;

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_STe))
                .andExpect(status().isBadRequest());
    }

    @Test
    //@Disabled("TODO: implement")
    void duplicateManifestIsAConflict() throws Exception {
        // TODO: register the same manifestNo twice -> 409 DUPLICATE_MANIFEST
        String test_MM = """
                {
                  "manifestNo": "3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Marshal Mathers", "contactEmail": "Eminem1990@gmil.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-01",
                  "parcels": [ { "tariffCode": "TRF-1", "weightKg": 500 } ]
                }
                """;

        //HAS THE SAME MANIFEST NUM AS test_MM
        String test_KW = """
                {
                  "manifestNo": "3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8",
                  "carrier": { "carrierId": "9c9c9c66-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Kanye West", "contactEmail": "KanyeWest@gmil.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-02",
                  "parcels": [ { "tariffCode": "TRF-3", "weightKg": 50 } ]
                }
                """;

        //HAS DIFFERENT MANIFEST NUM
        String test_FC = """
                {
                  "manifestNo": "7a4d6c8f-7a13-3f96-7e29-d2e2b1c9e8ec6",
                  "carrier": { "carrierId": "8c8c8cc77-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Fifty Cent", "contactEmail": "50cent@gmil.com" },
                  "dispatchDate": "2026-11-19",
                  "originWarehouse": "EDI-03",
                  "parcels": [ { "tariffCode": "TRF-4", "weightKg": 12 } ]
                }
                """;

        MvcResult ret = mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_MM))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.manifestNo").value("3d2b2c5e-6e63-5e89-6d71-e7d7a6b1c5e8"))
                .andReturn();

        //making sure that the content is all there before performing the duplicate manifest request
        String shipment = JsonPath.read(ret.getResponse().getContentAsString(), "$.shipmentRef");
        String uriFroShip = String.format("/shipments/%s", shipment);
        String uriToManiSR = String.format("/shipments/%s/manifest", shipment);

        mvc.perform(get(uriFroShip)).andExpect(status().isOk());
        mvc.perform(get(uriToManiSR)).andExpect(status().isOk());

        String carrierId = JsonPath.read(ret.getResponse().getContentAsString(), "$.carrierId");
        String uriToCar = String.format("/carriers/%s/shipments", carrierId);

        mvc.perform(get(uriToCar)).andExpect(status().isOk());

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_MM))
                .andExpect(status().isConflict());

        //to test it is because of the manifest number
        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(test_FC))
                .andExpect(status().isCreated());
    }
}
