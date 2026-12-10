package servidor;

import java.util.concurrent.Semaphore;

/*
 * Control de acceso a la tienda. El aforo (150 clientes) se controla con un semáforo
 * justo (fair), de modo que los clientes que esperan en la puerta entran respetando
 * el orden de llegada (igual que la Exposición de la sesión de Semáforos y Monitores).
 * El contador de clientes dentro se protege con el monitor de la propia Tienda, y se usa
 * para que los encargados sepan cuándo pueden terminar su jornada.
 */
public class Tienda
{
    public static final int AFORO = 150;

    private Semaphore aforo = new Semaphore(AFORO, true);
    private int clientesDentro = 0;
    private ListaThreads colaEntrada;   // esperando en la puerta
    private ListaThreads dentro;        // dentro de la tienda (comprando o en caja)
    private ListaThreads comprando;     // buscando productos de su lista
    private Horario horario;
    private Log log;

    public Tienda(Horario horario, Log log, ListaThreads colaEntrada, ListaThreads dentro, ListaThreads comprando)
    {
        this.horario = horario;
        this.log = log;
        this.colaEntrada = colaEntrada;
        this.dentro = dentro;
        this.comprando = comprando;
    }

    // Devuelve true si el cliente consigue entrar
    public boolean entrar(Cliente c)
    {
        if (horario.antesDeApertura())
        {
            log.escribir("Cliente " + c.getName() + " llega a la tienda, pero todavía no ha abierto. Se marcha");
            return false;
        }
        if (horario.estaCerrada())
        {
            log.escribir("Cliente " + c.getName() + " llega a la tienda, pero ya ha cerrado. Se marcha");
            return false;
        }
        colaEntrada.meter(c);
        log.escribir("Cliente " + c.getName() + " llega a la entrada de la tienda y espera su turno para entrar");
        try
        {
            aforo.acquire();
        } catch (InterruptedException e)
        {
            // Interrumpido mientras esperaba: no tiene permiso, así que no se hace release()
            colaEntrada.sacar(c);
            Thread.currentThread().interrupt();   // restaura el flag de interrupción
            return false;
        }
        colaEntrada.sacar(c);

        boolean puedeEntrar;
        synchronized (this)
        {
            // La comprobación del horario y el incremento se hacen juntos (de forma atómica)
            // para que ningún encargado se marche justo cuando entra un cliente
            puedeEntrar = !horario.estaCerrada();
            if (puedeEntrar)
            {
                clientesDentro++;
            }
        }
        if (!puedeEntrar)
        {
            aforo.release();
            log.escribir("Cliente " + c.getName() + " podía entrar, pero la tienda ha cerrado mientras esperaba. Abandona la tienda");
            return false;
        }
        dentro.meter(c);
        log.escribir("Cliente " + c.getName() + " entra en la tienda (clientes dentro: " + getClientesDentro() + ")");
        return true;
    }

    public void salir(Cliente c)
    {
        dentro.sacar(c);
        synchronized (this)
        {
            clientesDentro--;
        }
        aforo.release();
        log.escribir("Cliente " + c.getName() + " sale de la tienda y libera un hueco del aforo");
    }

    public synchronized int getClientesDentro()
    {
        return clientesDentro;
    }

    // Los encargados terminan cuando la jornada ha acabado y no queda ningún cliente dentro
    public synchronized boolean puedenTerminarEncargados()
    {
        return horario.estaCerrada() && clientesDentro == 0;
    }

    public ListaThreads getColaEntrada()
    {
        return colaEntrada;
    }

    public ListaThreads getDentro()
    {
        return dentro;
    }

    public ListaThreads getComprando()
    {
        return comprando;
    }
}
