package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.util.EmailService;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.platform.service.AuthService;
import com.atharva.electricityservicemanagement.platform.service.TenantService;
import com.atharva.electricityservicemanagement.tenant.service.TenantAuthService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base class of all tests that need the application.
 * It starts a temporary PostgreSQL once and replaces the email service, so no real email is sent.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTest {
    protected static final String PASSWORD="secret123";
    protected static final EmbeddedPostgres POSTGRES=startPostgres();

    @MockitoBean
    protected EmailService emailService;

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected PlatformUserRepository platformUserRepository;
    @Autowired
    protected TenantRepository tenantRepository;
    @Autowired
    protected TenantService tenantService;

    private static EmbeddedPostgres startPostgres(){
        try{
            return EmbeddedPostgres.start();
        }catch (IOException e){
            throw new IllegalStateException("Could not start the test database",e);
        }
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url",()->POSTGRES.getJdbcUrl("postgres","postgres"));
        registry.add("spring.datasource.username",()->"postgres");
        registry.add("spring.datasource.password",()->"postgres");
    }

    @AfterEach
    void clearTenantContext(){
        TenantContext.clear();
    }

    //---------- test data: every test creates its own users and tenants, with unique names

    protected String unique(String prefix){
        return prefix+UUID.randomUUID().toString().substring(0,8);
    }

    protected PlatformUsers createPlatformUser(RoleType role){
        return platformUserRepository.save(PlatformUsers.builder()
                .username(unique(role.name().toLowerCase())+"@electrohub.com")
                .password(passwordEncoder.encode(PASSWORD))
                .isEnabled(true)
                .roles(AuthService.getALlRoles(role))
                .build());
    }

    protected Tenant onboardTenant(PlatformUsers onboardedBy){
        String providerName=unique("Provider");
        tenantService.onBoardTenant(new TenantOnBoardRequest(providerName,unique("poc")+"@electrohub.com"),onboardedBy);
        return tenantRepository.findByProviderName(providerName).orElseThrow();
    }

    protected String createTenantUser(Tenant tenant){
        return createTenantUser(tenant,com.atharva.electricityservicemanagement.tenant.enums.RoleType.OPERATIONAL_HEAD);
    }

    //inserts a staff member directly into the schema of the tenant
    protected String createTenantUser(Tenant tenant,com.atharva.electricityservicemanagement.tenant.enums.RoleType role){
        String username=unique(role.name().toLowerCase())+"@electrohub.com";
        Long id=insert("INSERT INTO "+tenant.getSchemaName()+".tenant_users(username,password,is_enabled) VALUES (?,?,true) RETURNING id",
                username,passwordEncoder.encode(PASSWORD));
        TenantAuthService.getAllRoles(role).forEach(tenantRole->
                jdbcTemplate.update("INSERT INTO "+tenant.getSchemaName()+".tenant_users_roles VALUES (?,?)",id,tenantRole.name()));
        return username;
    }

    protected Long insert(String sql,Object... values){
        return jdbcTemplate.queryForObject(sql,Long.class,values);
    }

    protected int count(String sql,Object... values){
        return jdbcTemplate.queryForObject(sql,Integer.class,values);
    }

    //---------- requests

    protected String loginPlatform(PlatformUsers user) throws Exception {
        return readTokens(send(post("/platform/auth/login"),null,loginBody(user.getUsername(),PASSWORD))).get("accessToken").asText();
    }

    protected String loginTenant(Tenant tenant,String username) throws Exception {
        return readTokens(send(post("/tenant/auth/login").header("X-TENANT-NAME",tenant.getId()),null,loginBody(username,PASSWORD)))
                .get("accessToken").asText();
    }

    protected String loginBody(String username,String password){
        return """
                {"username":"%s","password":"%s"}""".formatted(username,password);
    }

    protected JsonNode readTokens(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }

    protected ResultActions getAs(String token,String url) throws Exception {
        return send(get(url),token,null);
    }

    protected ResultActions postAs(String token,String url,String json) throws Exception {
        return send(post(url),token,json);
    }

    protected ResultActions patchAs(String token,String url,String json) throws Exception {
        return send(patch(url),token,json);
    }

    protected ResultActions send(MockHttpServletRequestBuilder request,String token,String json) throws Exception {
        if(token!=null){
            request.header("Authorization","Bearer "+token);
        }
        if(json!=null){
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    //---------- invitations: the code is only in the email, so tests read it from the database

    protected void registerInvited(String email) throws Exception {
        String code=jdbcTemplate.queryForObject("SELECT code FROM invitation WHERE email=?",String.class,email);
        postAs(null,"/platform/auth/register",registerBody(email,code))
                .andExpect(status().isCreated());
    }

    protected String registerBody(String email,String code){
        return """
                {"username":"%s","password":"%s","code":"%s","fullName":"Test Person"}""".formatted(email,PASSWORD,code);
    }

    //the id of the created record
    protected Long readId(ResultActions result) throws Exception {
        return readTokens(result).get("id").asLong();
    }

    protected PlatformUsers findUser(String email){
        return platformUserRepository.findByUsername(email).orElseThrow();
    }
}
