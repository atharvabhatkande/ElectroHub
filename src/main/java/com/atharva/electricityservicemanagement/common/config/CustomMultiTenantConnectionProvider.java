package com.atharva.electricityservicemanagement.common.config;

import com.atharva.electricityservicemanagement.common.exception.SqlException;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT_SCHEMA_INVALID;

@Component
@RequiredArgsConstructor
public class CustomMultiTenantConnectionProvider implements MultiTenantConnectionProvider<String>, HibernatePropertiesCustomizer {
    private static final String PUBLIC_SCHEMA="public";

    private final DataSource dataSource;
    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        Connection connection=getAnyConnection();
        try{
            setSearchPath(connection,tenantIdentifier);
            return connection;
        }catch (SQLException | RuntimeException e){
            connection.close();
            throw e;
        }
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        try{
            setSearchPath(connection,PUBLIC_SCHEMA);
        }finally {
            connection.close();
        }
    }

    //always sets the path, so a pooled connection can never keep the schema of an earlier request
    private void setSearchPath(Connection connection,String schemaName) throws SQLException {
        String searchPath=PUBLIC_SCHEMA;
        if(schemaName!=null && !schemaName.equals(PUBLIC_SCHEMA)){
            if(!TenantSchemaResolver.isValidSchemaName(schemaName)){
                throw new SqlException(TENANT_SCHEMA_INVALID);
            }
            searchPath=schemaName+", "+PUBLIC_SCHEMA;
        }
        try(Statement statement=connection.createStatement()){
            statement.execute("SET search_path TO "+searchPath);
        }
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> aClass) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> aClass) {
        return null;
    }

    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties.put(MultiTenancySettings.MULTI_TENANT_CONNECTION_PROVIDER,this);
    }
}
