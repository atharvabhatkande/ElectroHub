package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailSendException;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//from a reading to the electricity bill of a customer
class BillingTest extends WorkflowTest {
    private PlatformUsers customer;
    private PlatformUsers biller;
    private String billerToken;
    private String customerToken;
    private TenantLocation tenantLocation;
    private Long meterTypeId;
    private String meterNo;
    private String query;

    //rate 8.55, fixed charge 50, initial reading 100
    @BeforeEach
    void createMeter() throws Exception {
        customer=createPlatformUser(RoleType.CUSTOMER);
        customerToken=loginPlatform(customer);
        biller=createPlatformUser(RoleType.BILLER);
        addServiceArea(biller,location);
        billerToken=loginPlatform(biller);
        query="?tenantId="+tenant.getId();
        tenantLocation=createTenantLocation(operationalHeadToken,location);
        meterTypeId=createMeterType(operationalHeadToken,"8.55","50",0,0);
        meterNo=addMeter(customer);
    }

    /*
     * 223 - 100 = 123 units, 123 x 8.55 = 1051.65, 18% tax = 189.297 = 189.30
     * 1051.65 + 189.30 + 50 = 1290.95
     */
    @Test
    void aBillIsCalculatedAndShownToTheCustomer() throws Exception {
        Long billId=billReading(223);

        getAs(customerToken,"/platform/customer/bills/"+billId+query).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerName").value("Atharva Bhatkande")).andExpect(jsonPath("$.data.meterNumber").value(meterNo))
                .andExpect(jsonPath("$.data.previousReading").value(100)).andExpect(jsonPath("$.data.currentReading").value(223))
                .andExpect(jsonPath("$.data.unitsConsumed").value(123)).andExpect(jsonPath("$.data.ratePerUnit").value(8.55))
                .andExpect(jsonPath("$.data.amount").value(1051.65)).andExpect(jsonPath("$.data.taxPercent").value(18))
                .andExpect(jsonPath("$.data.tax").value(189.30)).andExpect(jsonPath("$.data.fixedCharge").value(50.0))
                .andExpect(jsonPath("$.data.totalAmount").value(1290.95)).andExpect(jsonPath("$.data.billStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.billingMonth").value(YearMonth.now().toString()))
                .andExpect(jsonPath("$.data.generatedAt").isNotEmpty()).andExpect(jsonPath("$.data.dueDate").isNotEmpty());
    }

    //the second row would give 1.00 with double, because double stores 1.005 as 1.00499999...
    @ParameterizedTest
    @CsvSource({"0.3333,0,107,2.33,0.42,2.75","1.005,0,101,1.01,0.18,1.19","8.55,50,100,0.00,0.00,50.00","8.55,0,100,0.00,0.00,0.00","0.1,0.2,103,0.30,0.05,0.55"})
    void amountsAreRoundedToTwoDecimals(String rate,String fixedCharge,long reading,String amount,String tax,String total) throws Exception {
        patchAs(operationalHeadToken,"/tenant/meter-type","{\"meterTypeId\":%d,\"ratePerUnit\":%s,\"fixedCharge\":%s}".formatted(meterTypeId,rate,fixedCharge)).andExpect(status().isOk());
        Long billId=billReading(reading);

        for(String[] expected:new String[][]{{"amount",amount},{"tax",tax},{"total_amount",total}}){
            BigDecimal stored=jdbcTemplate.queryForObject("SELECT "+expected[0]+" FROM "+tenant.getSchemaName()+".bill WHERE id=?",BigDecimal.class,billId);
            assertEquals(new BigDecimal(expected[1]),stored,expected[0]);
        }
    }

