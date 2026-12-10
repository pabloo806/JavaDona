package servidor;

import java.util.ArrayList;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

/*
 * La clase ListaThreads (como en la sesión de Semáforos y Monitores) permite gestionar
 * las listas de hilos que hay en cada zona, con métodos para meter y sacar hilos.
 * Cada vez que la lista se modifica, se muestra su contenido en el campo de texto asociado
 * (JTextField o JTextArea: los dos heredan de JTextComponent).
 * También sirve para saber cuántos hilos hay en cada zona (lo usa el módulo RMI).
 */
public class ListaThreads
{
    private ArrayList<Thread> lista;
    private JTextComponent tf;

    public ListaThreads(JTextComponent tf)
    {
        lista = new ArrayList<Thread>();
        this.tf = tf;
    }

    public synchronized void meter(Thread t)
    {
        lista.add(t);
        imprimir();
    }

    public synchronized void sacar(Thread t)
    {
        lista.remove(t);
        imprimir();
    }

    public synchronized int cuantos()
    {
        return lista.size();
    }

    private void imprimir()
    {
        String contenido = "";
        for (int i = 0; i < lista.size(); i++)
        {
            if (i > 0)
            {
                contenido = contenido + ", ";
            }
            contenido = contenido + lista.get(i).getName();
        }
        if (tf != null)
        {
            // La actualización del componente gráfico se hace en el hilo de eventos de Swing
            final String texto = contenido;
            SwingUtilities.invokeLater(new Runnable()
            {
                public void run()
                {
                    tf.setText(texto);
                }
            });
        }
    }
}
