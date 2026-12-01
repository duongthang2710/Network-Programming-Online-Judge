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
    public static final String DATA_SERVICE_NAME = "RMIDataService";
    public static final String CHARACTER_SERVICE_NAME = "RMICharacterService";
    public static final String OBJECT_SERVICE_NAME = "RMIObjectService";
    public static final String PRODUCT_953_NAME = "product953";
    public static final String PRODUCT_954_NAME = "product954";
    private final RemoteProtocolProperties properties;
    private final ApplicationProperties applicationProperties;
    private final RmiByteServiceAdapter byteService;
    private final RmiDataServiceAdapter dataService;
    private final RmiCharacterServiceAdapter characterService;
    private final RmiObjectServiceAdapter objectService;
    private final MixedRmiServiceAdapter mixedService;
    private final AtomicBoolean running = new AtomicBoolean();
    private Registry registry;
    private Remote byteStub;
    private Remote dataStub;
    private Remote characterStub;
    private Remote objectStub;
    private Remote mixedStub;
    private String previousHostname;

    public RmiServerLifecycle(RemoteProtocolProperties properties,
                              ApplicationProperties applicationProperties,
                              RmiByteServiceAdapter byteService,
                              RmiDataServiceAdapter dataService,
                              RmiCharacterServiceAdapter characterService,
                              RmiObjectServiceAdapter objectService,
                              MixedRmiServiceAdapter mixedService) {
        this.properties = properties;
        this.applicationProperties = applicationProperties;
        this.byteService = byteService;
        this.dataService = dataService;
        this.characterService = characterService;
        this.objectService = objectService;
        this.mixedService = mixedService;
    }

    @Override
    public synchronized void start() {
        if (!properties.enabled() || running.get()) return;
        try {
            previousHostname = System.getProperty("java.rmi.server.hostname");
            System.setProperty("java.rmi.server.hostname", applicationProperties.publicHost());
            registry = LocateRegistry.createRegistry(properties.rmiRegistryPort());
            byteStub = UnicastRemoteObject.exportObject(byteService, properties.rmiObjectPort());
            dataStub = UnicastRemoteObject.exportObject(dataService, properties.rmiObjectPort());
            characterStub = UnicastRemoteObject.exportObject(characterService, properties.rmiObjectPort());
            objectStub = UnicastRemoteObject.exportObject(objectService, properties.rmiObjectPort());
            mixedStub = UnicastRemoteObject.exportObject(mixedService, properties.rmiObjectPort());
            registry.rebind(BYTE_SERVICE_NAME, byteStub);
            registry.rebind(DATA_SERVICE_NAME, dataStub);
            registry.rebind(CHARACTER_SERVICE_NAME, characterStub);
            registry.rebind(OBJECT_SERVICE_NAME, objectStub);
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
            try { registry.unbind(DATA_SERVICE_NAME); } catch (Exception ignored) { }
            try { registry.unbind(CHARACTER_SERVICE_NAME); } catch (Exception ignored) { }
            try { registry.unbind(OBJECT_SERVICE_NAME); } catch (Exception ignored) { }
            try { registry.unbind(PRODUCT_953_NAME); } catch (Exception ignored) { }
            try { registry.unbind(PRODUCT_954_NAME); } catch (Exception ignored) { }
        }
        try { UnicastRemoteObject.unexportObject(byteService, true); } catch (Exception ignored) { }
        try { UnicastRemoteObject.unexportObject(dataService, true); } catch (Exception ignored) { }
        try { UnicastRemoteObject.unexportObject(characterService, true); } catch (Exception ignored) { }
        try { UnicastRemoteObject.unexportObject(objectService, true); } catch (Exception ignored) { }
        try { UnicastRemoteObject.unexportObject(mixedService, true); } catch (Exception ignored) { }
        if (registry != null) {
            try { UnicastRemoteObject.unexportObject(registry, true); } catch (Exception ignored) { }
        }
        registry = null;
        byteStub = null;
        dataStub = null;
        characterStub = null;
        objectStub = null;
        mixedStub = null;
        if (previousHostname == null) System.clearProperty("java.rmi.server.hostname");
        else System.setProperty("java.rmi.server.hostname", previousHostname);
        previousHostname = null;
        running.set(false);
    }

    @Override public boolean isRunning() { return running.get(); }
    @Override public int getPhase() { return Integer.MAX_VALUE - 90; }
}
