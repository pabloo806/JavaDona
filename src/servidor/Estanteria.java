package servidor;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/*
 * Estantería con 10 productos y capacidad para 20 unidades de cada uno.
 * Se protege con un cerrojo (Lock) y un Condition "hayProducto":
 * - Si un cliente no encuentra su producto, espera en el Condition como máximo 3 s
 *   (awaitNanos) por si lo reponen.
 * - Al reponer, el encargado avisa a todos los que esperan (signalAll).
 * La variable "ocupada" garantiza que dos encargados no repongan la misma estantería
 * a la vez.
 * Al empezar la simulación las estanterías están vacías: durante los 10 s antes de la
 * apertura, los encargados las llenan con los carros del almacén.
 */
public class Estanteria
{
    public static final int PRODUCTOS = 10;
    public static final int CAPACIDAD = 20;

    private int numero;   // 0..9 (se muestra como 1..10)
    private int[] unidades = new int[PRODUCTOS];
    private boolean ocupada = false;
    private Lock cerrojo = new ReentrantLock();
    private Condition hayProducto = cerrojo.newCondition();

    public Estanteria(int numero)
    {
        this.numero = numero;
    }

    public boolean hayUnidades(int posicion)
    {
        cerrojo.lock();
        try
        {
            return unidades[posicion] > 0;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    // El cliente coge una unidad. Si no hay, espera como máximo esperaMaxima ms a que la repongan
    public boolean cogerProducto(int posicion, long esperaMaxima)
    {
        cerrojo.lock();
        try
        {
            long nanos = TimeUnit.MILLISECONDS.toNanos(esperaMaxima);
            while (unidades[posicion] == 0 && nanos > 0)
            {
                try
                {
                    nanos = hayProducto.awaitNanos(nanos);
                } catch (InterruptedException e)
                {
                    nanos = 0;
                }
            }
            if (unidades[posicion] > 0)
            {
                unidades[posicion]--;
                return true;
            }
            return false;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    // Hay que reponer si falta algún producto del que todavía queden unidades en el carro
    public boolean necesitaReponer(Carro carro)
    {
        cerrojo.lock();
        try
        {
            for (int i = 0; i < PRODUCTOS; i++)
            {
                if (unidades[i] < CAPACIDAD && carro.getUnidades(i) > 0)
                {
                    return true;
                }
            }
            return false;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    // Un encargado intenta reservar la estantería para reponerla
    public boolean ocupar()
    {
        cerrojo.lock();
        try
        {
            if (ocupada)
            {
                return false;
            }
            ocupada = true;
            return true;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public void liberar()
    {
        cerrojo.lock();
        try
        {
            ocupada = false;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    // Completa la estantería con las unidades del carro. Devuelve el desglose de cantidades
    public String reponer(Carro carro)
    {
        cerrojo.lock();
        try
        {
            String desglose = "";
            for (int i = 0; i < PRODUCTOS; i++)
            {
                int falta = CAPACIDAD - unidades[i];
                if (falta > 0)
                {
                    unidades[i] = unidades[i] + carro.sacar(i, falta);
                }
                if (i > 0)
                {
                    desglose = desglose + ", ";
                }
                desglose = desglose + "Producto " + getIdProducto(i) + "x" + unidades[i];
            }
            hayProducto.signalAll();   // avisa a los clientes que esperaban algún producto
            return desglose;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public int getTotalUnidades()
    {
        cerrojo.lock();
        try
        {
            int total = 0;
            for (int i = 0; i < PRODUCTOS; i++)
            {
                total = total + unidades[i];
            }
            return total;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public String getIdProducto(int posicion)
    {
        return String.format("P-%02d", numero * PRODUCTOS + posicion);
    }

    public int getNumero()
    {
        return numero;
    }
}
