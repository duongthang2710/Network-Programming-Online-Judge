package vn.edu.ptit.npoj.transport.udp;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import vn.edu.ptit.npoj.config.NetworkProperties;

public abstract class AbstractManagedUdpServer implements SmartLifecycle {

    private final Logger log = LoggerFactory.getLogger(getClass());
    private final AtomicBoolean running = new AtomicBoolean();
    private final NetworkProperties properties;
    private final int configuredPort;
    private final String listenerName;
    private final Semaphore packetPermits;

    private volatile DatagramSocket socket;
    private volatile ExecutorService workers;
    private volatile Thread receiveThread;

    protected AbstractManagedUdpServer(
            NetworkProperties properties,
            int configuredPort,
            String listenerName
    ) {
        this.properties = properties;
        this.configuredPort = configuredPort;
        this.listenerName = listenerName;
        this.packetPermits = new Semaphore(properties.maxConnections());
    }

    @Override
    public synchronized void start() {
        if (!properties.enabled() || running.get()) {
            return;
        }
        try {
            socket = new DatagramSocket(new InetSocketAddress(
                    properties.bindAddress(), configuredPort
            ));
            workers = Executors.newVirtualThreadPerTaskExecutor();
            running.set(true);
            receiveThread = Thread.ofPlatform()
                    .name("npoj-" + listenerName + "-receive")
                    .daemon(true)
                    .start(this::receiveLoop);
            log.info("Network listener started name={} port={}", listenerName, boundPort());
        } catch (SocketException exception) {
            stop();
            throw new IllegalStateException("Cannot start " + listenerName + " listener", exception);
        }
    }

    private void receiveLoop() {
        while (running.get()) {
            try {
                byte[] buffer = new byte[properties.maxInboundBytes() + 1];
                var packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                if (packet.getLength() > properties.maxInboundBytes()
                        || !packetPermits.tryAcquire()) {
                    continue;
                }
                byte[] payload = Arrays.copyOfRange(
                        packet.getData(), packet.getOffset(), packet.getOffset() + packet.getLength()
                );
                var remote = new InetSocketAddress(packet.getAddress(), packet.getPort());
                workers.submit(() -> handleIsolated(payload, remote));
            } catch (SocketException exception) {
                if (running.get()) {
                    log.warn("UDP listener socket failed name={}", listenerName, exception);
                }
            } catch (IOException exception) {
                log.warn("UDP receive failed name={}", listenerName, exception);
            }
        }
    }

    private void handleIsolated(byte[] payload, InetSocketAddress remote) {
        try {
            handle(payload, remote);
        } catch (Exception exception) {
            log.debug("UDP packet rejected name={} type={}",
                    listenerName, exception.getClass().getSimpleName());
        } finally {
            packetPermits.release();
        }
    }

    protected abstract void handle(byte[] payload, InetSocketAddress remote) throws Exception;

    protected void send(byte[] payload, InetSocketAddress remote) throws IOException {
        socket.send(new DatagramPacket(payload, payload.length, remote));
    }

    protected NetworkProperties properties() {
        return properties;
    }

    public int boundPort() {
        DatagramSocket current = socket;
        return current == null ? -1 : current.getLocalPort();
    }

    @Override
    public synchronized void stop() {
        if (!running.getAndSet(false)) {
            return;
        }
        if (socket != null) {
            socket.close();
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
