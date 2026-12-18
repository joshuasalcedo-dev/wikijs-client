package io.joshuasalcedo.wikijs.client;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Passes the outcome of every request on to the registered handlers.
 * Each handler runs on its own virtual thread and receives outcomes one at a time, in the order they arrived,
 * so a slow or failing handler affects neither the requests nor the other handlers.
 */
public final class ResponsePublisher {

    private static final Logger LOG = System.getLogger(ResponsePublisher.class.getName());
    private static final long CLOSE_TIMEOUT_SECONDS = 5;

    private final List<Registration<?>> registrations = new CopyOnWriteArrayList<>();

    ResponsePublisher() {
    }

    /** Registers a handler for the outcome of every request. */
    public void register(ResponseHandler<Object> handler) {
        register(Object.class, handler);
    }

    /**
     * Registers a handler for requests that return the given type, including when they fail.
     * Lists are matched as {@code List.class}, whatever they contain.
     */
    public <T> void register(Class<T> type, ResponseHandler<? super T> handler) {
        registrations.add(new Registration<>(
                Objects.requireNonNull(type, "type"), Objects.requireNonNull(handler, "handler")));
    }

    /** Removes every registration of the handler. Outcomes already queued for it are still delivered. */
    public void unregister(ResponseHandler<?> handler) {
        for (Registration<?> registration : registrations) {
            if (registration.handler == handler && registrations.remove(registration)) {
                registration.executor.shutdown();
            }
        }
    }

    /** @param type what the request returns, which is also known when it failed */
    void publish(RequestInfo request, Class<?> type, Object response, Throwable error) {
        for (Registration<?> registration : registrations) {
            if (registration.type.isAssignableFrom(type)) {
                registration.deliver(request, response, error);
            }
        }
    }

    /** Waits briefly for queued outcomes to be delivered. */
    void close() {
        List<Registration<?>> closing = List.copyOf(registrations);
        registrations.clear();
        closing.forEach(registration -> registration.executor.shutdown());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(CLOSE_TIMEOUT_SECONDS);
        try {
            for (Registration<?> registration : closing) {
                registration.executor.awaitTermination(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Calls a handler. A bug in it is logged and goes no further. */
    static <T> void call(
            ResponseHandler<? super T> handler, RequestInfo request, T response, Throwable error) {
        try {
            if (error == null) {
                handler.onResponse(request, response);
            } else {
                handler.onError(request, error);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.ERROR, "Response handler " + handler.getClass().getName() + " failed", e);
        }
    }

    private static final class Registration<T> {
        final Class<T> type;
        final ResponseHandler<? super T> handler;
        final ExecutorService executor = Executors.newSingleThreadExecutor(
                Thread.ofVirtual().name("wikijs-handler-", 0).factory());

        Registration(Class<T> type, ResponseHandler<? super T> handler) {
            this.type = type;
            this.handler = handler;
        }

        void deliver(RequestInfo request, Object response, Throwable error) {
            try {
                executor.execute(() -> call(handler, request, type.cast(response), error));
            } catch (RejectedExecutionException e) {
                // Unregistered or closed while this outcome was being published.
            }
        }
    }
}
