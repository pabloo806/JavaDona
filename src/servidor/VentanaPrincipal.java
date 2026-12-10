package servidor;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/*
 * Programa SERVIDOR (Parte 1 + soporte de la Parte 2).
 * Muestra gráficamente el estado del supermercado, crea todos los recursos compartidos,
 * lanza a la vez el generador de encargados y el de clientes, y registra el objeto
 * distribuido en el rmiregistry (creado desde el propio programa, puerto 1099).
 *
 * La ventana se organiza en una cabecera (título, estado de la tienda y botón de pausa)
 * y cuatro recuadros: Clientes, Aparcamiento, Recaudación y jornada, y Encargados.
 */
public class VentanaPrincipal extends javax.swing.JFrame
{
    // Colores de la interfaz
    private static final Color FONDO = new Color(236, 240, 245);
    private static final Color CABECERA = new Color(30, 55, 90);
    private static final Color AZUL = new Color(41, 98, 255);
    private static final Color VERDE = new Color(46, 125, 50);
    private static final Color NARANJA = new Color(230, 126, 34);
    private static final Color ROJO = new Color(198, 40, 40);
    private static final Color MORADO = new Color(123, 31, 162);
    private static final Color GRIS = new Color(90, 90, 90);
    private static final Color CAMPO = new Color(248, 249, 251);

    private Supermercado supermercado;
    private Registry registro;          // se guarda la referencia para que el registro no se libere
    private ServidorRMI servidorRMI;
    private Timer temporizador;

    public VentanaPrincipal()
    {
        initComponents();
        iniciarSimulacion();
    }

    private void iniciarSimulacion()
    {
        Log log = new Log("evolucion_supermercado.txt");
        log.escribir("Comienza la simulación del supermercado JavaDona");
        Paso paso = new Paso();
        Horario horario = new Horario(paso);

        Catalogo catalogo = new Catalogo();
        for (int i = 0; i < catalogo.getNumProductos(); i++)
        {
            Producto p = catalogo.getProducto(i);
            log.escribir("Producto " + p.getId() + " creado con precio unitario " + Utilidades.euros(p.getPrecio()));
        }

        CajaFuerte cajaFuerte = new CajaFuerte(jtfRecaudacion);
        Tienda tienda = new Tienda(horario, log, new ListaThreads(jtfEntradaTienda), new ListaThreads(jtaTienda),
                new ListaThreads(jtaComprando));
        Aparcamiento aparcamiento = new Aparcamiento(horario, log, new ListaThreads(jtfEntradaAparcamiento),
                new ListaThreads(jtaAparcamiento), jtfHuecos);
        Almacen almacen = new Almacen(log, new ListaThreads(jtfEntradaAlmacen), new ListaThreads(jtfAlmacen));
        Estanteria[] estanterias = new Estanteria[Almacen.NUM_CARROS];
        for (int i = 0; i < estanterias.length; i++)
        {
            estanterias[i] = new Estanteria(i);
        }
        CajaTradicional cajaTradicional = new CajaTradicional(log, cajaFuerte, new ListaThreads(jtfClientesTradicional));
        CajaAutopago cajaAutopago = new CajaAutopago(log, cajaFuerte, new ListaThreads(jtfClientesAutopago));
        Plantilla plantilla = new Plantilla(log, new ListaThreads(jtfCajaTradicional), new ListaThreads(jtfCajaAutopago),
                new ListaThreads(jtfReponiendo));

        supermercado = new Supermercado(log, paso, horario, catalogo, tienda, aparcamiento, almacen, estanterias,
                cajaTradicional, cajaAutopago, cajaFuerte, plantilla);

        publicarObjetoRemoto();

        // Encargados y clientes se crean de forma concurrente, cada grupo desde su propio hilo
        GeneradorEncargados generadorEncargados = new GeneradorEncargados(supermercado);
        GeneradorClientes generadorClientes = new GeneradorClientes(supermercado, generadorEncargados);
        generadorEncargados.start();
        generadorClientes.start();

        // Refresco del estado de la tienda, contadores y barras cada 500 ms (se ejecuta en el hilo de Swing)
        temporizador = new Timer(500, new ActionListener()
        {
            public void actionPerformed(ActionEvent evt)
            {
                actualizarEstado();
            }
        });
        temporizador.start();
        actualizarEstado();
    }

