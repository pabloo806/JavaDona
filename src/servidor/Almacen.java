package servidor;

import java.util.concurrent.Semaphore;

/*
 * Almacén: es pequeño y sólo pueden estar dentro tres encargados a la vez.
 * Se controla con un semáforo justo de 3 permisos. Contiene los 10 carros
 * (uno por estantería) con 170 unidades de cada producto al inicio.
 */
public class Almacen
{
    public static final int CAPACIDAD = 3;
    public static final int NUM_CARROS = 10;
    public static final int UNIDADES_INICIALES = 170;

    private Semaphore puerta = new Semaphore(CAPACIDAD, true);
    private Carro[] carros = new Carro[NUM_CARROS];
    private ListaThreads colaEntrada;
    private ListaThreads dentro;
    private Log log;

    public Almacen(Log log, ListaThreads colaEntrada, ListaThreads dentro)
    {
        this.log = log;
        this.colaEntrada = colaEntrada;
        this.dentro = dentro;
        for (int i = 0; i < NUM_CARROS; i++)
        {
            carros[i] = new Carro(i, UNIDADES_INICIALES);
        }
    }

    // Devuelve true si ha entrado (y por tanto hay que llamar a salir()); false si fue interrumpido
    public boolean entrar(Encargado e)
    {
        colaEntrada.meter(e);
        try
        {
            puerta.acquire();
        } catch (InterruptedException ie)
        {
            // Interrumpido en la puerta: no tiene permiso, así que no debe llamar a salir()
            colaEntrada.sacar(e);
            Thread.currentThread().interrupt();   // restaura el flag de interrupción
            return false;
        }
        colaEntrada.sacar(e);
        dentro.meter(e);
        return true;
    }

    public void salir(Encargado e)
    {
        dentro.sacar(e);
        puerta.release();
    }

    public Carro getCarro(int numero)
    {
        return carros[numero];
    }

    public int getTotalUnidades()
    {
        int total = 0;
        for (int i = 0; i < NUM_CARROS; i++)
        {
            total = total + carros[i].getTotal();
        }
        return total;
    }

    public boolean estaVacio()
    {
        return getTotalUnidades() == 0;
    }

    public ListaThreads getColaEntrada()
    {
        return colaEntrada;
    }

    public ListaThreads getDentro()
    {
        return dentro;
    }
}
