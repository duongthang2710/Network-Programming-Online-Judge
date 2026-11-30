package vn.edu.ptit.npoj.transport.soap;

import MIXED.Product;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;

@Component
public class MixedSoapServiceAdapter {
    private final MixedWorkflowCoordinator coordinator;
    public MixedSoapServiceAdapter(MixedWorkflowCoordinator coordinator) { this.coordinator = coordinator; }
    public Product getProduct(String studentCode, String qCode) { return coordinator.start(studentCode, qCode); }
    public String order(Product product) { coordinator.order(product); return "SUBMITTED"; }
}
