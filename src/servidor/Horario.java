package servidor;

/*
 * Gestor del horario de la tienda. Los actores lo consultan periódicamente para saber
 * el estado del comercio. La tienda tarda 10 s en abrir y está abierta 170 s.
 * El tiempo se mide descontando el tiempo que el sistema ha estado pausado.
 * No necesita sincronización propia: el instante de inicio no cambia nunca y el
 * tiempo pausado se lee del objeto Paso, que ya está protegido con su cerrojo.
 */
public class Horario
{
    public static final long TIEMPO_APERTURA = 10000;   // 10 s hasta abrir
    public static final long TIEMPO_ABIERTA = 170000;   // 170 s abierta

    private long inicio;
    private Paso paso;

    public Horario(Paso paso)
    {
        this.paso = paso;
        inicio = System.currentTimeMillis();
    }

    // Milisegundos de simulación transcurridos (sin contar las pausas)
    public long getTiempo()
    {
        return System.currentTimeMillis() - inicio - paso.getTiempoPausado();
    }

    public boolean antesDeApertura()
    {
        return getTiempo() < TIEMPO_APERTURA;
    }

    public boolean estaAbierta()
    {
        long t = getTiempo();
        return t >= TIEMPO_APERTURA && t < TIEMPO_APERTURA + TIEMPO_ABIERTA;
    }

    // Jornada finalizada: ya no entran clientes nuevos
    public boolean estaCerrada()
    {
        return getTiempo() >= TIEMPO_APERTURA + TIEMPO_ABIERTA;
    }

    public String getEstado()
    {
        long t = getTiempo();
        if (t < TIEMPO_APERTURA)
        {
            return "Abre en " + ((TIEMPO_APERTURA - t) / 1000 + 1) + " s";
        }
        else if (t < TIEMPO_APERTURA + TIEMPO_ABIERTA)
        {
            return "Abierta (cierra en " + ((TIEMPO_APERTURA + TIEMPO_ABIERTA - t) / 1000 + 1) + " s)";
        }
        else
        {
            return "Cerrada";
        }
    }
}
