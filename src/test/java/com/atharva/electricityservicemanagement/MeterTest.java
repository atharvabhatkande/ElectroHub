package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

//meter types with rates, installation, readings and photos
class MeterTest extends WorkflowTest {
    private static final byte[] JPEG={(byte)0xFF,(byte)0xD8,(byte)0xFF,(byte)0xE0,1,2,3,4,5,6};
    private static final byte[] PNG={(byte)0x89,'P','N','G','\r','\n',0x1A,'\n',1,2};

    private PlatformUsers biller;
    private String billerToken;
    private Long meterTypeId;
    private Long connectionId;
    private Long meterId;
    private String meterNo;
    private String query;

    //a meter that already showed 100 when it was installed
    @BeforeEach
    void createMeter() throws Exception {
        biller=createPlatformUser(RoleType.BILLER);
        addServiceArea(biller,location);
        billerToken=loginPlatform(biller);
        query="?tenantId="+tenant.getId();
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        Long customerId=onboardCustomer(crmToken,customer,"Atharva Bhatkande",tenant,createTenantLocation(operationalHeadToken,location));
        meterTypeId=createMeterType(operationalHeadToken,"8.55","50",2,0);
        connectionId=createConnection(crmToken,tenant,customer,customerId,meterTypeId);
        meterId=installMeter(tenant,customer,connectionId,100);
        meterNo=meterNo(tenant,meterId);
    }

    //---------- meter types

