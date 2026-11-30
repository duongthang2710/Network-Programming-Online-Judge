package vn.edu.ptit.npoj.transport.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ObjectStreamClass;
import java.rmi.Remote;

import RMI.ByteService;
import TCP.Product;
import UDP.Employee;
import org.junit.jupiter.api.Test;

class PublicContractTest {
    @Test
    void preservesPublishedSerializationAndRemoteSignatures() throws Exception {
        assertThat(ObjectStreamClass.lookup(Product.class).getSerialVersionUID()).isEqualTo(20231107L);
        assertThat(ObjectStreamClass.lookup(Employee.class).getSerialVersionUID()).isEqualTo(20261107L);
        assertThat(Remote.class).isAssignableFrom(ByteService.class);
        assertThat(ByteService.class.getMethod("requestData", String.class, String.class).getReturnType())
                .isEqualTo(byte[].class);
        assertThat(ByteService.class.getMethod("submitData", String.class, String.class, byte[].class).getReturnType())
                .isEqualTo(void.class);
    }
}
