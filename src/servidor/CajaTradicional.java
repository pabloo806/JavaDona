package servidor;

import java.util.LinkedList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/*
 * Cajas tradicionales: una única cola (FIFO) y los clientes son llamados de uno en uno
 * a medida que los encargados (cajeros) quedan libres. Es un problema de tipo
 * productor-consumidor resuelto con un cerrojo y dos Condition:
 * - hayClientes: los cajeros esperan en él cuando la cola está vacía.
 * - pagado: los clientes esperan en él hasta que un cajero les ha cobrado.
 * El cajero espera como máximo 500 ms para poder volver a comprobar el estado de las colas
 * y el horario aunque no lleguen clientes.
 */
public class CajaTradicional
{
    public static final int TIEMPO_COBRO = 500;

    private LinkedList<Cliente> cola = new LinkedList<Cliente>();
    private Lock cerrojo = new ReentrantLock();
    private Condition hayClientes = cerrojo.newCondition();
    private Condition pagado = cerrojo.newCondition();
    private ListaThreads clientes;   // clientes en la caja (en la cola o pagando)
    private CajaFuerte cajaFuerte;
    private Log log;

    public CajaTradicional(Log log, CajaFuerte cajaFuerte, ListaThreads clientes)
    {
        this.log = log;
        this.cajaFuerte = cajaFuerte;
        this.clientes = clientes;
    }

    // Lo ejecuta el CLIENTE: se pone en la cola y espera a que le cobren
    public void pagar(Cliente c)
    {
        clientes.meter(c);
        cerrojo.lock();
        try
        {
            cola.addLast(c);
            hayClientes.signal();
            while (!c.isPagado())
            {
                try
                {
                    pagado.await();
                } catch (InterruptedException e) { }
            }
        }
        finally
        {
            cerrojo.unlock();
        }
        clientes.sacar(c);
    }

    // Lo ejecuta el ENCARGADO: atiende al primer cliente de la cola. Devuelve true si ha cobrado a alguno
    public boolean atender(Encargado e)
    {
        Cliente c = null;
        cerrojo.lock();
        try
        {
            if (cola.isEmpty())
            {
                try
                {
                    hayClientes.await(500, TimeUnit.MILLISECONDS);
                } catch (InterruptedException ie) { }
            }
            if (!cola.isEmpty())
            {
                c = cola.removeFirst();
            }
        }
        finally
        {
            cerrojo.unlock();
        }
        if (c == null)
        {
            return false;
        }
        log.escribir("Encargado " + e.getName() + " llama al cliente " + c.getName() + " a su caja tradicional");
        Utilidades.dormir(TIEMPO_COBRO);   // escaneo de los productos y pago
        double importe = c.calcularImporte();
        cajaFuerte.ingresarVenta(importe);
        cerrojo.lock();
        try
        {
            c.setImporteCompra(importe);
            c.setPagado(true);
            pagado.signalAll();
        }
        finally
        {
            cerrojo.unlock();
        }
        log.escribir("Encargado " + e.getName() + " cobra " + Utilidades.euros(importe) + " al cliente " + c.getName()
                + " en caja tradicional");
        return true;
    }

    // Clientes esperando en la cola (sin contar a los que ya están pagando)
    public int getClientesEnCola()
    {
        cerrojo.lock();
        try
        {
            return cola.size();
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public ListaThreads getClientes()
    {
        return clientes;
    }
}
