package servidor;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/*
 * Log del sistema: fichero de texto "evolucion_supermercado.txt".
 * Es un recurso compartido por todos los hilos, por eso los métodos son synchronized
 * (monitor): sólo un hilo puede escribir a la vez y las líneas nunca se mezclan.
 * Cada línea lleva la fecha y la hora (con segundos) y el evento.
 */
public class Log
{
    private PrintWriter salida;
    private SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

    public Log(String nombreFichero)
    {
        try
        {
            salida = new PrintWriter(new FileWriter(nombreFichero, false));
        } catch (IOException e)
        {
            System.out.println("No se ha podido crear el fichero de log: " + e.getMessage());
        }
    }

    public synchronized void escribir(String evento)
    {
        String linea = formato.format(new Date()) + " - " + evento;
        System.out.println(linea);
        if (salida != null)
        {
            salida.println(linea);
            salida.flush();
        }
    }

    public synchronized void cerrar()
    {
        if (salida != null)
        {
            salida.close();
            salida = null;
        }
    }
}
