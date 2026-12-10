package servidor;

import comun.InterfazSupermercado;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

/*
 * Implementación del objeto distribuido. Cada método consulta el estado actual de los
 * recursos compartidos del supermercado (que ya están protegidos por sus propios
 * cerrojos/monitores).
 */
public class ServidorRMI extends UnicastRemoteObject implements InterfazSupermercado
{
    private Supermercado s;

    public ServidorRMI(Supermercado s) throws RemoteException
    {
        this.s = s;
    }

    public boolean pausarReanudar() throws RemoteException
    {
        boolean pausado = s.getPaso().cambiar();
        s.getLog().escribir(pausado ? "Sistema PAUSADO desde el cliente remoto" : "Sistema REANUDADO desde el cliente remoto");
        return pausado;
    }

    public boolean estaPausado() throws RemoteException
    {
        return s.getPaso().isCerrado();
    }

    public int getClientesEsperandoTienda() throws RemoteException
    {
        return s.getTienda().getColaEntrada().cuantos();
    }

    public int getClientesComprando() throws RemoteException
    {
        return s.getTienda().getComprando().cuantos();
    }

    public int getClientesCajaTradicional() throws RemoteException
    {
        return s.getCajaTradicional().getClientes().cuantos();
    }

    public int getClientesCajaAutopago() throws RemoteException
    {
        return s.getCajaAutopago().getClientes().cuantos();
    }

    public int getCochesAparcados() throws RemoteException
    {
        return s.getAparcamiento().getAparcados().cuantos();
    }

    public int getCochesEsperando() throws RemoteException
    {
        return s.getAparcamiento().getColaEntrada().cuantos();
    }

    // Encargados dentro del almacén más los que esperan en su puerta
    public int getEncargadosAlmacen() throws RemoteException
    {
        return s.getAlmacen().getDentro().cuantos() + s.getAlmacen().getColaEntrada().cuantos();
    }

    public int getEncargadosReponiendo() throws RemoteException
    {
        return s.getPlantilla().getReponiendo().cuantos();
    }

    public int getEncargadosCajaTradicional() throws RemoteException
    {
        return s.getPlantilla().getEncTradicional().cuantos();
    }

    public int getEncargadosCajaAutopago() throws RemoteException
    {
        return s.getPlantilla().getEncAutopago().cuantos();
    }

    public int getUnidadesEstanterias() throws RemoteException
    {
        return s.getUnidadesEstanterias();
    }

    public int getUnidadesAlmacen() throws RemoteException
    {
        return s.getAlmacen().getTotalUnidades();
    }

    public double getRecaudacion() throws RemoteException
    {
        return s.getCajaFuerte().getRecaudacion();
    }
}