    @Test
    void aReadingCanContainTheLocation() throws Exception {
        String url="/platform/biller/meter/generate-reading?tenantId="+tenant.getId();
        String body="{\"meterNo\":\""+meterNo+"\",\"currentReading\":210%s}";
        for(String invalid:List.of(",\"latitude\":90.1,\"longitude\":0",",\"latitude\":0,\"longitude\":-180.1",",\"latitude\":18.5",",\"latitude\":\"NaN\",\"longitude\":0",",\"latitude\":\"north\",\"longitude\":0")){
            postAs(billerToken,url,body.formatted(invalid)).andExpect(status().isBadRequest());
        }
        postAs(billerToken,url,body.formatted(",\"latitude\":18.5204303,\"longitude\":-73.8567437")).andExpect(status().isCreated());
        getAs(billerToken,"/platform/biller/meter/"+meterNo+"/readings?tenantId="+tenant.getId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[0].latitude").value(18.5204303)).andExpect(jsonPath("$.data.data[0].longitude").value(-73.8567437));
    }

    @Test
    void ratesCanBeSetChangedAndRead() throws Exception {
        String url="/tenant/meter-type/"+meterTypeId;
        getAs(operationalHeadToken,url).andExpect(status().isOk()).andExpect(jsonPath("$.data.ratePerUnit").value(8.55))
                .andExpect(jsonPath("$.data.fixedCharge").value(50.0)).andExpect(jsonPath("$.data.photosRequired").value(2));

        patchAs(operationalHeadToken,"/tenant/meter-type","{\"meterTypeId\":%d,\"ratePerUnit\":9.1234}".formatted(meterTypeId)).andExpect(status().isOk());
        getAs(operationalHeadToken,url).andExpect(jsonPath("$.data.ratePerUnit").value(9.1234)).andExpect(jsonPath("$.data.fixedCharge").value(50.0));
        getAs(crmToken,"/platform/crm/tenant/meter-details"+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.data[0].ratePerUnit").value(9.1234));

        patchAs(operationalHeadToken,"/tenant/meter-type","{\"meterTypeId\":%d,\"ratePerUnit\":0}".formatted(meterTypeId)).andExpect(status().isBadRequest());
        String personnel=loginTenant(tenant,createTenantUser(tenant,com.atharva.electricityservicemanagement.tenant.enums.RoleType.PERSONNEL));
        postAs(personnel,"/tenant/meter-type",meterTypeBody("Solar","5","0",0,0)).andExpect(status().isForbidden());
    }

    @Test
    void photoRulesAreOptional() throws Exception {
        Long id=readId(postAs(operationalHeadToken,"/tenant/meter-type","{\"meterName\":\"Solar\",\"description\":\"Roof\",\"ratePerUnit\":5,\"fixedCharge\":0}").andExpect(status().isCreated()));

        getAs(operationalHeadToken,"/tenant/meter-type/"+id).andExpect(jsonPath("$.data.photosRequired").value(0)).andExpect(jsonPath("$.data.photosInterval").value(0));
    }

    @ParameterizedTest
    @CsvSource({"null,50,ratePerUnit","0,50,ratePerUnit","-1,50,ratePerUnit","1.00001,50,ratePerUnit","8,null,fixedCharge","8,-1,fixedCharge","8,1.005,fixedCharge"})
    void invalidPricesAreRejected(String rate,String fixedCharge,String field) throws Exception {
        postAs(operationalHeadToken,"/tenant/meter-type",meterTypeBody("Solar",rate,fixedCharge,0,0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorResponseList[0].field").value(field));
    }

    //---------- installation

    @Test
    void theInstallationStoresTheInitialReading() throws Exception {
        assertEquals(100,count("SELECT initial_reading FROM "+tenant.getSchemaName()+".customer_meter WHERE id=?",meterId));
        getAs(billerToken,"/platform/biller"+query+"&areaName="+location.area()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[0].meter.customerMeterNo").value(meterNo))
                .andExpect(jsonPath("$.data.data[0].meter.initialReading").value(100))
                .andExpect(jsonPath("$.data.data[0].meter.meterStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.data.data[0].meter.installationDate").isNotEmpty());
    }

    @Test
    void aCancelledConnectionGetsNoMeter() throws Exception {
        PlatformUsers other=createPlatformUser(RoleType.CUSTOMER);
        TenantLocation tenantLocation=new TenantLocation(1L,1L,1L,1L);
        Long otherConnection=createConnection(crmToken,tenant,other,onboardCustomer(crmToken,other,"Swapnil Patil",tenant,tenantLocation),meterTypeId);
        Long requestId=readId(postAs(cityHeadToken,"/platform/city-head/assign/technician",connectionRequestBody(tenant,other,otherConnection,technician)).andExpect(status().isCreated()));
        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".customer_meter_connection SET connection_status='CANCELLED' WHERE id=?",otherConnection);

        postAs(technicianToken,"/platform/technician/install-meter/connection/"+requestId+query,installationBody(0)).andExpect(status().isConflict());
        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".customer_meter"));
    }

    //---------- readings

    @Test
    void theFirstReadingStartsAtTheInitialReadingAndTheNextOneAtTheLast() throws Exception {
        enterReading(billerToken,tenant,meterNo,223).andExpect(status().isCreated()).andExpect(jsonPath("$.data.id").isNumber());
        moveReadingsToPreviousMonth(tenant);
        enterReading(billerToken,tenant,meterNo,300).andExpect(status().isCreated());

        for(String url:new String[]{"/platform/biller/meter/"+meterNo+"/readings"+query,
                "/platform/biller/meter/meter-readings/biller/"+biller.getId()+query+"&areaName="+location.area()}){
            getAs(billerToken,url).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(2))
                    .andExpect(jsonPath("$.data.data[0].previousReading").value(223)).andExpect(jsonPath("$.data.data[0].currentReading").value(300))
                    .andExpect(jsonPath("$.data.data[1].previousReading").value(100)).andExpect(jsonPath("$.data.data[1].currentReading").value(223))
                    .andExpect(jsonPath("$.data.data[0].capturedBy").value(biller.getId())).andExpect(jsonPath("$.data.data[0].billed").value(false))
                    .andExpect(jsonPath("$.data.data[0].billingMonth").value(java.time.YearMonth.now().toString()));
        }
    }

    @Test
    void invalidReadingsAreRejected() throws Exception {
        enterReading(billerToken,tenant,meterNo,null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorResponseList[0].field").value("currentReading"));
        enterReading(billerToken,tenant,meterNo,-5).andExpect(status().isBadRequest());
        enterReading(billerToken,tenant,meterNo,"\"abc\"").andExpect(status().isBadRequest());
        enterReading(billerToken,tenant,meterNo,99).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorResponseList[0].message").value(containsString("100")));
        enterReading(billerToken,tenant,"UNKNOWN",200).andExpect(status().isNotFound());
        assertEquals(0,count("SELECT count(*) FROM "+tenant.getSchemaName()+".meter_reading"));

        enterReading(billerToken,tenant,meterNo,200).andExpect(status().isCreated());
        enterReading(billerToken,tenant,meterNo,210).andExpect(status().isConflict());

        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".customer_meter SET meter_status='CLOSED'");
        moveReadingsToPreviousMonth(tenant);
        enterReading(billerToken,tenant,meterNo,220).andExpect(status().isConflict());
    }

    @Test
    void aMeterWithUnknownInitialReadingIsNotCountedFromZero() throws Exception {
        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".customer_meter SET initial_reading=NULL");

        enterReading(billerToken,tenant,meterNo,5000).andExpect(status().isConflict());
    }

