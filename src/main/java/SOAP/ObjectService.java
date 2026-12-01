package SOAP;

import java.util.List;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.jws.soap.SOAPBinding;

@WebService(name = "ObjectService", targetNamespace = ObjectService.NAMESPACE)
@SOAPBinding(parameterStyle = SOAPBinding.ParameterStyle.WRAPPED)
public interface ObjectService {
    String NAMESPACE = "http://soap.npoj.ptit.edu.vn/object/";

    @WebMethod @WebResult(name = "data")
    ProductY requestProductY(@WebParam(name = "studentCode") String studentCode,
                             @WebParam(name = "qCode") String qCode);

    @WebMethod @WebResult(name = "status")
    String submitProductY(@WebParam(name = "studentCode") String studentCode,
                          @WebParam(name = "qCode") String qCode,
                          @WebParam(name = "data") ProductY data);

    @WebMethod @WebResult(name = "data")
    List<Customer> requestListCustomer(@WebParam(name = "studentCode") String studentCode,
                                       @WebParam(name = "qCode") String qCode);

    @WebMethod @WebResult(name = "status")
    String submitListCustomer(@WebParam(name = "studentCode") String studentCode,
                              @WebParam(name = "qCode") String qCode,
                              @WebParam(name = "data") List<Customer> data);
}
