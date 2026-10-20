package me.wyne.connection.pool;

import com.zaxxer.hikari.HikariDataSource;
import me.wyne.connection.api.ConnectionPool;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Consumer;

public class HikariConnectionPool implements ConnectionPool<HikariDataSource> {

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

    public HikariConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password) {
        this(url, username, password, DEFAULT_AUTO_COMMIT, source -> {});
    }

    public HikariConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password,
                                boolean autoCommit) {
        this(url, username, password, autoCommit, source -> {});
    }

    public HikariConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password,
                                @NotNull Consumer<@NotNull HikariDataSource> configurator) {
        this(url, username, password, DEFAULT_AUTO_COMMIT, configurator);
    }

    public HikariConnectionPool(@NotNull String url, @NotNull String username, @NotNull String password,
                                boolean autoCommit, @NotNull Consumer<@NotNull HikariDataSource> configurator) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.autoCommit = autoCommit;
        initializeDataSource(configurator);
    }

    public void initializeDataSource() {
        initializeDataSource(source -> {});
    }

    /**
     * HikariCP seals a data source configuration once the pool has started, so calling this
     * after the first connection has been handed out throws {@link IllegalStateException}.
     * <p>
     * The configurator runs last, so it can override the autocommit mode this pool was built with.
     */
    public void initializeDataSource(@NotNull Consumer<@NotNull HikariDataSource> configurator) {
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setAutoCommit(autoCommit);
        configurator.accept(dataSource);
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
    public @NotNull HikariDataSource getSource() {
        return dataSource;
    }

    @Override
    public void close() {
        dataSource.close();
    }

}
