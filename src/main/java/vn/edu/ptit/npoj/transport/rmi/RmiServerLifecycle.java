package vn.edu.ptit.npoj.transport.rmi;

import java.rmi.Remote;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.config.ApplicationProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;

@Component
public class RmiServerLifecycle implements SmartLifecycle {
    public static final String BYTE_SERVICE_NAME = "RMIByteService";
    public static final String PRODUCT_953_NAME = "product953";
    public static final String PRODUCT_954_NAME = "product954";
    private final RemoteProtocolProperties properties;
    private final ApplicationProperties applicationProperties;
    private final RmiByteServiceAdapter byteService;
    private final MixedRmiServiceAdapter mixedService;
    private final AtomicBoolean running = new AtomicBoolean();
    private Registry registry;
    private Remote stub;
    private Remote mixedStub;
    private String previousHostname;

    public RmiServerLifecycle(RemoteProtocolProperties properties,
                              ApplicationProperties applicationProperties,
                              RmiByteServiceAdapter byteService,
                              MixedRmiServiceAdapter mixedService) {
        this.properties = properties;
        this.applicationProperties = applicationProperties;
        this.byteService = byteService;
        this.mixedService = mixedService;
    }

    @Override
    public synchronized void start() {
        if (!properties.enabled() || running.get()) return;
        try {
            previousHostname = System.getProperty("java.rmi.server.hostname");
            System.setProperty("java.rmi.server.hostname", applicationProperties.publicHost());
            registry = LocateRegistry.createRegistry(properties.rmiRegistryPort());
            stub = UnicastRemoteObject.exportObject(byteService, properties.rmiObjectPort());
            mixedStub = UnicastRemoteObject.exportObject(mixedService, properties.rmiObjectPort());
            registry.rebind(BYTE_SERVICE_NAME, stub);
            registry.rebind(PRODUCT_953_NAME, mixedStub);
            registry.rebind(PRODUCT_954_NAME, mixedStub);
            running.set(true);
        } catch (Exception exception) {
            stop();
            throw new IllegalStateException("Cannot start RMI server", exception);
        }
    }

    @Override
    public synchronized void stop() {
        if (registry != null) {
            try { registry.unbind(BYTE_SERVICE_NAME); } catch (Exception ignored) { }
            try { registry.unbind(PRODUCT_953_NAME); } catch (Exception ignored) { }
            try { registry.unbind(PRODUCT_954_NAME); } catch (Exception ignored) { }
        }
        try { UnicastRemoteObject.unexportObject(byteService, true); } catch (Exception ignored) { }
        try { UnicastRemoteObject.unexportObject(mixedService, true); } catch (Exception ignored) { }
        if (registry != null) {
            try { UnicastRemoteObject.unexportObject(registry, true); } catch (Exception ignored) { }
        }
        registry = null;
        stub = null;
        mixedStub = null;
        if (previousHostname == null) System.clearProperty("java.rmi.server.hostname");
        else System.setProperty("java.rmi.server.hostname", previousHostname);
        previousHostname = null;
        running.set(false);
    }

    @Override public boolean isRunning() { return running.get(); }
    @Override public int getPhase() { return Integer.MAX_VALUE - 90; }
}
