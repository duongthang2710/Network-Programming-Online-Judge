package SOAP;

import java.util.List;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.jws.soap.SOAPBinding;

@WebService(name = "DataService", targetNamespace = DataService.NAMESPACE)
@SOAPBinding(parameterStyle = SOAPBinding.ParameterStyle.WRAPPED)
public interface DataService {
    String NAMESPACE = "http://soap.npoj.ptit.edu.vn/";

    @WebMethod
    @WebResult(name = "data")
    List<Integer> getData(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode
    );

    @WebMethod
    @WebResult(name = "data")
    double getDataDouble(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode
    );

    @WebMethod
    @WebResult(name = "status")
    String submitDataInt(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode,
            @WebParam(name = "sum") int sum
    );

    @WebMethod
    @WebResult(name = "status")
    String submitDataString(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode,
            @WebParam(name = "data") String data
    );

    @WebMethod
    @WebResult(name = "status")
    String submitDataStringArray(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode,
            @WebParam(name = "data") List<String> data
    );

    @WebMethod
    @WebResult(name = "status")
    String submitDataIntArray(
            @WebParam(name = "studentCode") String studentCode,
            @WebParam(name = "qCode") String qCode,
            @WebParam(name = "data") List<Integer> data
    );
}
