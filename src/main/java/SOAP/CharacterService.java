package SOAP;

import java.util.List;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.jws.soap.SOAPBinding;

@WebService(name = "CharacterService", targetNamespace = CharacterService.NAMESPACE)
@SOAPBinding(parameterStyle = SOAPBinding.ParameterStyle.WRAPPED)
public interface CharacterService {
    String NAMESPACE = "http://soap.npoj.ptit.edu.vn/character/";

    @WebMethod @WebResult(name = "data")
    String requestString(@WebParam(name = "studentCode") String studentCode,
                         @WebParam(name = "qCode") String qCode);

    @WebMethod @WebResult(name = "data")
    List<String> requestStringArray(@WebParam(name = "studentCode") String studentCode,
                                    @WebParam(name = "qCode") String qCode);

    @WebMethod @WebResult(name = "data")
    List<Integer> requestCharacter(@WebParam(name = "studentCode") String studentCode,
                                   @WebParam(name = "qCode") String qCode);

    @WebMethod @WebResult(name = "status")
    String submitString(@WebParam(name = "studentCode") String studentCode,
                        @WebParam(name = "qCode") String qCode,
                        @WebParam(name = "data") String data);

    @WebMethod @WebResult(name = "status")
    String submitStringArray(@WebParam(name = "studentCode") String studentCode,
                             @WebParam(name = "qCode") String qCode,
                             @WebParam(name = "data") List<String> data);

    @WebMethod @WebResult(name = "status")
    String submitCharacterCharArray(@WebParam(name = "studentCode") String studentCode,
                                    @WebParam(name = "qCode") String qCode,
                                    @WebParam(name = "data") List<Integer> data);
}
