package RMI;

import java.rmi.Remote;
import java.rmi.RemoteException;
import MIXED.Product;

public interface MixedProductService extends Remote {
    Product getProduct(String studentCode, String qCode) throws RemoteException;
    void order(Product product) throws RemoteException;
}
