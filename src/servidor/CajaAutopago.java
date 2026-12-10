package servidor;

import java.util.LinkedList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/*
 * Cajas de autopago: una única cola (FIFO) y 10 máquinas que atienden a la vez.
 * Tras cada pago hay un 33% de probabilidad de que la máquina se bloquee; no vuelve a
 * funcionar hasta que un encargado la desbloquea (2,5 s).
 * Se usa un cerrojo con dos Condition:
 * - turno: los clientes esperan a ser el primero de la cola y a que haya una máquina libre.
 * - averia: los encargados esperan a que alguna máquina se bloquee.
 */
public class CajaAutopago
{
    public static final int NUM_MAQUINAS = 10;
    public static final int TIEMPO_PAGO = 1500;
    public static final int TIEMPO_DESBLOQUEO = 2500;
    public static final double PROB_BLOQUEO = 0.33;

    private boolean[] ocupada = new boolean[NUM_MAQUINAS];
    private boolean[] bloqueada = new boolean[NUM_MAQUINAS];
    private boolean[] enReparacion = new boolean[NUM_MAQUINAS];
    private LinkedList<Cliente> cola = new LinkedList<Cliente>();
    private Lock cerrojo = new ReentrantLock();
    private Condition turno = cerrojo.newCondition();
    private Condition averia = cerrojo.newCondition();
    private ListaThreads clientes;   // clientes en la zona de autopago (en la cola o pagando)
    private CajaFuerte cajaFuerte;
    private Log log;

    public CajaAutopago(Log log, CajaFuerte cajaFuerte, ListaThreads clientes)
    {
        this.log = log;
        this.cajaFuerte = cajaFuerte;
        this.clientes = clientes;
    }

    // Lo ejecuta el CLIENTE
    public void pagar(Cliente c)
    {
        clientes.meter(c);
        int maquina = -1;
        cerrojo.lock();
        try
        {
            cola.addLast(c);
            // Espera a ser el primero de la cola y a que haya una máquina libre y sin bloquear
            while (cola.getFirst() != c || (maquina = buscarMaquinaLibre()) < 0)
            {
                try
                {
                    turno.await();
                } catch (InterruptedException e) { }
            }
            cola.removeFirst();
            ocupada[maquina] = true;
            turno.signalAll();   // el siguiente de la cola puede comprobar si hay otra máquina libre
        }
        finally
        {
            cerrojo.unlock();
        }
        log.escribir("Cliente " + c.getName() + " escanea sus productos en la máquina de autopago " + (maquina + 1));
        Utilidades.dormir(TIEMPO_PAGO);   // escaneo y pago
        double importe = c.calcularImporte();
        cajaFuerte.ingresarVenta(importe);
        boolean seBloquea = Math.random() < PROB_BLOQUEO;
        cerrojo.lock();
        try
        {
            c.setImporteCompra(importe);
            c.setPagado(true);
            ocupada[maquina] = false;
            if (seBloquea)
            {
                bloqueada[maquina] = true;
                averia.signalAll();
            }
            else
            {
                turno.signalAll();
            }
        }
        finally
        {
            cerrojo.unlock();
        }
        if (seBloquea)
        {
            log.escribir("La máquina de autopago " + (maquina + 1) + " se bloquea tras el pago del cliente " + c.getName()
                    + ". Queda fuera de servicio hasta que un encargado la desbloquee");
        }
        clientes.sacar(c);
    }

    // Lo ejecuta el ENCARGADO: vigila las máquinas y desbloquea una si hace falta. Devuelve true si ha desbloqueado alguna
    public boolean vigilar(Encargado e)
    {
        int maquina = -1;
        cerrojo.lock();
        try
        {
            maquina = buscarMaquinaBloqueada();
            if (maquina < 0)
            {
                try
                {
                    averia.await(500, TimeUnit.MILLISECONDS);
                } catch (InterruptedException ie) { }
                maquina = buscarMaquinaBloqueada();
            }
            if (maquina >= 0)
            {
                enReparacion[maquina] = true;   // para que no acudan dos encargados a la misma máquina
            }
        }
        finally
        {
            cerrojo.unlock();
        }
        if (maquina < 0)
        {
            return false;
        }
        log.escribir("Encargado " + e.getName() + " acude a desbloquear la máquina de autopago " + (maquina + 1));
        Utilidades.dormir(TIEMPO_DESBLOQUEO);
        cerrojo.lock();
        try
        {
            bloqueada[maquina] = false;
            enReparacion[maquina] = false;
            turno.signalAll();
        }
        finally
        {
            cerrojo.unlock();
        }
        log.escribir("Encargado " + e.getName() + " ha desbloqueado la máquina de autopago " + (maquina + 1));
        return true;
    }

    // Métodos privados: se llaman siempre con el cerrojo cogido
    private int buscarMaquinaLibre()
    {
        for (int i = 0; i < NUM_MAQUINAS; i++)
        {
            if (!ocupada[i] && !bloqueada[i])
            {
                return i;
            }
        }
        return -1;
    }

    private int buscarMaquinaBloqueada()
    {
        for (int i = 0; i < NUM_MAQUINAS; i++)
        {
            if (bloqueada[i] && !enReparacion[i])
            {
                return i;
            }
        }
        return -1;
    }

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
