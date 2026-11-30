package vn.edu.ptit.npoj.transport.soap;

import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.cxf.Bus;
import org.apache.cxf.BusFactory;
import org.apache.cxf.endpoint.Server;
import org.apache.cxf.jaxws.JaxWsServerFactoryBean;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;

@Component
public class SoapServerLifecycle implements SmartLifecycle {
    private final RemoteProtocolProperties remoteProperties;
    private final NetworkProperties networkProperties;
    private final SoapDataServiceAdapter service;
    private final AtomicBoolean running = new AtomicBoolean();
    private Bus bus;
    private Server server;

    public SoapServerLifecycle(RemoteProtocolProperties remoteProperties,
                               NetworkProperties networkProperties,
                               SoapDataServiceAdapter service) {
        this.remoteProperties = remoteProperties;
        this.networkProperties = networkProperties;
        this.service = service;
    }

    @Override
    public synchronized void start() {
        if (!remoteProperties.enabled() || running.get()) return;
        try {
            bus = BusFactory.newInstance().createBus();
            var factory = new JaxWsServerFactoryBean();
            factory.setBus(bus);
            factory.setServiceClass(SOAP.DataService.class);
            factory.setServiceBean(service);
            factory.setAddress("http://" + networkProperties.bindAddress() + ":"
                    + remoteProperties.soapPort() + "/DataService");
            server = factory.create();
            running.set(true);
        } catch (RuntimeException exception) {
            stop();
            throw new IllegalStateException("Cannot start SOAP server", exception);
        }
    }

    @Override
    public synchronized void stop() {
        if (server != null) {
            server.stop();
            server.destroy();
        }
        if (bus != null) bus.shutdown(true);
        server = null;
        bus = null;
        running.set(false);
    }

    @Override public boolean isRunning() { return running.get(); }
    @Override public int getPhase() { return Integer.MAX_VALUE - 90; }
}
