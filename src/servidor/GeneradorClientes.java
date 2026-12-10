package servidor;

import java.util.ArrayList;

/*
 * Hilo que genera clientes de forma escalonada (cada 500-900 ms) hasta que cierra la tienda.
 * Al terminar, espera a que acaben todos los clientes y todos los encargados y escribe en
 * el log la recaudación total del supermercado.
 */
public class GeneradorClientes extends Thread
{
    private Supermercado s;
    private GeneradorEncargados generadorEncargados;
    private ArrayList<Cliente> clientes = new ArrayList<Cliente>();

    public GeneradorClientes(Supermercado s, GeneradorEncargados generadorEncargados)
    {
        this.s = s;
        this.generadorEncargados = generadorEncargados;
    }

    public void run()
    {
        Log log = s.getLog();
        int n = 0;
        while (!s.getHorario().estaCerrada())
        {
            s.getPaso().mirar();
            n++;
            Cliente c = new Cliente(n, s);
            clientes.add(c);
            log.escribir("Cliente " + c.getName() + " es creado. " + c.getDescripcion());
            c.start();
            Utilidades.dormir(500, 900);
        }
        log.escribir("La tienda ha cerrado: no se generan más clientes (clientes creados: " + n + ")");

        // Espera a que terminen todos los hilos
        for (int i = 0; i < clientes.size(); i++)
        {
            try
            {
                clientes.get(i).join();
            } catch (InterruptedException ie) { }
        }
        try
        {
            generadorEncargados.join();
        } catch (InterruptedException ie) { }
        generadorEncargados.esperarEncargados();

        CajaFuerte cf = s.getCajaFuerte();
        log.escribir("FIN DE LA SIMULACIÓN. Clientes creados: " + n + ". Recaudación por ventas: " + Utilidades.euros(cf.getVentas())
                + ". Recaudación del aparcamiento: " + Utilidades.euros(cf.getAparcamiento()));
        log.escribir("RECAUDACIÓN TOTAL DE LA TIENDA: " + Utilidades.euros(cf.getRecaudacion()));
        log.cerrar();
    }
}
