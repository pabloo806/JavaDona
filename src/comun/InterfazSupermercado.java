package comun;

import java.rmi.Remote;
import java.rmi.RemoteException;

/*
 * Interfaz común del objeto distribuido (la comparten el servidor y el cliente),
 * con las operaciones que ofrece el módulo de acceso remoto.
 */
public interface InterfazSupermercado extends Remote
{
    // Detiene o reanuda la simulación. Devuelve true si queda pausada
    boolean pausarReanudar() throws RemoteException;

    boolean estaPausado() throws RemoteException;

    int getClientesEsperandoTienda() throws RemoteException;

    int getClientesComprando() throws RemoteException;

    int getClientesCajaTradicional() throws RemoteException;

    int getClientesCajaAutopago() throws RemoteException;

    int getCochesAparcados() throws RemoteException;

    int getCochesEsperando() throws RemoteException;

    int getEncargadosAlmacen() throws RemoteException;

    int getEncargadosReponiendo() throws RemoteException;

    int getEncargadosCajaTradicional() throws RemoteException;

    int getEncargadosCajaAutopago() throws RemoteException;

    int getUnidadesEstanterias() throws RemoteException;

    int getUnidadesAlmacen() throws RemoteException;

    double getRecaudacion() throws RemoteException;
}
