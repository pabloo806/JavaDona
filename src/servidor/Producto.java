package servidor;

/*
 * Un producto del supermercado: identificador "P-XX" y precio unitario.
 * Una vez creado no cambia, por lo que puede compartirse entre hilos sin sincronizar.
 */
public class Producto
{
    private int numero;      // 0..99
    private String id;       // "P-00".."P-99"
    private double precio;   // entre 0,99 y 19,99 €

    public Producto(int numero)
    {
        this.numero = numero;
        id = String.format("P-%02d", numero);
        precio = Math.round((0.99 + 19.0 * Math.random()) * 100) / 100.0;
    }

    public int getNumero()
    {
        return numero;
    }

    public String getId()
    {
        return id;
    }

    public double getPrecio()
    {
        return precio;
    }

    // Estantería en la que está (0..9) y posición dentro de ella (0..9)
    public int getNumEstanteria()
    {
        return numero / 10;
    }

    public int getPosicion()
    {
        return numero % 10;
    }
}
