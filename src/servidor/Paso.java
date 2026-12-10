package servidor;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/*
 * La clase Paso define un cerrojo con un Condition para la variable booleana cerrado
 * (igual que en la sesión de "Cerrojos con Condition"). Todos los hilos llaman a mirar()
 * en puntos concretos de su ciclo de vida: si el paso está cerrado (sistema pausado)
 * se quedan bloqueados hasta que se vuelva a abrir.
 * Además, guarda el tiempo total que el sistema ha estado pausado, para que el Horario
 * de la tienda no avance mientras la simulación está detenida.
 */
public class Paso
{
    private boolean cerrado = false;
    private long inicioPausa = 0;
    private long tiempoPausado = 0;
    private Lock cerrojo = new ReentrantLock();
    private Condition parar = cerrojo.newCondition();

    public void mirar()
    {
        cerrojo.lock();
        try
        {
            while (cerrado)
            {
                try
                {
                    parar.await();
                } catch (InterruptedException ie) { }
            }
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public void abrir()
    {
        cerrojo.lock();
        try
        {
            if (cerrado)
            {
                cerrado = false;
                tiempoPausado = tiempoPausado + (System.currentTimeMillis() - inicioPausa);
                parar.signalAll();
            }
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public void cerrar()
    {
        cerrojo.lock();
        try
        {
            if (!cerrado)
            {
                cerrado = true;
                inicioPausa = System.currentTimeMillis();
            }
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    // Cambia el estado (lo usan el botón de la ventana y el cliente RMI). Devuelve true si queda pausado
    public boolean cambiar()
    {
        cerrojo.lock();
        try
        {
            if (cerrado)
            {
                abrir();
            }
            else
            {
                cerrar();
            }
            return cerrado;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    public boolean isCerrado()
    {
        cerrojo.lock();
        try
        {
            return cerrado;
        }
        finally
        {
            cerrojo.unlock();
        }
    }

    // Tiempo total en pausa (incluida la pausa actual si la hay)
    public long getTiempoPausado()
    {
        cerrojo.lock();
        try
        {
            long total = tiempoPausado;
            if (cerrado)
            {
                total = total + (System.currentTimeMillis() - inicioPausa);
            }
            return total;
        }
        finally
        {
            cerrojo.unlock();
        }
    }
}