    @Test
    void aBillNeedsARateAndAValidReading() throws Exception {
        String schema=tenant.getSchemaName();
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,223));
        //0 and null are what older versions stored for "no rate"
        for(String missing:new String[]{"rate_per_unit=0","rate_per_unit=NULL","rate_per_unit=8.55,fixed_charge=NULL"}){
            jdbcTemplate.update("UPDATE "+schema+".meter_type SET "+missing);
            generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isConflict()).andExpect(jsonPath("$.errorResponseList[0].message").value(containsString("rate")));
        }
        jdbcTemplate.update("UPDATE "+schema+".meter_type SET fixed_charge=50");
        generateBill(billerToken,tenant,meterNo,null).andExpect(status().isBadRequest());
        generateBill(billerToken,tenant,meterNo,999).andExpect(status().isNotFound());

        //rows like these can only exist from before the check in the database
        jdbcTemplate.execute("ALTER TABLE "+schema+".meter_reading DROP CONSTRAINT ck_meter_reading");
        for(String invalid:new String[]{"40","NULL"}){
            jdbcTemplate.update("UPDATE "+schema+".meter_reading SET current_reading="+invalid);
            generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isConflict());
        }
        assertEquals(0,count("SELECT count(*) FROM "+schema+".bill"));
    }

    @Test
    void aBillNeedsTheRequiredNumberOfPhotos() throws Exception {
        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".meter_type SET photos_required=2");
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,223));
        String addPhoto="INSERT INTO "+tenant.getSchemaName()+".meter_reading_photo(meter_reading_id,photo_url,captured_at) VALUES (?,'x.jpg',now())";

        jdbcTemplate.update(addPhoto,readingId);
        generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isConflict());
        jdbcTemplate.update(addPhoto,readingId);
        generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isCreated());
    }

    @Test
    void parallelRequestsCreateOneReadingAndOneBill() throws Exception {
        List<Integer> readings=inParallel(()->enterReading(billerToken,tenant,meterNo,223).andReturn().getResponse().getStatus());
        assertEquals(1,readings.stream().filter(status->status==201).count(),readings.toString());
        assertEquals(4,readings.stream().filter(status->status==409).count(),readings.toString());

        Long readingId=insert("SELECT id FROM "+tenant.getSchemaName()+".meter_reading");
        List<Integer> bills=inParallel(()->generateBill(billerToken,tenant,meterNo,readingId).andReturn().getResponse().getStatus());
        assertEquals(1,bills.stream().filter(status->status==201).count(),bills.toString());
        assertEquals(4,bills.stream().filter(status->status==409).count(),bills.toString());
        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".bill"));
    }

    @Test
    void aNewRateDoesNotChangeOldBills() throws Exception {
        Long oldBill=billReading(223);
        moveReadingsToPreviousMonth(tenant);
        patchAs(operationalHeadToken,"/tenant/meter-type","{\"meterTypeId\":%d,\"ratePerUnit\":10,\"fixedCharge\":100}".formatted(meterTypeId)).andExpect(status().isOk());
        Long newBill=billReading(323);

        getAs(customerToken,"/platform/customer/bills/"+oldBill+query).andExpect(jsonPath("$.data.ratePerUnit").value(8.55)).andExpect(jsonPath("$.data.totalAmount").value(1290.95));
        getAs(customerToken,"/platform/customer/bills/"+newBill+query).andExpect(jsonPath("$.data.unitsConsumed").value(100)).andExpect(jsonPath("$.data.totalAmount").value(1280.0));
    }

    @Test
    void theCustomerGetsTheBillByEmail() throws Exception {
        clearInvocations(emailService);
        Long billId=billReading(223);
        ArgumentCaptor<String> text=ArgumentCaptor.forClass(String.class);
        verify(emailService).sendEmail(eq(customer.getUsername()),contains("bill"),text.capture());
        for(String part:List.of("Atharva Bhatkande",meterNo,"100","223","123","Rs. 1290.95",YearMonth.now().format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH)))){
            assertTrue(text.getValue().contains(part),part);
        }
        String url="/platform/biller/bills/"+billId+"/email"+query;
        postAs(billerToken,url,null).andExpect(status().isOk());
        verify(emailService,times(2)).sendEmail(eq(customer.getUsername()),any(),any());
        PlatformUsers otherBiller=createPlatformUser(RoleType.BILLER);
        postAs(loginPlatform(otherBiller),url,null).andExpect(status().isNotFound());
        postAs(customerToken,url,null).andExpect(status().isForbidden());
        verify(emailService,times(2)).sendEmail(any(),any(),any());
    }

    @Test
    void aFailedEmailKeepsTheBill() throws Exception {
        //when the email is sent, the bill must already be visible to other connections
        doAnswer(call->{
            assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".bill"));
            throw new MailSendException("mail server is down");
        }).when(emailService).sendEmail(any(),any(),any());
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,223));
        Long billId=readId(generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.message").value(containsString("email"))));
        generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isConflict());
        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".bill"));
        postAs(billerToken,"/platform/biller/bills/"+billId+"/email"+query,null).andExpect(status().isServiceUnavailable());
        getAs(customerToken,"/platform/customer/bills/"+billId+query).andExpect(jsonPath("$.data.totalAmount").value(1290.95));
    }

    //older versions used the last reading, even a wrong one, or 0 as the start
    @Test
    void anOldReadingWithAWrongStartIsNotBilled() throws Exception {
        String schema=tenant.getSchemaName();
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,223));
        jdbcTemplate.update("UPDATE "+schema+".meter_reading SET previous_reading=0");
        generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isConflict());
        jdbcTemplate.update("UPDATE "+schema+".meter_reading SET previous_reading=100");
        jdbcTemplate.update("UPDATE "+schema+".customer_meter SET initial_reading=NULL");
        generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isConflict());
        jdbcTemplate.update("UPDATE "+schema+".customer_meter SET initial_reading=100");
        generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isCreated());
    }

    @Test
    void billsCanBeFilteredByMeterMonthAndStatus() throws Exception {
        String personnel=loginTenant(tenant,createTenantUser(tenant,com.atharva.electricityservicemanagement.tenant.enums.RoleType.PERSONNEL));
        String billerList="/platform/biller/bills"+query+"&areaName="+location.area();
        getAs(customerToken,"/platform/customer/bills"+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());
        getAs(billerToken,billerList).andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());
        getAs(personnel,"/tenant/bill").andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());

        billReading(223);
        moveReadingsToPreviousMonth(tenant);
        Long newest=billReading(323);
        String thisMonth="&month="+YearMonth.now();

        for(String[] list:new String[][]{{customerToken,"/platform/customer/bills"+query},{billerToken,billerList},{personnel,"/tenant/bill?customerId=1"}}){
            getAs(list[0],list[1]).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(2)).andExpect(jsonPath("$.data.data[0].billId").value(newest));
            getAs(list[0],list[1]+"&size=1").andExpect(jsonPath("$.data.data.length()").value(1)).andExpect(jsonPath("$.data.totalPages").value(2));
            getAs(list[0],list[1]+thisMonth).andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.data[0].billId").value(newest));
            getAs(list[0],list[1]+"&status=PENDING&meterNo="+meterNo).andExpect(jsonPath("$.data.totalElements").value(2));
            getAs(list[0],list[1]+"&status=PAID").andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());
            getAs(list[0],list[1]+"&meterNo=UNKNOWN").andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());
            getAs(list[0],list[1]+"&month=December").andExpect(status().isBadRequest());
            getAs(list[0],list[1]+"&name=customerMeter").andExpect(status().isBadRequest());
        }
    }

    @Test
    void customersAndBillersSeeOnlyTheirOwnBills() throws Exception {
        Long billId=billReading(223);
        PlatformUsers neighbour=createPlatformUser(RoleType.CUSTOMER);
        addMeter(neighbour);
        String neighbourToken=loginPlatform(neighbour);
        getAs(neighbourToken,"/platform/customer/bills"+query).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(neighbourToken,"/platform/customer/bills/"+billId+query).andExpect(status().isNotFound());

        //a biller of an area with the same name in another city
        PlatformUsers otherBiller=createPlatformUser(RoleType.BILLER);
        addServiceArea(otherBiller,createPlatformLocation(location.city(),location.area(),cityHead));
        String otherToken=loginPlatform(otherBiller);
        getAs(otherToken,"/platform/biller/bills/"+billId+query).andExpect(status().isNotFound());
        getAs(otherToken,"/platform/biller/bills"+query+"&areaName="+location.area()).andExpect(status().isNotFound());
        generateBill(otherToken,tenant,meterNo,1).andExpect(status().isNotFound());
        getAs(billerToken,"/platform/biller/bills/"+billId+query).andExpect(status().isOk());
        generateBill(customerToken,tenant,meterNo,1).andExpect(status().isForbidden());

        jdbcTemplate.update("UPDATE platform_users SET is_enabled=false WHERE id=?",biller.getId());
        generateBill(billerToken,tenant,meterNo,1).andExpect(status().isUnauthorized());
    }

    //both tenants have a meter, a reading and a bill with id 1, but different rates
    @Test
    void billsOfTwoTenantsStaySeparate() throws Exception {
        Tenant otherTenant=onboardTenant(sales);
        String otherHead=loginTenant(otherTenant,createTenantUser(otherTenant));
        PlatformUsers otherCustomer=createPlatformUser(RoleType.CUSTOMER);
        Long otherCustomerId=onboardCustomer(crmToken,otherCustomer,"Other Person",otherTenant,createTenantLocation(otherHead,location));
        Long otherType=createMeterType(otherHead,"5","0",0,0);
        String otherMeter=meterNo(otherTenant,installMeter(otherTenant,otherCustomer,createConnection(crmToken,otherTenant,otherCustomer,otherCustomerId,otherType),0));

        Long billId=billReading(223);
        Long otherReading=readId(enterReading(billerToken,otherTenant,otherMeter,100).andExpect(status().isCreated()));
        generateBill(billerToken,tenant,otherMeter,otherReading).andExpect(status().isNotFound());
        Long otherBill=readId(generateBill(billerToken,otherTenant,otherMeter,otherReading).andExpect(status().isCreated()));
        assertEquals(billId,otherBill);

        getAs(operationalHeadToken,"/tenant/bill/"+billId).andExpect(jsonPath("$.data.totalAmount").value(1290.95));
        getAs(otherHead,"/tenant/bill/"+billId).andExpect(jsonPath("$.data.totalAmount").value(590.0)).andExpect(jsonPath("$.data.customerName").value("Other Person"));
        getAs(customerToken,"/platform/customer/bills/"+otherBill+"?tenantId="+otherTenant.getId()).andExpect(status().isForbidden());
        getAs(customerToken,"/tenant/bill").andExpect(status().isForbidden());
    }

    //a tenant of the previous version with a zero bill, a decreasing reading and a missing reading
    @Test
    void theMigrationKeepsOldReadingsAndBills() {
        String schema=unique("tenant_old");
        jdbcTemplate.execute("CREATE SCHEMA "+schema);
        Flyway old=Flyway.configure().dataSource(jdbcTemplate.getDataSource()).schemas(schema).locations("classpath:db/migration/tenant").baselineOnMigrate(true).target("9").load();
        old.migrate();
        for(String sql:new String[]{
                "tenant_state(state_name) VALUES ('Goa')","tenant_district(district_name,state_id) VALUES ('North',1)","tenant_city(city_name,district_id) VALUES ('Panaji',1)",
                "tenant_area(area_name,city_id) VALUES ('Center',1)","customer(username) VALUES ('a@electrohub.com')","customer_address(customer_id,state_id,district_id,city_id,area_id) VALUES (1,1,1,1,1)",
                "meter_type(meter_name,rate_per_unit,fixed_charge) VALUES ('Home',0,0)","customer_meter_connection(customer_id,customer_address,meter_type_id,connection_status) VALUES (1,1,1,'INSTALLED')",
                "customer_meter(customer_id,customer_meter_connection_id,meter_no,meter_status) VALUES (1,1,'M-1','ACTIVE')",
                "meter_reading(customer_meter_id,previous_reading,current_reading,reading_date) VALUES (1,0,100,'2026-10-05'),(1,100,40,'2026-11-05'),(1,40,NULL,'2026-11-06')",
                "bill(customer_meter_id,meter_reading_id,bill_number,amount,tax,total_amount) VALUES (1,1,'B-1',272.25,49.005,321.255),(1,2,'B-2',-254,0,-254)"}){
            jdbcTemplate.update("INSERT INTO "+schema+"."+sql);
        }

        Flyway.configure().dataSource(jdbcTemplate.getDataSource()).schemas(schema).locations("classpath:db/migration/tenant").baselineOnMigrate(true).load().migrate();

        assertEquals(new BigDecimal("321.255"),jdbcTemplate.queryForObject("SELECT total_amount FROM "+schema+".bill WHERE id=1",BigDecimal.class));
        assertEquals(new BigDecimal("-254"),jdbcTemplate.queryForObject("SELECT total_amount FROM "+schema+".bill WHERE id=2",BigDecimal.class));
        assertEquals(3,count("SELECT count(*) FROM "+schema+".meter_reading"));
        //October is clear, November has two readings and gets no month
        assertEquals(List.of(1L),jdbcTemplate.queryForList("SELECT id FROM "+schema+".meter_reading WHERE billing_month IS NOT NULL",Long.class));
        assertEquals(1,count("SELECT count(*) FROM "+schema+".customer_meter WHERE initial_reading IS NULL"));
        assertThrows(DataIntegrityViolationException.class,()->jdbcTemplate.update("INSERT INTO "+schema+".meter_reading(customer_meter_id,previous_reading,current_reading) VALUES (1,100,40)"));
        assertThrows(DataIntegrityViolationException.class,()->jdbcTemplate.update("INSERT INTO "+schema+".meter_reading(customer_meter_id,previous_reading,current_reading,billing_month) VALUES (1,100,120,'2026-10-01')"));
    }

    //---------- steps

    private String addMeter(PlatformUsers owner) throws Exception {
        Long customerId=onboardCustomer(crmToken,owner,"Atharva Bhatkande",tenant,tenantLocation);
        return meterNo(tenant,installMeter(tenant,owner,createConnection(crmToken,tenant,owner,customerId,meterTypeId),100));
    }

    private Long billReading(long currentReading) throws Exception {
        Long readingId=readId(enterReading(billerToken,tenant,meterNo,currentReading).andExpect(status().isCreated()));
        return readId(generateBill(billerToken,tenant,meterNo,readingId).andExpect(status().isCreated()));
    }

    private interface Request {
        int send() throws Exception;
    }

    private List<Integer> inParallel(Request request){
        List<CompletableFuture<Integer>> requests=IntStream.range(0,5).mapToObj(i->CompletableFuture.supplyAsync(()->{
            try{
                return request.send();
            }catch (Exception e){
                throw new IllegalStateException(e);
            }
        })).toList();
        return requests.stream().map(CompletableFuture::join).toList();
    }
}
