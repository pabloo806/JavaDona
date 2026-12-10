package servidor;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/*
 * Objeto compartido donde se guarda la recaudación del supermercado:
 * ventas cobradas en las cajas y tarifas del aparcamiento.
 * Se protege como monitor (métodos synchronized).
 */
public class CajaFuerte
{
    private double ventas = 0;
    private double aparcamiento = 0;
    private JTextField tf;

    public CajaFuerte(JTextField tf)
    {
        this.tf = tf;
    }

    public synchronized void ingresarVenta(double importe)
    {
        ventas = redondear(ventas + importe);
        mostrar();
    }

    public synchronized void ingresarAparcamiento(double importe)
    {
        aparcamiento = redondear(aparcamiento + importe);
        mostrar();
    }

    public synchronized double getRecaudacion()
    {
        return redondear(ventas + aparcamiento);
    }

    public synchronized double getVentas()
    {
        return ventas;
    }

    public synchronized double getAparcamiento()
    {
        return aparcamiento;
    }

    private double redondear(double x)
    {
        return Math.round(x * 100) / 100.0;
    }

    private void mostrar()
    {
        if (tf != null)
        {
            final String texto = Utilidades.euros(ventas + aparcamiento);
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
