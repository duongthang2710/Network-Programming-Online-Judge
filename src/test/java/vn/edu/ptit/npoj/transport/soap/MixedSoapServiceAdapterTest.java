package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import MIXED.Product;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;

class MixedSoapServiceAdapterTest {
    @Test
    void delegatesSoapPrimaryAndOrderPhasesToPersistentCoordinator() {
        var coordinator = mock(MixedWorkflowCoordinator.class);
        var product = new Product(); product.setProfile("SOAP_UDP");
        when(coordinator.start("B21DCCN001", "Ab3dE7xY")).thenReturn(product);
        var adapter = new MixedSoapServiceAdapter(coordinator);
        assertThat(adapter.getProduct("B21DCCN001", "Ab3dE7xY").getProfile()).isEqualTo("SOAP_UDP");
        assertThat(adapter.order(product)).isEqualTo("SUBMITTED");
        verify(coordinator).order(product);
    }
}
