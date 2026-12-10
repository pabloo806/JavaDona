package servidor;

/*
 * Agrupa todos los recursos compartidos del supermercado para pasárselos a los hilos
 * (clientes, encargados, generadores) y al módulo RMI con una sola referencia.
 */
public class Supermercado
{
    private Log log;
    private Paso paso;
    private Horario horario;
    private Catalogo catalogo;
    private Tienda tienda;
    private Aparcamiento aparcamiento;
    private Almacen almacen;
    private Estanteria[] estanterias;
    private CajaTradicional cajaTradicional;
    private CajaAutopago cajaAutopago;
    private CajaFuerte cajaFuerte;
    private Plantilla plantilla;

    public Supermercado(Log log, Paso paso, Horario horario, Catalogo catalogo, Tienda tienda, Aparcamiento aparcamiento,
            Almacen almacen, Estanteria[] estanterias, CajaTradicional cajaTradicional, CajaAutopago cajaAutopago,
            CajaFuerte cajaFuerte, Plantilla plantilla)
    {
        this.log = log;
        this.paso = paso;
        this.horario = horario;
        this.catalogo = catalogo;
        this.tienda = tienda;
        this.aparcamiento = aparcamiento;
        this.almacen = almacen;
        this.estanterias = estanterias;
        this.cajaTradicional = cajaTradicional;
        this.cajaAutopago = cajaAutopago;
        this.cajaFuerte = cajaFuerte;
        this.plantilla = plantilla;
    }

    public int getUnidadesEstanterias()
    {
        int total = 0;
        for (int i = 0; i < estanterias.length; i++)
        {
            total = total + estanterias[i].getTotalUnidades();
        }
        return total;
    }

    public Log getLog()
    {
        return log;
    }

    public Paso getPaso()
    {
        return paso;
    }

    public Horario getHorario()
    {
        return horario;
    }

    public Catalogo getCatalogo()
    {
        return catalogo;
    }

    public Tienda getTienda()
    {
        return tienda;
    }

    public Aparcamiento getAparcamiento()
    {
        return aparcamiento;
    }

    public Almacen getAlmacen()
    {
        return almacen;
    }

    public Estanteria[] getEstanterias()
    {
        return estanterias;
    }

    public Estanteria getEstanteria(int numero)
    {
        return estanterias[numero];
    }

    public CajaTradicional getCajaTradicional()
    {
        return cajaTradicional;
    }

    public CajaAutopago getCajaAutopago()
    {
        return cajaAutopago;
    }

    public CajaFuerte getCajaFuerte()
    {
        return cajaFuerte;
    }

    public Plantilla getPlantilla()
    {
        return plantilla;
    }
}
