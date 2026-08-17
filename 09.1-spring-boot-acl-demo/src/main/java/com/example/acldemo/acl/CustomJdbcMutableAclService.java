package com.example.acldemo.acl;

import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.security.acls.jdbc.JdbcMutableAclService;
import org.springframework.security.acls.jdbc.LookupStrategy;
import org.springframework.security.acls.model.AclCache;
import org.springframework.security.acls.model.Sid;
import org.springframework.security.acls.domain.PrincipalSid;
import org.springframework.security.acls.domain.GrantedAuthoritySid;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * JdbcMutableAclService variant that retrieves generated keys via JDBC
 * (PreparedStatement.getGeneratedKeys) instead of relying on database-specific
 * identity() / scope_identity functions. This makes it work with H2 2.x and
 * other JDBC-compliant drivers that return generated keys.
 */
public class CustomJdbcMutableAclService extends JdbcMutableAclService {

    private final DataSource dataSource;

    public CustomJdbcMutableAclService(DataSource dataSource, LookupStrategy lookupStrategy, AclCache aclCache) {
        super(dataSource, lookupStrategy, aclCache);
        this.dataSource = dataSource;
    }

    @Override
    protected Long createOrRetrieveClassPrimaryKey(String type, boolean allowCreate, Class idType) {
        List<Long> classIds = this.jdbcOperations.queryForList("select id from acl_class where class=?", Long.class, type);
        if (!classIds.isEmpty()) {
            return classIds.get(0);
        }
        if (allowCreate) {
            // Use direct JDBC to get generated keys reliably
            String insertSql = "insert into acl_class (class) values (?)";
            Connection conn = DataSourceUtils.getConnection(this.dataSource);
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, type);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                }
            }
            catch (SQLException ex) {
                throw new RuntimeException("Unable to insert acl_class row", ex);
            }
            finally {
                DataSourceUtils.releaseConnection(conn, this.dataSource);
            }
        }
        return null;
    }

    @Override
    protected Long createOrRetrieveSidPrimaryKey(String sidName, boolean sidIsPrincipal, boolean allowCreate) {
        List<Long> sidIds = this.jdbcOperations.queryForList("select id from acl_sid where principal=? and sid=?", Long.class, sidIsPrincipal, sidName);
        if (!sidIds.isEmpty()) {
            return sidIds.get(0);
        }
        if (allowCreate) {
            String insertSql = "insert into acl_sid (principal, sid) values (?, ?)";
            Connection conn = DataSourceUtils.getConnection(this.dataSource);
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setBoolean(1, sidIsPrincipal);
                ps.setString(2, sidName);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                }
            }
            catch (SQLException ex) {
                throw new RuntimeException("Unable to insert acl_sid row", ex);
            }
            finally {
                DataSourceUtils.releaseConnection(conn, this.dataSource);
            }
        }
        return null;
    }

    @Override
    protected Long createOrRetrieveSidPrimaryKey(Sid sid, boolean allowCreate) {
        if (sid instanceof PrincipalSid) {
            String sidName = ((PrincipalSid) sid).getPrincipal();
            return createOrRetrieveSidPrimaryKey(sidName, true, allowCreate);
        }
        if (sid instanceof GrantedAuthoritySid) {
            String sidName = ((GrantedAuthoritySid) sid).getGrantedAuthority();
            return createOrRetrieveSidPrimaryKey(sidName, false, allowCreate);
        }
        throw new IllegalArgumentException("Unsupported implementation of Sid");
    }
}
