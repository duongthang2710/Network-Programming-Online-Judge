package vn.edu.ptit.npoj.transport.tcp;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import vn.edu.ptit.npoj.config.NetworkProperties;

public abstract class AbstractManagedTcpServer implements SmartLifecycle {

    private final Logger log = LoggerFactory.getLogger(getClass());
    private final AtomicBoolean running = new AtomicBoolean();
    private final NetworkProperties properties;
    private final int configuredPort;
    private final String listenerName;
    private final Semaphore connectionPermits;

    private volatile ServerSocket serverSocket;
    private volatile ExecutorService workers;
    private volatile Thread acceptThread;

    protected AbstractManagedTcpServer(
            NetworkProperties properties,
            int configuredPort,
            String listenerName
    ) {
        this.properties = properties;
        this.configuredPort = configuredPort;
        this.listenerName = listenerName;
        this.connectionPermits = new Semaphore(properties.maxConnections());
    }

    @Override
    public synchronized void start() {
        if (!properties.enabled() || running.get()) {
            return;
        }
        try {
            var socket = new ServerSocket();
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress(properties.bindAddress(), configuredPort));
            serverSocket = socket;
            workers = Executors.newVirtualThreadPerTaskExecutor();
            running.set(true);
            acceptThread = Thread.ofPlatform()
                    .name("npoj-" + listenerName + "-accept")
                    .daemon(true)
                    .start(this::acceptLoop);
            log.info("Network listener started name={} port={}", listenerName, boundPort());
        } catch (IOException exception) {
            stop();
            throw new IllegalStateException("Cannot start " + listenerName + " listener", exception);
        }
    }

    private void acceptLoop() {
        while (running.get()) {
            try {
                Socket client = serverSocket.accept();
                if (!connectionPermits.tryAcquire()) {
                    client.close();
                    continue;
                }
                workers.submit(() -> handleIsolated(client));
            } catch (SocketException exception) {
                if (running.get()) {
                    log.warn("Listener socket failed name={}", listenerName, exception);
                }
            } catch (IOException exception) {
                log.warn("Listener accept failed name={}", listenerName, exception);
            }
        }
    }

    private void handleIsolated(Socket client) {
        try (client) {
            client.setSoTimeout(Math.toIntExact(properties.operationTimeout().toMillis()));
            handle(client);
        } catch (Exception exception) {
            onConnectionFailure(exception);
        } finally {
            connectionPermits.release();
        }
    }

    protected abstract void handle(Socket socket) throws Exception;

    protected void onConnectionFailure(Exception exception) {
        log.debug("Client connection ended name={} type={}",
                listenerName, exception.getClass().getSimpleName());
    }

    protected NetworkProperties properties() {
        return properties;
    }

    public int boundPort() {
        ServerSocket socket = serverSocket;
        return socket == null ? -1 : socket.getLocalPort();
    }

    @Override
    public synchronized void stop() {
        if (!running.getAndSet(false)) {
            return;
        }
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException exception) {
                log.debug("Listener close failed name={}", listenerName, exception);
            }
        }
        if (workers != null) {
            workers.close();
        }
        log.info("Network listener stopped name={}", listenerName);
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE - 100;
    }
}
