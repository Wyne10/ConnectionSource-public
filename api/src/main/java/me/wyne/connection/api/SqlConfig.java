package me.wyne.connection.api;

import org.jetbrains.annotations.Nullable;

/**
 * Exposes the plugin's configured JDBC connection settings.
 */
public interface SqlConfig {

    /**
     * @return the configured JDBC driver library name (e.g. {@code MYSQL}, {@code SQLITE}, {@code NONE})
     */
    @Nullable String getDriver();
    @Nullable String getJdbcUrl();
    @Nullable String getUsername();
    @Nullable String getPassword();

    /**
     * @return whether pooled connections are handed out with autocommit on; when {@code false},
     * a plugin taking a raw {@link java.sql.Connection} must commit or roll back itself
     */
    boolean isAutoCommit();

    /**
     * @return whether a JDBC URL and username are both set, making {@link #getJdbcUrl()} usable to open connections
     */
    boolean isConfigured();

    /**
     * Loads and registers the JDBC driver named by {@link #getDriver()}. Logs and returns without throwing
     * if the driver name is unrecognized or registration fails.
     */
    void registerDriver();

}
