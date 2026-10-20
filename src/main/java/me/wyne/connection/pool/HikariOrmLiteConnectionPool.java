package me.wyne.connection.pool;

import com.j256.ormlite.jdbc.DataSourceConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import com.zaxxer.hikari.HikariDataSource;
import me.wyne.connection.api.ConnectionPool;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Consumer;

public class HikariOrmLiteConnectionPool implements ConnectionPool<ConnectionSource> {

    /**
     * Autocommit is off unless a constructor says otherwise, so a caller that takes a
     * {@link Connection} owns the transaction on it.
     */
    public static final boolean DEFAULT_AUTO_COMMIT = false;

    private final String url;
    private final String username;
    private final String password;
    private final boolean autoCommit;

    private final HikariDataSource dataSource = new HikariDataSource();
    private ConnectionSource connectionSource;

    public HikariOrmLiteConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password) throws SQLException {
        this(url, username, password, DEFAULT_AUTO_COMMIT, source -> {});
    }

    public HikariOrmLiteConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password,
                                       boolean autoCommit) throws SQLException {
        this(url, username, password, autoCommit, source -> {});
    }

    public HikariOrmLiteConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password,
                                       @NotNull Consumer<@NotNull HikariDataSource> configurator) throws SQLException {
        this(url, username, password, DEFAULT_AUTO_COMMIT, configurator);
    }

    public HikariOrmLiteConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password,
                                       boolean autoCommit, @NotNull Consumer<@NotNull HikariDataSource> configurator) throws SQLException {
        this.url = url;
        this.username = username;
        this.password = password;
        this.autoCommit = autoCommit;
        initializeDataSource(configurator);
    }

    public void initializeDataSource() throws SQLException {
        initializeDataSource(source -> {});
    }

    /**
     * Building the connection source starts the Hikari pool, which seals its configuration,
     * so the constructor configurator is the only usable hook for this implementation.
     * <p>
     * The configurator runs last, so it can override the autocommit mode this pool was built with.
     */
    public void initializeDataSource(@NotNull Consumer<@NotNull HikariDataSource> configurator) throws SQLException {
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setAutoCommit(autoCommit);
        configurator.accept(dataSource);
        connectionSource = new DataSourceConnectionSource(dataSource, url);
    }

    @Override
    public boolean isActive() {
        return dataSource.isRunning();
    }

    @Override
    public @NotNull Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * @return the autocommit mode this pool was built with, before any constructor configurator
     * applied to the data source; see {@link HikariDataSource#isAutoCommit()} for the effective value
     */
    public boolean isAutoCommit() {
        return autoCommit;
    }

    @Override
    public @NotNull ConnectionSource getSource() {
        return connectionSource;
    }

    @Override
    public void close() throws Exception {
        connectionSource.close();
        dataSource.close();
    }

}
