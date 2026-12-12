package me.wyne.connection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.j256.ormlite.jdbc.JdbcPooledConnectionSource;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Getter;
import me.wyne.connection.api.ConnectionPool;
import me.wyne.connection.config.SqlConfig;
import me.wyne.connection.pool.HikariConnectionPool;
import me.wyne.connection.pool.HikariOrmLiteConnectionPool;
import me.wyne.connection.pool.OrmLiteConnectionPool;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Singleton
public class ConnectionProvider implements me.wyne.connection.api.ConnectionProvider {

    @Getter private ConnectionPool<com.j256.ormlite.support.ConnectionSource> connectionPool;

    @Getter private final ConnectionSource plugin;
    @Getter private final SqlConfig config;

    private final Set<ConnectionPool<?>> secondaryPools = ConcurrentHashMap.newKeySet();

    @Inject
    public ConnectionProvider(ConnectionSource plugin, SqlConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    @Override
    public void reloadConnectionPool() {
        if (!config.isConfigured()) {
            plugin.getLog().warn("SQL connection is not configured");
            return;
        }
        closePrimaryPool();
        try {
            this.connectionPool = new HikariOrmLiteConnectionPool(config.getJdbcUrl(), config.getUsername(), config.getPassword(), config.isAutoCommit());
        } catch (SQLException e) {
            this.connectionPool = null;
            plugin.getLog().error("An exception occurred trying to establish data source connection with {}", config.getJdbcUrl(), e);
        }
    }

    @Override
    public boolean isActive() {
        return connectionPool != null && connectionPool.isActive();
    }

    @Override
    public @NotNull ConnectionPool<com.j256.ormlite.support.ConnectionSource> openHikariOrmLitePool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password,
            @NotNull Consumer<@NotNull HikariDataSource> configurator
    ) throws SQLException {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(configurator, "configurator");
        return track(new HikariOrmLiteConnectionPool(url, username, password, configurator));
    }

    @Override
    public @NotNull ConnectionPool<HikariDataSource> openHikariPool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password,
            @NotNull Consumer<@NotNull HikariDataSource> configurator
    ) {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(configurator, "configurator");
        return track(new HikariConnectionPool(url, username, password, configurator));
    }

    @Override
    public @NotNull ConnectionPool<com.j256.ormlite.support.ConnectionSource> openOrmLitePool(
            @NotNull String url,
            @NotNull String username,
            @NotNull String password,
            @NotNull Consumer<@NotNull JdbcPooledConnectionSource> configurator
    ) throws SQLException {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(configurator, "configurator");
        return track(new OrmLiteConnectionPool(url, username, password, configurator));
    }

    private <T> @NotNull ConnectionPool<T> track(@NotNull ConnectionPool<T> pool) {
        TrackedConnectionPool<T> tracked = new TrackedConnectionPool<>(pool, secondaryPools::remove);
        secondaryPools.add(tracked);
        return tracked;
    }

    private void closePrimaryPool() {
        if (connectionPool == null)
            return;
        try {
            connectionPool.close();
        } catch (Exception e) {
            plugin.getLog().error("An exception occurred trying to close primary connection pool", e);
        } finally {
            connectionPool = null;
        }
    }

    private void closeSecondaryPools() {
        List<ConnectionPool<?>> remaining = List.copyOf(secondaryPools);
        if (remaining.isEmpty())
            return;
        plugin.getLog().warn("Closing {} unclosed secondary connection pool(s)", remaining.size());
        for (ConnectionPool<?> pool : remaining) {
            try {
                pool.close();
            } catch (Exception e) {
                plugin.getLog().error("An exception occurred trying to close secondary connection pool", e);
            }
        }
    }

    @Override
    public void close() {
        closePrimaryPool();
        closeSecondaryPools();
    }

}
