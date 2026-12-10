package servidor;

import java.util.ArrayList;

/*
 * Hilo que crea los 10 encargados al inicio del programa. Se ejecuta a la vez que el
 * GeneradorClientes, de forma que no hay que esperar a que se creen los encargados
 * para empezar a crear clientes.
 */
public class GeneradorEncargados extends Thread
{
    public static final int NUM_ENCARGADOS = 10;

    private Supermercado s;
    private ArrayList<Encargado> encargados = new ArrayList<Encargado>();

    public GeneradorEncargados(Supermercado s)
    {
        this.s = s;
    }

    public void run()
    {
        for (int i = 0; i < NUM_ENCARGADOS; i++)
        {
            Encargado e = new Encargado(i, s);
            encargados.add(e);
            s.getLog().escribir("Encargado " + e.getName() + " es creado");
            e.start();
        }
    }

    // Espera a que terminen todos los encargados (hay que llamarlo después de join() sobre este hilo)
    public void esperarEncargados()
    {
        for (int i = 0; i < encargados.size(); i++)
        {
            try
            {
                encargados.get(i).join();
            } catch (InterruptedException ie) { }
        }
    }
}