    private void publicarObjetoRemoto()
    {
        try
        {
            servidorRMI = new ServidorRMI(supermercado);
            registro = LocateRegistry.createRegistry(1099);    // arranca el rmiregistry local en el puerto 1099
            Naming.rebind("//localhost/Supermercado", servidorRMI);
            supermercado.getLog().escribir("Objeto remoto Supermercado registrado en el rmiregistry (puerto 1099)");
        } catch (Exception e)
        {
            supermercado.getLog().escribir("Error al registrar el objeto remoto: " + e.getMessage());
        }
    }

    // Actualiza el estado de la tienda, el botón, los contadores y las barras de progreso
    private void actualizarEstado()
    {
        Horario horario = supermercado.getHorario();
        long t = horario.getTiempo();
        long total = Horario.TIEMPO_APERTURA + Horario.TIEMPO_ABIERTA;

        if (supermercado.getPaso().isCerrado())
        {
            jlEstado.setText("PAUSADO");
            jlEstado.setBackground(MORADO);
            jButtonPausa.setText("Reanudar");
        }
        else
        {
            jlEstado.setText(horario.getEstado());
            if (horario.antesDeApertura())
            {
                jlEstado.setBackground(NARANJA);
            }
            else if (horario.estaAbierta())
            {
                jlEstado.setBackground(VERDE);
            }
            else
            {
                jlEstado.setBackground(ROJO);
            }
            jButtonPausa.setText("Pausar");
        }

        jpbJornada.setValue((int) Math.min(t, total));
        jpbJornada.setString("t = " + (t / 1000) + " s de " + (total / 1000) + " s");

        int ocupadas = Aparcamiento.PLAZAS - supermercado.getAparcamiento().getHuecosLibres();
        jpbAparcamiento.setValue(ocupadas);
        jpbAparcamiento.setString(ocupadas + " de " + Aparcamiento.PLAZAS + " plazas ocupadas");

        int enEstanterias = supermercado.getUnidadesEstanterias();
        jpbEstanterias.setValue(enEstanterias);
        jpbEstanterias.setString(enEstanterias + " unidades");
        int enAlmacen = supermercado.getAlmacen().getTotalUnidades();
        jpbAlmacen.setValue(enAlmacen);
        jpbAlmacen.setString(enAlmacen + " unidades");

        CajaFuerte cf = supermercado.getCajaFuerte();
        jlDesglose.setText("Ventas: " + Utilidades.euros(cf.getVentas()) + "     Aparcamiento: "
                + Utilidades.euros(cf.getAparcamiento()));

        Tienda tienda = supermercado.getTienda();
        jlTienda.setText("Dentro de la tienda (" + tienda.getDentro().cuantos() + " de " + Tienda.AFORO + ")");
        jlComprando.setText("Buscando productos (" + tienda.getComprando().cuantos() + ")");
        jlAparcados.setText("Coches aparcados (" + supermercado.getAparcamiento().getAparcados().cuantos() + ")");
        jlClientesTradicional.setText("En caja tradicional (" + supermercado.getCajaTradicional().getClientes().cuantos() + ")");
        jlClientesAutopago.setText("En caja de autopago (" + supermercado.getCajaAutopago().getClientes().cuantos() + ")");
    }

    private void jButtonPausaActionPerformed(ActionEvent evt)
    {
        boolean pausado = supermercado.getPaso().cambiar();
        supermercado.getLog().escribir(pausado ? "Sistema PAUSADO desde la ventana del servidor"
                : "Sistema REANUDADO desde la ventana del servidor");
        actualizarEstado();
    }

