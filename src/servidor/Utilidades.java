package servidor;

import java.util.Locale;

/*
 * Métodos auxiliares que usan varias clases: números aleatorios en un intervalo,
 * dormir un tiempo y dar formato a los importes en euros.
 */
public class Utilidades
{
    private static final Locale ESPANA = Locale.forLanguageTag("es-ES");

    // Entero aleatorio entre min y max (ambos incluidos)
    public static int aleatorio(int min, int max)
    {
        return min + (int) ((max - min + 1) * Math.random());
    }

    public static void dormir(long milisegundos)
    {
        try
        {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) { }
    }

    // Duerme un tiempo aleatorio entre min y max milisegundos
    public static void dormir(int min, int max)
    {
        dormir(aleatorio(min, max));
    }

    public static String euros(double importe)
    {
        return String.format(ESPANA, "%,.2f €", importe);
    }
}
