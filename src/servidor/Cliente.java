package servidor;

import java.util.ArrayList;

/*
 * Hilo CLIENTE ("C-XXXX"). Ciclo de vida:
 * 1. Al crearse genera su lista de la compra (1 a 10 productos distintos) y decide si va
 *    en coche o andando.
 * 2. Llega (andando 2-3 s, en coche la mitad). Si va en coche, aparca (1-1,5 s).
 * 3. Intenta entrar en la tienda respetando el aforo y el horario.
 * 4. Busca los productos por orden (250-500 ms cada uno). Si no queda, espera 3 s a que
 *    lo repongan. Da como máximo dos vueltas a la lista.
 * 5. Paga en caja tradicional o de autopago (elegida al azar) y sale de la tienda.
 * 6. Si vino en coche, va a por él (1-1,5 s) y paga el aparcamiento en la barrera.
 */
public class Cliente extends Thread
{
    private int numero;
    private Supermercado s;
    private ArrayList<Producto> listaCompra;   // lo que quería comprar
    private ArrayList<Producto> cesta;         // lo que ha conseguido
    private boolean enCoche;
    private boolean pagado = false;
    private double importeCompra = 0;
    private String tipoCaja = "";

    public Cliente(int numero, Supermercado s)
    {
        super.setName("C-" + String.format("%04d", numero));
        this.numero = numero;
        this.s = s;
        cesta = new ArrayList<Producto>();
        listaCompra = generarListaCompra();
        enCoche = Math.random() < 0.5;
    }

    private ArrayList<Producto> generarListaCompra()
    {
        int n = Utilidades.aleatorio(1, 10);
        ArrayList<Producto> lista = new ArrayList<Producto>();
        while (lista.size() < n)
        {
            Producto p = s.getCatalogo().getProducto((int) (Catalogo.NUM_PRODUCTOS * Math.random()));
            if (!lista.contains(p))   // productos diferentes, una unidad de cada uno
            {
                lista.add(p);
            }
        }
        return lista;
    }

    public void run()
    {
        Log log = s.getLog();
        Paso paso = s.getPaso();
        Tique tique = null;

        paso.mirar();
        if (enCoche)
        {
            log.escribir("Cliente " + getName() + " se dirige al supermercado en coche");
            Utilidades.dormir(1000, 1500);
        }
        else
        {
            log.escribir("Cliente " + getName() + " se dirige al supermercado andando");
            Utilidades.dormir(2000, 3000);
        }
        paso.mirar();

        if (enCoche)
        {
            tique = s.getAparcamiento().entrar(this);
            if (tique == null)
            {
                log.escribir("Cliente " + getName() + " termina su ciclo de vida sin comprar (aparcamiento lleno)");
                return;
            }
            Utilidades.dormir(1000, 1500);   // aparcando
            log.escribir("Cliente " + getName() + " termina de aparcar y se dirige a la entrada de la tienda");
            paso.mirar();
        }

        if (s.getTienda().entrar(this))
        {
            paso.mirar();
            comprar();
            paso.mirar();
            pagar();
            s.getTienda().salir(this);
        }

        double tarifa = 0;
        if (enCoche)
        {
            log.escribir("Cliente " + getName() + " va a por su coche y se dirige a la salida del aparcamiento");
            Utilidades.dormir(1000, 1500);
            paso.mirar();
            tarifa = s.getAparcamiento().salir(this, tique);
            s.getCajaFuerte().ingresarAparcamiento(tarifa);
        }

        if (pagado)
        {
            String aparcamiento;
            if (!enCoche)
            {
                aparcamiento = "sin cargo de aparcamiento (vino andando)";
            }
            else if (tarifa > 0)
            {
                aparcamiento = "cargo adicional de aparcamiento de " + Utilidades.euros(tarifa);
            }
            else
            {
                aparcamiento = "sin cargo de aparcamiento (estancia inferior a 5 s)";
            }
            log.escribir("JUSTIFICANTE " + getName() + ": compra " + Utilidades.euros(importeCompra) + " + aparcamiento "
                    + Utilidades.euros(tarifa) + " = " + Utilidades.euros(importeCompra + tarifa) + " (" + aparcamiento + ")");
        }
        log.escribir("Cliente " + getName() + " abandona el supermercado");
    }