    /*
     * Cierre manual de la ventana: detiene el refresco, deja constancia en el log, cierra el
     * fichero, desexporta el objeto remoto y el registro RMI y termina la JVM.
     */
    private void cerrarManualmente()
    {
        if (temporizador != null)
        {
            temporizador.stop();
        }
        Log log = supermercado.getLog();
        CajaFuerte cf = supermercado.getCajaFuerte();
        log.escribir("Simulación cerrada manualmente desde la ventana del servidor. Recaudación hasta el momento: "
                + Utilidades.euros(cf.getRecaudacion()));
        log.cerrar();
        try
        {
            if (servidorRMI != null)
            {
                UnicastRemoteObject.unexportObject(servidorRMI, true);
            }
            if (registro != null)
            {
                UnicastRemoteObject.unexportObject(registro, true);
            }
        } catch (Exception e)
        {
            System.out.println("Error al desexportar los objetos RMI: " + e.getMessage());
        }
        System.exit(0);
    }

    // ---------- Métodos auxiliares para construir la ventana ----------

    // Recuadro blanco con borde del color indicado y una barra de título del mismo color
    private JPanel crearPanel(String titulo, Color color, int x, int y, int ancho, int alto)
    {
        JPanel panel = new JPanel(null);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(color, 1));
        panel.setBounds(x, y, ancho, alto);
        JLabel cabecera = new JLabel(titulo);
        cabecera.setOpaque(true);
        cabecera.setBackground(color);
        cabecera.setForeground(Color.WHITE);
        cabecera.setFont(new Font("Segoe UI", Font.BOLD, 14));
        cabecera.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        cabecera.setBounds(0, 0, ancho, 30);
        panel.add(cabecera);
        getContentPane().add(panel);
        return panel;
    }

    private JLabel crearEtiqueta(JPanel panel, String texto, int x, int y, int ancho)
    {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(new Font("Segoe UI", Font.BOLD, 12));
        etiqueta.setForeground(GRIS);
        etiqueta.setBounds(x, y, ancho, 18);
        panel.add(etiqueta);
        return etiqueta;
    }

    private JTextField crearCampo(JPanel panel, int x, int y, int ancho)
    {
        JTextField campo = new JTextField();
        campo.setEditable(false);
        campo.setBackground(CAMPO);
        campo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        campo.setBounds(x, y, ancho, 28);
        panel.add(campo);
        return campo;
    }

    // Área de varias líneas con barra de desplazamiento, para las zonas donde puede haber muchos hilos
    private JTextArea crearArea(JPanel panel, int x, int y, int ancho, int alto)
    {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(CAMPO);
        area.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBounds(x, y, ancho, alto);
        panel.add(scroll);
        return area;
    }

    private JProgressBar crearBarra(JPanel panel, int maximo, int x, int y, int ancho)
    {
        JProgressBar barra = new JProgressBar(0, maximo);
        barra.setStringPainted(true);
        barra.setFont(new Font("Segoe UI", Font.BOLD, 11));
        barra.setBounds(x, y, ancho, 24);
        panel.add(barra);
        return barra;
    }

    private void initComponents()
    {
        // Al cerrar la ventana no se sale directamente: primero se hace un cierre ordenado
        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {
            public void windowClosing(WindowEvent evt)
            {
                cerrarManualmente();
            }
        });
        setTitle("JavaDona - Simulación del supermercado (Servidor)");
        getContentPane().setLayout(null);
        getContentPane().setBackground(FONDO);
        getContentPane().setPreferredSize(new Dimension(1170, 580));

        // Cabecera: título, estado de la tienda y botón de pausa
        JPanel cabecera = new JPanel(null);
        cabecera.setBackground(CABECERA);
        cabecera.setBounds(0, 0, 1170, 70);
        getContentPane().add(cabecera);

        JLabel titulo = new JLabel("JavaDona · Supermercado");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titulo.setForeground(Color.WHITE);
        titulo.setBounds(20, 8, 500, 30);
        cabecera.add(titulo);

        JLabel subtitulo = new JLabel("Simulación concurrente  ·  Servidor RMI en el puerto 1099");
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitulo.setForeground(new Color(190, 205, 225));
        subtitulo.setBounds(20, 38, 500, 20);
        cabecera.add(subtitulo);

        jlEstado = new JLabel("", SwingConstants.CENTER);
        jlEstado.setOpaque(true);
        jlEstado.setFont(new Font("Segoe UI", Font.BOLD, 13));
        jlEstado.setForeground(Color.WHITE);
        jlEstado.setBounds(735, 18, 260, 34);
        cabecera.add(jlEstado);

        jButtonPausa = new JButton("Pausar");
        jButtonPausa.setFont(new Font("Segoe UI", Font.BOLD, 13));
        jButtonPausa.setBounds(1010, 18, 140, 34);
        jButtonPausa.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent evt)
            {
                jButtonPausaActionPerformed(evt);
            }
        });
        cabecera.add(jButtonPausa);

        // Columna 1: clientes
        JPanel clientes = crearPanel("Clientes", AZUL, 15, 85, 370, 455);
        crearEtiqueta(clientes, "Esperando para entrar en la tienda", 15, 38, 340);
        jtfEntradaTienda = crearCampo(clientes, 15, 58, 340);
        jlTienda = crearEtiqueta(clientes, "Dentro de la tienda", 15, 96, 340);
        jtaTienda = crearArea(clientes, 15, 116, 340, 90);
        jlComprando = crearEtiqueta(clientes, "Buscando productos", 15, 216, 340);
        jtaComprando = crearArea(clientes, 15, 236, 340, 90);
        jlClientesTradicional = crearEtiqueta(clientes, "En caja tradicional", 15, 336, 340);
        jtfClientesTradicional = crearCampo(clientes, 15, 356, 340);
        jlClientesAutopago = crearEtiqueta(clientes, "En caja de autopago", 15, 396, 340);
        jtfClientesAutopago = crearCampo(clientes, 15, 416, 340);

        // Columna 2: aparcamiento
        JPanel aparcamiento = crearPanel("Aparcamiento", NARANJA, 400, 85, 370, 245);
        crearEtiqueta(aparcamiento, "Esperando en la barrera", 15, 38, 340);
        jtfEntradaAparcamiento = crearCampo(aparcamiento, 15, 58, 340);
        jlAparcados = crearEtiqueta(aparcamiento, "Coches aparcados", 15, 96, 340);
        jtaAparcamiento = crearArea(aparcamiento, 15, 116, 340, 60);
        crearEtiqueta(aparcamiento, "Huecos libres (cartel de la entrada)", 15, 184, 340);
        jtfHuecos = crearCampo(aparcamiento, 15, 204, 60);
        jtfHuecos.setFont(new Font("Segoe UI", Font.BOLD, 14));
        jtfHuecos.setHorizontalAlignment(SwingConstants.CENTER);
        jpbAparcamiento = crearBarra(aparcamiento, Aparcamiento.PLAZAS, 85, 206, 270);

        // Columna 2: recaudación y jornada
        JPanel caja = crearPanel("Recaudación y jornada", VERDE, 400, 345, 370, 195);
        jtfRecaudacion = new JTextField("0,00 €");
        jtfRecaudacion.setEditable(false);
        jtfRecaudacion.setBorder(BorderFactory.createEmptyBorder());
        jtfRecaudacion.setBackground(Color.WHITE);
        jtfRecaudacion.setForeground(VERDE);
        jtfRecaudacion.setFont(new Font("Segoe UI", Font.BOLD, 32));
        jtfRecaudacion.setHorizontalAlignment(SwingConstants.CENTER);
        jtfRecaudacion.setBounds(15, 40, 340, 50);
        caja.add(jtfRecaudacion);
        jlDesglose = new JLabel("", SwingConstants.CENTER);
        jlDesglose.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        jlDesglose.setForeground(GRIS);
        jlDesglose.setBounds(15, 94, 340, 18);
        caja.add(jlDesglose);
        crearEtiqueta(caja, "Jornada (10 s hasta la apertura + 170 s abierta)", 15, 130, 340);
        jpbJornada = crearBarra(caja, (int) (Horario.TIEMPO_APERTURA + Horario.TIEMPO_ABIERTA), 15, 150, 340);

        // Columna 3: encargados y stock
        JPanel encargados = crearPanel("Encargados", MORADO, 785, 85, 370, 455);
        crearEtiqueta(encargados, "Reponiendo estanterías", 15, 38, 340);
        jtfReponiendo = crearCampo(encargados, 15, 58, 340);
        crearEtiqueta(encargados, "Esperando para entrar al almacén", 15, 96, 340);
        jtfEntradaAlmacen = crearCampo(encargados, 15, 116, 340);
        crearEtiqueta(encargados, "Dentro del almacén (máximo 3)", 15, 154, 340);
        jtfAlmacen = crearCampo(encargados, 15, 174, 340);
        crearEtiqueta(encargados, "En cajas tradicionales", 15, 212, 340);
        jtfCajaTradicional = crearCampo(encargados, 15, 232, 340);
        crearEtiqueta(encargados, "En cajas de autopago", 15, 270, 340);
        jtfCajaAutopago = crearCampo(encargados, 15, 290, 340);
        crearEtiqueta(encargados, "Productos en las estanterías (máximo 2.000)", 15, 338, 340);
        jpbEstanterias = crearBarra(encargados, Almacen.NUM_CARROS * Estanteria.PRODUCTOS * Estanteria.CAPACIDAD, 15, 358, 340);
        crearEtiqueta(encargados, "Productos en el almacén (inicial 17.000)", 15, 396, 340);
        jpbAlmacen = crearBarra(encargados, Almacen.NUM_CARROS * Estanteria.PRODUCTOS * Almacen.UNIDADES_INICIALES, 15, 416, 340);

        // Pie de la ventana
        JLabel pie = new JLabel("Log: evolucion_supermercado.txt     ·     Objeto remoto: //localhost/Supermercado");
        pie.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pie.setForeground(GRIS);
        pie.setBounds(15, 552, 800, 18);
        getContentPane().add(pie);

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public static void main(String args[])
    {
        // Aspecto Nimbus (el mismo bloque que genera NetBeans en sus formularios)
        try
        {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels())
            {
                if ("Nimbus".equals(info.getName()))
                {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) { }

        java.awt.EventQueue.invokeLater(new Runnable()
        {
            public void run()
            {
                new VentanaPrincipal().setVisible(true);
            }
        });
    }

    // Variables declaration
    private JButton jButtonPausa;
    private JLabel jlEstado;
    private JLabel jlDesglose;
    private JLabel jlTienda;
    private JLabel jlComprando;
    private JLabel jlAparcados;
    private JLabel jlClientesTradicional;
    private JLabel jlClientesAutopago;
    private JTextField jtfEntradaTienda;
    private JTextArea jtaTienda;
    private JTextArea jtaComprando;
    private JTextField jtfClientesTradicional;
    private JTextField jtfClientesAutopago;
    private JTextField jtfEntradaAparcamiento;
    private JTextArea jtaAparcamiento;
    private JTextField jtfHuecos;
    private JTextField jtfRecaudacion;
    private JTextField jtfEntradaAlmacen;
    private JTextField jtfAlmacen;
    private JTextField jtfReponiendo;
    private JTextField jtfCajaTradicional;
    private JTextField jtfCajaAutopago;
    private JProgressBar jpbAparcamiento;
    private JProgressBar jpbJornada;
    private JProgressBar jpbEstanterias;
    private JProgressBar jpbAlmacen;
    // End of variables declaration
}
