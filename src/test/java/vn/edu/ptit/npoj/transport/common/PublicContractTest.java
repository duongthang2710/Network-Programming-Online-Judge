package vn.edu.ptit.npoj.transport.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ObjectStreamClass;
import java.rmi.Remote;
import java.util.List;

import RMI.ByteService;
import RMI.CharacterService;
import RMI.DataService;
import RMI.ObjectService;
import SOAP.Customer;
import SOAP.ProductY;
import TCP.Product;
import TCP.Student;
import UDP.Employee;
import UDP.PricedProduct;
import org.junit.jupiter.api.Test;

class PublicContractTest {
    @Test
    void preservesPublishedSerializationAndRemoteSignatures() throws Exception {
        assertThat(ObjectStreamClass.lookup(Product.class).getSerialVersionUID()).isEqualTo(20231107L);
        assertThat(ObjectStreamClass.lookup(Employee.class).getSerialVersionUID()).isEqualTo(20261107L);
        assertThat(ObjectStreamClass.lookup(Student.class).getSerialVersionUID()).isEqualTo(20151107L);
        assertThat(ObjectStreamClass.lookup(PricedProduct.class).getSerialVersionUID()).isEqualTo(20260517L);
        assertThat(Remote.class).isAssignableFrom(ByteService.class);
        assertThat(ByteService.class.getMethod("requestData", String.class, String.class).getReturnType())
                .isEqualTo(byte[].class);
        assertThat(ByteService.class.getMethod("submitData", String.class, String.class, byte[].class).getReturnType())
                .isEqualTo(void.class);
        assertThat(Remote.class).isAssignableFrom(DataService.class);
        assertThat(Remote.class).isAssignableFrom(CharacterService.class);
        assertThat(Remote.class).isAssignableFrom(ObjectService.class);
        assertThat(SOAP.CharacterService.class.getMethod(
                "requestStringArray", String.class, String.class).getReturnType())
                .isEqualTo(List.class);
        assertThat(SOAP.ObjectService.class.getMethod(
                "submitProductY", String.class, String.class, ProductY.class).getReturnType())
                .isEqualTo(String.class);
        assertThat(SOAP.ObjectService.class.getMethod(
                "submitListCustomer", String.class, String.class, List.class).getReturnType())
                .isEqualTo(String.class);
        assertThat(Customer.class.getMethod("getCustomerId").getReturnType())
                .isEqualTo(String.class);
    }
}
