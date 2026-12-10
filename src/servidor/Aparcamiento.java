package servidor;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/*
 * Aparcamiento con 50 plazas. Las plazas se controlan con un semáforo justo:
 * - Al recoger el tique (por orden de llegada a la barrera) se ocupa una plaza (tryAcquire).
 *   Si no hay hueco, se espera como máximo 1 segundo; si sigue sin haber, el cliente se va.
 * - Al salir, el tique se usa en la barrera y la plaza se libera (release).
 * El cartel de la entrada muestra los huecos libres.
 */
public class Aparcamiento
{
    public static final int PLAZAS = 50;

    private Semaphore plazas = new Semaphore(PLAZAS, true);
    private ListaThreads colaEntrada;   // coches esperando en la barrera
    private ListaThreads aparcados;     // coches dentro
    private JTextField cartel;
    private Horario horario;
    private Log log;

    public Aparcamiento(Horario horario, Log log, ListaThreads colaEntrada, ListaThreads aparcados, JTextField cartel)
    {
        this.horario = horario;
        this.log = log;
        this.colaEntrada = colaEntrada;
        this.aparcados = aparcados;
        this.cartel = cartel;
        actualizarCartel();
    }

    // Devuelve el tique, o null si no ha conseguido aparcar
    public Tique entrar(Cliente c)
    {
        colaEntrada.meter(c);
        log.escribir("Cliente " + c.getName() + " espera en la barrera para recoger el tique del aparcamiento (huecos libres: "
                + plazas.availablePermits() + ")");
        boolean hayHueco = false;
        try
        {
            hayHueco = plazas.tryAcquire(1, TimeUnit.SECONDS);
        } catch (InterruptedException e)
        {
            // Interrumpido mientras esperaba plaza: no ha ocupado ninguna
            colaEntrada.sacar(c);
            Thread.currentThread().interrupt();   // restaura el flag de interrupción
            return null;
        }
        colaEntrada.sacar(c);
        if (!hayHueco)
        {
            log.escribir("Cliente " + c.getName() + " no encuentra hueco en el aparcamiento tras esperar 1 s. Abandona el supermercado");
            return null;
        }
        Tique tique = new Tique(horario.getTiempo());
        aparcados.meter(c);
        actualizarCartel();
        log.escribir("Cliente " + c.getName() + " recoge el tique del aparcamiento. Matrícula: " + tique.getMatricula()
                + ", hora de llegada: " + tique.getHoraLlegada() + ". Huecos libres: " + plazas.availablePermits());
        return tique;
    }

    // Uso del tique en la barrera de salida. Devuelve el importe a pagar
    public double salir(Cliente c, Tique tique)
    {
        long estancia = horario.getTiempo() - tique.getInstanteLlegada();
        aparcados.sacar(c);
        plazas.release();
        actualizarCartel();
        double importe = calcularTarifa(estancia);
        log.escribir("Cliente " + c.getName() + " usa el tique en la barrera de salida (matrícula " + tique.getMatricula()
                + "). Tiempo en el aparcamiento: " + String.format("%.1f", estancia / 1000.0) + " s. Tarifa: "
                + Utilidades.euros(importe) + ". Huecos libres: " + plazas.availablePermits());
        return importe;
    }

    /*
     * Tabla 1: t < 5 s -> 0 €;  5 s <= t <= 10 s -> 1 €;
     * t > 10 s -> 1 € + 0,50 € por cada segundo (o fracción) por encima de 10 s.
     */
    public static double calcularTarifa(long milisegundos)
    {
        double segundos = milisegundos / 1000.0;
        if (segundos < 5)
        {
            return 0;
        }
        else if (segundos <= 10)
        {
            return 1;
        }
        else
        {
            return 1 + 0.5 * Math.ceil(segundos - 10);
        }
    }

    public int getHuecosLibres()
    {
        return plazas.availablePermits();
    }

    public ListaThreads getColaEntrada()
    {
        return colaEntrada;
    }

    public ListaThreads getAparcados()
    {
        return aparcados;
    }

    private void actualizarCartel()
    {
        if (cartel != null)
        {
            final String texto = String.valueOf(plazas.availablePermits());
            SwingUtilities.invokeLater(new Runnable()
            {
                public void run()
                {
                    cartel.setText(texto);
                }
            });
        }
    }
}
