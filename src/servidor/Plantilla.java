package servidor;

/*
 * Reparto de los encargados entre las tres zonas de trabajo: reposición, cajas
 * tradicionales y cajas de autopago. Es un monitor (métodos synchronized): la consulta
 * de cuántos hay en cada zona y el cambio de zona se hacen de forma atómica, para que
 * dos encargados que deciden a la vez no rompan las reglas (por ejemplo, que se vayan
 * los dos a la misma caja cuando sólo hacía falta uno).
 */
public class Plantilla
{
    public static final int REPONER = 0;
    public static final int TRADICIONAL = 1;
    public static final int AUTOPAGO = 2;

    public static final int MINIMO = 2;                 // mínimo de encargados en cada zona
    public static final int TRADICIONAL_SIN_STOCK = 7;  // reparto cuando el almacén se vacía (7 + 3)

    private int numReposicion = 0;
    private int numTradicional = 0;
    private int numAutopago = 0;
    private ListaThreads encTradicional;
    private ListaThreads encAutopago;
    private ListaThreads reponiendo;
    private Log log;

    public Plantilla(Log log, ListaThreads encTradicional, ListaThreads encAutopago, ListaThreads reponiendo)
    {
        this.log = log;
        this.encTradicional = encTradicional;
        this.encAutopago = encAutopago;
        this.reponiendo = reponiendo;
    }

    // Al empezar la jornada todos los encargados reponen
    public synchronized void incorporar(Encargado e)
    {
        numReposicion++;
        reponiendo.meter(e);
    }

    /*
     * El encargado comprueba el estado del supermercado y decide su tarea:
     * - Desde reposición: si faltan cajeros en las tradicionales (Tabla 2) va allí; si no,
     *   comprueba las de autopago (2 encargados con 10 o menos clientes, 3 con más); si no,
     *   sigue reponiendo. Siempre quedan al menos 2 reponiendo.
     * - Desde una caja: si ya no hace falta según las tablas (y hay más del mínimo), vuelve a reponer.
     * - Si el almacén está vacío, todos van a las cajas: 7 en tradicionales y 3 en autopago.
     */
    public synchronized int reevaluar(Encargado e, int actual, int colaTradicional, int colaAutopago, boolean almacenVacio)
    {
        int nueva = actual;
        if (almacenVacio)
        {
            if (actual == REPONER)
            {
                if (numTradicional < TRADICIONAL_SIN_STOCK)
                {
                    nueva = TRADICIONAL;
                }
                else
                {
                    nueva = AUTOPAGO;
                }
            }
        }
        else if (actual == REPONER)
        {
            if (numReposicion > MINIMO)
            {
                if (numTradicional < cajerosNecesarios(colaTradicional))
                {
                    nueva = TRADICIONAL;
                }
                else if (numAutopago < encargadosAutopagoNecesarios(colaAutopago))
                {
                    nueva = AUTOPAGO;
                }
            }
        }
        else if (actual == TRADICIONAL)
        {
            if (numTradicional > MINIMO && numTradicional > cajerosNecesarios(colaTradicional))
            {
                nueva = REPONER;
            }
        }
        else if (actual == AUTOPAGO)
        {
            if (numAutopago > MINIMO && numAutopago > encargadosAutopagoNecesarios(colaAutopago))
            {
                nueva = REPONER;
            }
        }
        if (nueva != actual)
        {
            quitar(e, actual);
            poner(e, nueva);
            log.escribir("Encargado " + e.getName() + " pasa de " + nombreTarea(actual) + " a " + nombreTarea(nueva)
                    + " (cola tradicional: " + colaTradicional + ", cola autopago: " + colaAutopago
                    + (almacenVacio ? ", ALMACÉN VACÍO" : "") + "). Reparto: " + numReposicion + " reponiendo, "
                    + numTradicional + " en tradicionales, " + numAutopago + " en autopago");
        }
        return nueva;
    }

    public synchronized void terminar(Encargado e, int actual)
    {
        quitar(e, actual);
    }

    // Tabla 2: número de cajeros en las cajas tradicionales según los clientes en la cola
    public static int cajerosNecesarios(int clientesEnCola)
    {
        if (clientesEnCola < 5)
        {
            return 2;
        }
        else if (clientesEnCola <= 10)
        {
            return 3;
        }
        else if (clientesEnCola <= 15)
        {
            return 4;
        }
        else
        {
            return 5;
        }
    }

    public static int encargadosAutopagoNecesarios(int clientesEnCola)
    {
        if (clientesEnCola <= 10)
        {
            return 2;
        }
        else
        {
            return 3;
        }
    }

    public static String nombreTarea(int tarea)
    {
        if (tarea == TRADICIONAL)
        {
            return "cajas tradicionales";
        }
        else if (tarea == AUTOPAGO)
        {
            return "cajas de autopago";
        }
        else
        {
            return "reposición";
        }
    }

    private void quitar(Encargado e, int tarea)
    {
        if (tarea == TRADICIONAL)
        {
            numTradicional--;
            encTradicional.sacar(e);
        }
        else if (tarea == AUTOPAGO)
        {
            numAutopago--;
            encAutopago.sacar(e);
        }
        else
        {
            numReposicion--;
            reponiendo.sacar(e);
        }
    }

    private void poner(Encargado e, int tarea)
    {
        if (tarea == TRADICIONAL)
        {
            numTradicional++;
            encTradicional.meter(e);
        }
        else if (tarea == AUTOPAGO)
        {
            numAutopago++;
            encAutopago.meter(e);
        }
        else
        {
            numReposicion++;
            reponiendo.meter(e);
        }
    }

    public synchronized int getNumReposicion()
    {
        return numReposicion;
    }

    public synchronized int getNumTradicional()
    {
        return numTradicional;
    }

    public synchronized int getNumAutopago()
    {
        return numAutopago;
    }

    public ListaThreads getEncTradicional()
    {
        return encTradicional;
    }

    public ListaThreads getEncAutopago()
    {
        return encAutopago;
    }

    public ListaThreads getReponiendo()
    {
        return reponiendo;
    }
}