    @Test
    void onlyTheLatestUnbilledReadingCanBeCorrected() throws Exception {
        Long first=readId(enterReading(billerToken,tenant,meterNo,2230));
        String url="/platform/biller/meter/readings/";
        patchAs(billerToken,url+first+query,"{\"currentReading\":99}").andExpect(status().isBadRequest());
        patchAs(billerToken,url+first+query,"{\"currentReading\":223}").andExpect(status().isOk());

        moveReadingsToPreviousMonth(tenant);
        Long second=readId(enterReading(billerToken,tenant,meterNo,300).andExpect(status().isCreated()));
        patchAs(billerToken,url+first+query,"{\"currentReading\":250}").andExpect(status().isConflict());

        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".meter_type SET photos_required=0");
        generateBill(billerToken,tenant,meterNo,second).andExpect(status().isCreated());
        patchAs(billerToken,url+second+query,"{\"currentReading\":310}").andExpect(status().isConflict());
    }

    @Test
    void aBillerOfAnotherAreaHasNoAccess() throws Exception {
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,200));
        Long photoId=readId(upload(billerToken,readingId,JPEG).andExpect(status().isCreated()));
        //the same area name in another city
        PlatformUsers other=createPlatformUser(RoleType.BILLER);
        addServiceArea(other,createPlatformLocation(location.city(),location.area(),cityHead));
        String token=loginPlatform(other);

        enterReading(token,tenant,meterNo,300).andExpect(status().isNotFound());
        patchAs(token,"/platform/biller/meter/readings/"+readingId+query,"{\"currentReading\":300}").andExpect(status().isNotFound());
        getAs(token,"/platform/biller/meter/"+meterNo+"/readings"+query).andExpect(status().isNotFound());
        upload(token,readingId,JPEG).andExpect(status().isNotFound());
        getAs(token,"/platform/biller/meter/readings/"+readingId+"/photos"+query).andExpect(status().isNotFound());
        getAs(token,"/platform/biller/meter/photos/"+photoId+query).andExpect(status().isNotFound());
        getAs(token,"/platform/biller/meter/meter-readings/biller/"+biller.getId()+query+"&areaName="+location.area()).andExpect(status().isForbidden());
        getAs(technicianToken,"/platform/biller/meter/photos/"+photoId+query).andExpect(status().isForbidden());
        getAs(null,"/platform/biller/meter/photos/"+photoId+query).andExpect(status().isUnauthorized());
    }

    //---------- photos

    @Test
    void photosAreStoredAndReturned() throws Exception {
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,200));
        Long first=readId(upload(billerToken,readingId,JPEG).andExpect(status().isCreated()));
        Long second=readId(upload(billerToken,readingId,PNG).andExpect(status().isCreated()));

        getAs(billerToken,"/platform/biller/meter/readings/"+readingId+"/photos"+query).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2)).andExpect(jsonPath("$.data[0].photoId").value(first));
        getAs(billerToken,"/platform/biller/meter/photos/"+first+query).andExpect(status().isOk()).andExpect(content().contentType("image/jpeg")).andExpect(content().bytes(JPEG));
        getAs(billerToken,"/platform/biller/meter/photos/"+second+query).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        //the name sent by the client ("../../photo.exe") is not used
        String fileName=jdbcTemplate.queryForObject("SELECT photo_url FROM "+tenant.getSchemaName()+".meter_reading_photo WHERE id=?",String.class,first);
        assertTrue(fileName.matches(tenant.getSchemaName()+"/[0-9a-f-]{36}\\.jpg"),fileName);
    }

    @Test
    void invalidPhotosAreRejected() throws Exception {
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,200));
        upload(billerToken,readingId,"<html>not an image</html>".getBytes()).andExpect(status().isBadRequest());
        upload(billerToken,readingId,new byte[0]).andExpect(status().isBadRequest());
        upload(billerToken,999L,JPEG).andExpect(status().isNotFound());
        assertEquals(0,count("SELECT count(*) FROM "+tenant.getSchemaName()+".meter_reading_photo"));

        //a wrong path in the database must not open other files
        Long photoId=insert("INSERT INTO "+tenant.getSchemaName()+".meter_reading_photo(meter_reading_id,photo_url,captured_at) VALUES (?,'../../pom.xml',now()) RETURNING id",readingId);
        getAs(billerToken,"/platform/biller/meter/photos/"+photoId+query).andExpect(status().isNotFound());
    }

    //a file with the name of the tenant folder makes it impossible to save the photo
    @Test
    void aFailedUploadLeavesNoRecord() throws Exception {
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,200));
        Path folder=Path.of("target/test-photos");
        Files.createDirectories(folder);
        Files.createFile(folder.resolve(tenant.getSchemaName()));

        upload(billerToken,readingId,JPEG).andExpect(status().isInternalServerError());

        assertEquals(0,count("SELECT count(*) FROM "+tenant.getSchemaName()+".meter_reading_photo"));
    }

    @Test
    void photosNeedTheConfiguredTimeBetweenThem() throws Exception {
        patchAs(operationalHeadToken,"/tenant/meter-type","{\"meterTypeId\":%d,\"photosInterval\":60}".formatted(meterTypeId)).andExpect(status().isOk());
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,200));

        upload(billerToken,readingId,JPEG).andExpect(status().isCreated());
        upload(billerToken,readingId,JPEG).andExpect(status().isConflict());
        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".meter_reading_photo SET captured_at=captured_at-INTERVAL '61 seconds'");
        upload(billerToken,readingId,JPEG).andExpect(status().isCreated());
    }

    //both tenants have a reading and a photo with id 1
    @Test
    void theSameIdsOfAnotherTenantAreNotReachable() throws Exception {
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,200));
        Long photoId=readId(upload(billerToken,readingId,JPEG).andExpect(status().isCreated()));
        Tenant otherTenant=onboardTenant(sales);
        String otherQuery="?tenantId="+otherTenant.getId();

        getAs(billerToken,"/platform/biller/meter/photos/"+photoId+otherQuery).andExpect(status().isNotFound());
        getAs(billerToken,"/platform/biller/meter/readings/"+readingId+"/photos"+otherQuery).andExpect(status().isNotFound());
        enterReading(billerToken,otherTenant,meterNo,300).andExpect(status().isNotFound());
        getAs(billerToken,"/platform/biller"+otherQuery+"&areaName="+location.area()).andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());
    }

    private ResultActions upload(String token,Long readingId,byte[] content) throws Exception {
        MockMultipartFile photo=new MockMultipartFile("photo","../../photo.exe","image/jpeg",content);
        return mockMvc.perform(multipart("/platform/biller/meter/readings/"+readingId+"/photos"+query).file(photo).header("Authorization","Bearer "+token));
    }
}
