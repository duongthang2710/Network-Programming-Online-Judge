package vn.edu.ptit.npoj.transport.rmi;

import java.rmi.RemoteException;
import MIXED.Product;
import RMI.MixedProductService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;

@Component
public class MixedRmiServiceAdapter implements MixedProductService {
    private final MixedWorkflowCoordinator coordinator;
    public MixedRmiServiceAdapter(MixedWorkflowCoordinator coordinator) { this.coordinator = coordinator; }
    public Product getProduct(String studentCode, String qCode) throws RemoteException {
        try { return coordinator.start(studentCode, qCode); }
        catch (RuntimeException exception) { throw new RemoteException("Cannot start mixed workflow", exception); }
    }
    public void order(Product product) throws RemoteException {
        try { coordinator.order(product); }
        catch (RuntimeException exception) { throw new RemoteException("Cannot finish mixed workflow", exception); }
    }
}
