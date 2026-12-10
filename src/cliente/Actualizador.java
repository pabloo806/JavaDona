package cliente;

import comun.InterfazSupermercado;
import java.rmi.Naming;

/*
 * Hilo del cliente que, cada 500 ms, consulta el estado del supermercado al servidor
 * y actualiza la ventana. Si no hay conexión (servidor parado), lo vuelve a intentar.
 */
public class Actualizador extends Thread
{
    private VentanaCliente ventana;
    private String direccion;

    public Actualizador(VentanaCliente ventana, String direccion)
    {
        this.ventana = ventana;
        this.direccion = direccion;
        setDaemon(true);   // no impide que el programa termine al cerrar la ventana
    }

    public void run()
    {
        InterfazSupermercado obj = null;
        while (true)
        {
            try
            {
                if (obj == null)
                {
                    obj = (InterfazSupermercado) Naming.lookup("//" + direccion + "/Supermercado");   // localiza el objeto distribuido
                    ventana.setServidor(obj);
                    ventana.mostrarConexion("Conectado al servidor " + direccion + " (datos actualizados cada 500 ms)", true);
                }
                ventana.refrescar(obj);
            } catch (Exception e)
            {
                obj = null;
                ventana.setServidor(null);
                ventana.mostrarConexion("Sin conexión con el servidor " + direccion + ". Reintentando... (" + e.getClass().getSimpleName() + ")", false);
            }
            try
            {
                sleep(500);
            } catch (InterruptedException ie) { }
        }
    }
}
