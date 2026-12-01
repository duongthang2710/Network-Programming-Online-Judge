package vn.edu.ptit.npoj.transport.grpc;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicBoolean;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.config.GrpcProperties;

@Component
public class GrpcServerLifecycle implements SmartLifecycle {
    private final GrpcProperties properties;
    private final GrpcJudgeService genericService;
    private final GrpcTypedJudgeService typedService;
    private final AtomicBoolean running = new AtomicBoolean();
    private Server server;

    public GrpcServerLifecycle(GrpcProperties properties, GrpcJudgeService genericService,
                               GrpcTypedJudgeService typedService) {
        this.properties = properties;
        this.genericService = genericService;
        this.typedService = typedService;
    }

    @Override
    public synchronized void start() {
        if (!properties.enabled() || running.get()) return;
        try {
            server = NettyServerBuilder.forAddress(new InetSocketAddress(properties.bindAddress(), properties.port()))
                    .maxInboundMessageSize(properties.maxInboundBytes())
                    .addService(genericService).addService(typedService).build().start();
            running.set(true);
        } catch (java.io.IOException exception) {
            stop();
            throw new IllegalStateException("Cannot start gRPC server", exception);
        }
    }

    @Override
    public synchronized void stop() {
        if (server != null) server.shutdownNow();
        server = null;
        running.set(false);
    }

    public int boundPort() { return server == null ? -1 : server.getPort(); }
    @Override public boolean isRunning() { return running.get(); }
    @Override public int getPhase() { return Integer.MAX_VALUE - 80; }
}
