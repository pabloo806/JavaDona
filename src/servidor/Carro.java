package servidor;

/*
 * Carro del almacén asociado a una estantería. Contiene las unidades de los 10 productos
 * de esa estantería. Es un monitor (métodos synchronized) porque, además del encargado
 * que lo usa, el módulo RMI consulta el total de unidades.
 */
public class Carro
{
    private int numero;
    private int[] unidades = new int[Estanteria.PRODUCTOS];

    public Carro(int numero, int unidadesIniciales)
    {
        this.numero = numero;
        for (int i = 0; i < unidades.length; i++)
        {
            unidades[i] = unidadesIniciales;
        }
    }

    // Saca hasta 'cantidad' unidades del producto de la posición indicada. Devuelve las que ha sacado
    public synchronized int sacar(int posicion, int cantidad)
    {
        int n = Math.min(cantidad, unidades[posicion]);
        unidades[posicion] = unidades[posicion] - n;
        return n;
    }

    public synchronized int getUnidades(int posicion)
    {
        return unidades[posicion];
    }

    public synchronized int getTotal()
    {
        int total = 0;
        for (int i = 0; i < unidades.length; i++)
        {
            total = total + unidades[i];
        }
        return total;
    }

    public int getNumero()
    {
        return numero;
    }
}
