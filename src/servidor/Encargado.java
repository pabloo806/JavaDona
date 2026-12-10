package servidor;

/*
 * Hilo ENCARGADO ("E-X"). Repone las estanterías y cobra a los clientes.
 * - Durante los 10 s antes de la apertura todos reponen.
 * - Después, al terminar cada actividad (reponer una estantería, cobrar a un cliente,
 *   desbloquear una máquina...) consulta a la Plantilla qué tarea le toca y comprueba
 *   el horario. Cuando la jornada ha terminado y no queda ningún cliente en la tienda,
 *   termina su ciclo de vida.
 */
public class Encargado extends Thread
{
    private int numero;
    private Supermercado s;
    private int tarea = Plantilla.REPONER;
    private int siguienteEstanteria;

    public Encargado(int numero, Supermercado s)
    {
        super.setName("E-" + numero);
        this.numero = numero;
        this.s = s;
        siguienteEstanteria = (int) (Almacen.NUM_CARROS * Math.random());
    }

    public void run()
    {
        Log log = s.getLog();
        Plantilla plantilla = s.getPlantilla();
        plantilla.incorporar(this);
        log.escribir("Encargado " + getName() + " empieza su jornada completando las estanterías antes de la apertura");

        while (s.getHorario().antesDeApertura())
        {
            s.getPaso().mirar();
            reponer();
        }

        boolean fin = false;
        while (!fin)
        {
            s.getPaso().mirar();
            int anterior = tarea;
            tarea = plantilla.reevaluar(this, tarea, s.getCajaTradicional().getClientesEnCola(),
                    s.getCajaAutopago().getClientesEnCola(), s.getAlmacen().estaVacio());
            if (tarea == Plantilla.REPONER && anterior != Plantilla.REPONER)
            {
                siguienteEstanteria = (int) (Almacen.NUM_CARROS * Math.random());   // vuelve a elegir al azar
            }

            if (tarea == Plantilla.REPONER)
            {
                reponer();
            }
            else if (tarea == Plantilla.TRADICIONAL)
            {
                s.getCajaTradicional().atender(this);
            }
            else
            {
                s.getCajaAutopago().vigilar(this);
            }

            // Comprueba el horario: si ha acabado la jornada y no quedan clientes, termina
            fin = s.getTienda().puedenTerminarEncargados();
        }
        plantilla.terminar(this, tarea);
        log.escribir("Encargado " + getName() + " termina su jornada: la tienda está cerrada y no quedan clientes");
    }

    /*
     * Repone UNA estantería (la siguiente que lo necesite y no esté ocupada por otro encargado).
     * Si ninguna lo necesita, espera un poco antes de volver a comprobar.
     */
    private void reponer()
    {
        Log log = s.getLog();
        Almacen almacen = s.getAlmacen();
        ListaThreads reponiendo = s.getPlantilla().getReponiendo();

        for (int intentos = 0; intentos < Almacen.NUM_CARROS; intentos++)
        {
            int n = siguienteEstanteria;
            siguienteEstanteria = (siguienteEstanteria + 1) % Almacen.NUM_CARROS;   // después, la siguiente en orden
            Estanteria est = s.getEstanteria(n);
            Carro carro = almacen.getCarro(n);
            if (est.necesitaReponer(carro) && est.ocupar())
            {
                // A partir de aquí la estantería está reservada: el finally garantiza que se libera
                // siempre, aunque el encargado sea interrumpido o salte una excepción
                try
                {
                    log.escribir("Encargado " + getName() + " comprueba que la Estantería " + (n + 1)
                            + " necesita stock y va al almacén a por su carro");

                    // Coger el carro (dentro del almacén)
                    reponiendo.sacar(this);
                    if (!almacen.entrar(this))
                    {
                        reponiendo.meter(this);   // interrumpido en la puerta: vuelve a reposición y se va
                        return;
                    }
                    try
                    {
                        log.escribir("Encargado " + getName() + " entra en el almacén y coge el carro de la Estantería " + (n + 1));
                        Utilidades.dormir(1000, 2000);
                    }
                    finally
                    {
                        almacen.salir(this);
                        reponiendo.meter(this);
                    }
                    s.getPaso().mirar();

                    // Llevarlo a la estantería y reponer
                    Utilidades.dormir(500);
                    Utilidades.dormir(1000, 2000);
                    String desglose = est.reponer(carro);
                    log.escribir("Encargado " + getName() + " ha repuesto los productos de la Estantería " + (n + 1)
                            + ". Desglose de cantidades en estantería: " + desglose);
                    s.getPaso().mirar();

                    // Volver al almacén y dejar el carro
                    Utilidades.dormir(500);
                    reponiendo.sacar(this);
                    if (!almacen.entrar(this))
                    {
                        reponiendo.meter(this);   // interrumpido en la puerta: vuelve a reposición y se va
                        return;
                    }
                    try
                    {
                        Utilidades.dormir(1000, 2000);
                        log.escribir("Encargado " + getName() + " deja el carro de la Estantería " + (n + 1)
                                + " en el almacén (quedan " + carro.getTotal() + " unidades en el carro)");
                    }
                    finally
                    {
                        almacen.salir(this);
                        reponiendo.meter(this);
                    }
                }
                finally
                {
                    est.liberar();
                }
                return;
            }
        }
        Utilidades.dormir(500);   // no hay ninguna estantería que reponer en este momento
    }

    public int getNumero()
    {
        return numero;
    }

    public int getTarea()
    {
        return tarea;
    }
}