    private void comprar()
    {
        Log log = s.getLog();
        s.getTienda().getComprando().meter(this);
        ArrayList<Producto> pendientes = new ArrayList<Producto>(listaCompra);
        for (int vuelta = 1; vuelta <= 2 && !pendientes.isEmpty(); vuelta++)
        {
            ArrayList<Producto> estaVuelta = new ArrayList<Producto>(pendientes);
            for (int i = 0; i < estaVuelta.size(); i++)
            {
                s.getPaso().mirar();
                Producto p = estaVuelta.get(i);
                Utilidades.dormir(250, 500);   // tiempo de búsqueda
                Estanteria est = s.getEstanteria(p.getNumEstanteria());
                if (!est.hayUnidades(p.getPosicion()))
                {
                    log.escribir("Cliente " + getName() + " no encuentra " + p.getId() + " en la Estantería "
                            + (est.getNumero() + 1) + " y espera 3 s por si lo reponen");
                }
                if (est.cogerProducto(p.getPosicion(), 3000))
                {
                    cesta.add(p);
                    pendientes.remove(p);
                    log.escribir("Cliente " + getName() + " coge " + p.getId() + " y lo tacha de su lista (vuelta " + vuelta + ")");
                }
                else
                {
                    log.escribir("Cliente " + getName() + " no consigue " + p.getId() + " y pasa al siguiente producto (vuelta " + vuelta + ")");
                }
            }
        }
        s.getTienda().getComprando().sacar(this);
    }

    private void pagar()
    {
        Log log = s.getLog();
        if (cesta.isEmpty())
        {
            log.escribir("Cliente " + getName() + " no ha conseguido ningún producto y sale sin pasar por caja. Quería: "
                    + listarProductos(listaCompra));
            return;
        }
        if (Math.random() < 0.5)
        {
            tipoCaja = "caja tradicional";
            log.escribir("Cliente " + getName() + " va a pagar a la caja tradicional");
            s.getCajaTradicional().pagar(this);
        }
        else
        {
            tipoCaja = "caja de autopago";
            log.escribir("Cliente " + getName() + " va a pagar a la caja de autopago");
            s.getCajaAutopago().pagar(this);
        }
        log.escribir("Cliente " + getName() + " ha pagado en " + tipoCaja + ". Lista de la compra inicial: "
                + listarProductos(listaCompra) + ". Productos comprados (" + cesta.size() + " de " + listaCompra.size()
                + "): " + listarProductos(cesta) + ". Total de la compra: " + Utilidades.euros(importeCompra));
    }

    // Importe de lo que lleva en la cesta (lo calcula la caja al cobrar)
    public double calcularImporte()
    {
        double total = 0;
        for (int i = 0; i < cesta.size(); i++)
        {
            total = total + cesta.get(i).getPrecio();
        }
        return Math.round(total * 100) / 100.0;
    }

    public String listarProductos(ArrayList<Producto> lista)
    {
        String texto = "";
        for (int i = 0; i < lista.size(); i++)
        {
            if (i > 0)
            {
                texto = texto + ", ";
            }
            texto = texto + lista.get(i).getId() + " (" + Utilidades.euros(lista.get(i).getPrecio()) + ")";
        }
        return "[" + texto + "]";
    }

    public String getDescripcion()
    {
        return "Lista de la compra: " + listarProductos(listaCompra) + " (" + listaCompra.size() + " productos). Va "
                + (enCoche ? "en coche" : "andando");
    }

    public int getNumero()
    {
        return numero;
    }

    public boolean isEnCoche()
    {
        return enCoche;
    }

    public boolean isPagado()
    {
        return pagado;
    }

    public void setPagado(boolean pagado)
    {
        this.pagado = pagado;
    }

    public double getImporteCompra()
    {
        return importeCompra;
    }

    public void setImporteCompra(double importeCompra)
    {
        this.importeCompra = importeCompra;
    }
}
