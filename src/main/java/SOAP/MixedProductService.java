package SOAP;

import MIXED.Product;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.jws.soap.SOAPBinding;

@WebService(name = "MixedProductService", targetNamespace = MixedProductService.NAMESPACE)
@SOAPBinding(parameterStyle = SOAPBinding.ParameterStyle.WRAPPED)
public interface MixedProductService {
    String NAMESPACE = "http://soap.npoj.ptit.edu.vn/mixed/";

    @WebMethod
    @WebResult(name = "product")
    Product getProduct(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode
    );

    @WebMethod
    @WebResult(name = "status")
    String order(@WebParam(name = "product") Product product);
}
