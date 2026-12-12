package me.wyne.connection;

import me.wyne.connection.api.ConnectionPool;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

class TrackedConnectionPool<T> implements ConnectionPool<T> {

    private final ConnectionPool<T> delegate;
    private final Consumer<ConnectionPool<?>> onClose;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    TrackedConnectionPool(@NotNull ConnectionPool<T> delegate, @NotNull Consumer<ConnectionPool<?>> onClose) {
        this.delegate = delegate;
        this.onClose = onClose;
    }

    @Override
    public boolean isActive() {
        return !closed.get() && delegate.isActive();
    }

    @Override
    public @NotNull Connection getConnection() throws SQLException {
        return delegate.getConnection();
    }

    @Override
    public @NotNull T getSource() {
        return delegate.getSource();
    }

    @Override
    public void close() throws Exception {
        if (!closed.compareAndSet(false, true))
            return;
        try {
            delegate.close();
        } finally {
            onClose.accept(this);
        }
    }

}
