package servidor;

import java.util.ArrayList;

/*
 * Lista de los 100 productos del supermercado. Se crea al inicio y se mantiene toda la
 * ejecución. Sólo se lee después de crearse (antes de lanzar los hilos), así que no
 * necesita sincronización.
 */
public class Catalogo
{
    public static final int NUM_PRODUCTOS = 100;
    private ArrayList<Producto> productos;

    public Catalogo()
    {
        productos = new ArrayList<Producto>();
        for (int i = 0; i < NUM_PRODUCTOS; i++)
        {
            productos.add(new Producto(i));
        }
    }

    public Producto getProducto(int numero)
    {
        return productos.get(numero);
    }

    public int getNumProductos()
    {
        return productos.size();
    }
}
