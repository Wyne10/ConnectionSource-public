package me.wyne.connection.api;

import com.j256.ormlite.jdbc.JdbcPooledConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import com.zaxxer.hikari.HikariDataSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.SQLException;
import java.util.function.Consumer;

/**
 * Owns the plugin's primary SQL {@link ConnectionPool}, backed by an ORMLite
 * {@link ConnectionSource}, and creates consumer-owned secondary pools.
 * <p>
 * Closing this provider via {@link #close()} closes the primary pool along with any
 * secondary pools that have not yet been closed by their callers; do not close the
 * primary pool returned by {@link #getConnectionPool()} independently.
 */
public interface ConnectionProvider extends AutoCloseable {

    /**
     * @return the current primary connection pool, or {@code null} if the pool has not been established
     * (e.g. {@link SqlConfig#isConfigured()} is {@code false} or pool creation failed)
     */
    @Nullable ConnectionPool<ConnectionSource> getConnectionPool();
    @NotNull SqlConfig getConfig();

    /**
     * Closes the current primary connection pool, if any, and opens a new one from the current
     * {@link #getConfig()} values. Does nothing but log a warning if the config is not
     * {@link SqlConfig#isConfigured() configured}. Secondary pools opened by consumers are not affected.
     */
    void reloadConnectionPool();

    /**
     * @return whether the primary connection pool exists and is currently active
     */
    boolean isActive();

    /**
     * Opens a new HikariCP-backed ORMLite connection pool with the given connection details
     * and autocommit disabled by default.
     * <p>
     * The returned pool is owned by the caller and should be closed via {@link ConnectionPool#close()}
     * when no longer needed. Any remaining open secondary pools are closed when this provider is closed.
     *
     * @param url JDBC URL
     * @param username database username
     * @param password database password
     * @return the newly opened connection pool
     * @throws SQLException if the ORMLite connection source could not be initialized
     */
    default @NotNull ConnectionPool<ConnectionSource> openHikariOrmLitePool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password
    ) throws SQLException {
        return openHikariOrmLitePool(url, username, password, source -> {});
    }

    /**
     * Opens a new HikariCP-backed ORMLite connection pool with the given connection details and
     * HikariCP configurator. Autocommit defaults to {@code false}; the configurator runs after URL,
     * credentials, and autocommit are set and before the pool is sealed by ORMLite initialization.
     * <p>
     * The returned pool is owned by the caller and should be closed via {@link ConnectionPool#close()}
     * when no longer needed. Any remaining open secondary pools are closed when this provider is closed.
     *
     * @param url JDBC URL
     * @param username database username
     * @param password database password
     * @param configurator callback for configuring the underlying {@link HikariDataSource}
     * @return the newly opened connection pool
     * @throws SQLException if the ORMLite connection source could not be initialized
     */
    @NotNull ConnectionPool<ConnectionSource> openHikariOrmLitePool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password,
            @NotNull Consumer<@NotNull HikariDataSource> configurator
    ) throws SQLException;

    /**
     * Opens a new raw HikariCP connection pool with the given connection details
     * and autocommit disabled by default.
     * <p>
     * The returned pool is owned by the caller and should be closed via {@link ConnectionPool#close()}
     * when no longer needed. Any remaining open secondary pools are closed when this provider is closed.
     *
     * @param url JDBC URL
     * @param username database username
     * @param password database password
     * @return the newly opened connection pool
     */
    default @NotNull ConnectionPool<HikariDataSource> openHikariPool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password
    ) {
        return openHikariPool(url, username, password, source -> {});
    }

    /**
     * Opens a new raw HikariCP connection pool with the given connection details and configurator.
     * Autocommit defaults to {@code false}; the configurator runs after URL, credentials, and
     * autocommit are set.
     * <p>
     * The returned pool is owned by the caller and should be closed via {@link ConnectionPool#close()}
     * when no longer needed. Any remaining open secondary pools are closed when this provider is closed.
     *
     * @param url JDBC URL
     * @param username database username
     * @param password database password
     * @param configurator callback for configuring the underlying {@link HikariDataSource}
     * @return the newly opened connection pool
     */
    @NotNull ConnectionPool<HikariDataSource> openHikariPool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password,
            @NotNull Consumer<@NotNull HikariDataSource> configurator
    );

    /**
     * Opens a new ORMLite-only connection pool with the given connection details.
     * <p>
     * The returned pool is owned by the caller and should be closed via {@link ConnectionPool#close()}
     * when no longer needed. Any remaining open secondary pools are closed when this provider is closed.
     *
     * @param url JDBC URL
     * @param username database username
     * @param password database password
     * @return the newly opened connection pool
     * @throws SQLException if the ORMLite connection source could not be initialized
     */
    default @NotNull ConnectionPool<ConnectionSource> openOrmLitePool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password
    ) throws SQLException {
        return openOrmLitePool(url, username, password, source -> {});
    }

    /**
     * Opens a new ORMLite-only connection pool with the given connection details and configurator.
     * The configurator runs after URL and credentials are set and before the pool is initialized.
     * <p>
     * The returned pool is owned by the caller and should be closed via {@link ConnectionPool#close()}
     * when no longer needed. Any remaining open secondary pools are closed when this provider is closed.
     *
     * @param url JDBC URL
     * @param username database username
     * @param password database password
     * @param configurator callback for configuring the underlying {@link JdbcPooledConnectionSource}
     * @return the newly opened connection pool
     * @throws SQLException if the ORMLite connection source could not be initialized
     */
    @NotNull ConnectionPool<ConnectionSource> openOrmLitePool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password,
            @NotNull Consumer<@NotNull JdbcPooledConnectionSource> configurator
    ) throws SQLException;

}
