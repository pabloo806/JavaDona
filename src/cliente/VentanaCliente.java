package cliente;

import comun.InterfazSupermercado;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.rmi.RemoteException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/*
 * Programa CLIENTE (Parte 2). Localiza el objeto distribuido del servidor y muestra su
 * estado. Los datos se actualizan solos cada 500 ms (hilo Actualizador), sin que el
 * usuario tenga que hacer nada. El botón permite detener/reanudar el programa principal.
 */
public class VentanaCliente extends javax.swing.JFrame
{
    // Colores de la interfaz (los mismos que en la ventana del servidor)
    private static final Color FONDO = new Color(236, 240, 245);
    private static final Color CABECERA = new Color(30, 55, 90);
    private static final Color AZUL = new Color(41, 98, 255);
    private static final Color VERDE = new Color(46, 125, 50);
    private static final Color NARANJA = new Color(230, 126, 34);
    private static final Color ROJO = new Color(198, 40, 40);
    private static final Color MORADO = new Color(123, 31, 162);
    private static final Color TEAL = new Color(0, 121, 107);
    private static final Color GRIS = new Color(90, 90, 90);
    private static final Color CAMPO = new Color(248, 249, 251);

    private InterfazSupermercado servidor;   // null mientras no hay conexión
    private String direccion;

    public VentanaCliente(String direccion)
    {
        this.direccion = direccion;
        initComponents();
        Actualizador actualizador = new Actualizador(this, direccion);
        actualizador.start();
    }

    public synchronized void setServidor(InterfazSupermercado servidor)
    {
        this.servidor = servidor;
    }

    public synchronized InterfazSupermercado getServidor()
    {
        return servidor;
    }

    public String getDireccion()
    {
        return direccion;
    }

    // Lo llama el Actualizador: pide los datos al servidor y los muestra
    public void refrescar(InterfazSupermercado obj) throws RemoteException
    {
        final int esperandoTienda = obj.getClientesEsperandoTienda();
        final int comprando = obj.getClientesComprando();
        final int clientesTradicional = obj.getClientesCajaTradicional();
        final int clientesAutopago = obj.getClientesCajaAutopago();
        final int esperandoAparcamiento = obj.getCochesEsperando();
        final int aparcados = obj.getCochesAparcados();
        final int encAlmacen = obj.getEncargadosAlmacen();
        final int encReponiendo = obj.getEncargadosReponiendo();
        final int encTradicional = obj.getEncargadosCajaTradicional();
        final int encAutopago = obj.getEncargadosCajaAutopago();
        final int unidadesTienda = obj.getUnidadesEstanterias();
        final int unidadesAlmacen = obj.getUnidadesAlmacen();
        final double recaudacion = obj.getRecaudacion();
        final boolean pausado = obj.estaPausado();
        final String hora = new SimpleDateFormat("HH:mm:ss").format(new Date());

        SwingUtilities.invokeLater(new Runnable()
        {
            public void run()
            {
                jtfEntradaTienda.setText(String.valueOf(esperandoTienda));
                jtfComprando.setText(String.valueOf(comprando));
                jtfClientesTradicional.setText(String.valueOf(clientesTradicional));
                jtfClientesAutopago.setText(String.valueOf(clientesAutopago));
                jtfEntradaAparcamiento.setText(String.valueOf(esperandoAparcamiento));
                jtfAparcados.setText(String.valueOf(aparcados));
                jtfEncAlmacen.setText(String.valueOf(encAlmacen));
                jtfEncReponiendo.setText(String.valueOf(encReponiendo));
                jtfEncTradicional.setText(String.valueOf(encTradicional));
                jtfEncAutopago.setText(String.valueOf(encAutopago));
                jtfProductosTienda.setText(String.valueOf(unidadesTienda));
                jtfProductosAlmacen.setText(String.valueOf(unidadesAlmacen));
                jtfRecaudacion.setText(String.format(Locale.forLanguageTag("es-ES"), "%,.2f €", recaudacion));
                jlActualizado.setText("Última actualización: " + hora);
                jButtonPausa.setText(pausado ? "Reanudar" : "Pausar");
                if (pausado)
                {
                    jlEstado.setText("Simulación pausada");
                    jlEstado.setBackground(MORADO);
                }
                else
                {
                    jlEstado.setText("Simulación en marcha");
                    jlEstado.setBackground(VERDE);
                }
            }
        });
    }

    // Muestra el estado de la conexión; si no hay conexión, lo indica también en la cabecera
    public void mostrarConexion(final String mensaje, final boolean conectado)
    {
        SwingUtilities.invokeLater(new Runnable()
        {
            public void run()
            {
                jLabelConexion.setText(mensaje);
                if (!conectado)
                {
                    jlEstado.setText("Sin conexión");
                    jlEstado.setBackground(ROJO);
                }
            }
        });
    }

    /*
     * La llamada remota puede tardar (red lenta o servidor caído), así que NO se hace en el
     * hilo de eventos de Swing (EDT): se lanza un hilo auxiliar y, al terminar, la interfaz se
     * actualiza de nuevo desde el EDT con invokeLater. Mientras tanto el botón queda deshabilitado
     * para evitar dobles pulsaciones.
     */
    private void jButtonPausaActionPerformed(ActionEvent evt)
    {
        final InterfazSupermercado obj = getServidor();
        if (obj == null)
        {
            JOptionPane.showMessageDialog(this, "No hay conexión con el servidor");
            return;
        }
        jButtonPausa.setEnabled(false);
        Thread hiloPausa = new Thread(new Runnable()
        {
            public void run()
            {
                try
                {
                    final boolean pausado = obj.pausarReanudar();
                    SwingUtilities.invokeLater(new Runnable()
                    {
                        public void run()
                        {
                            jButtonPausa.setText(pausado ? "Reanudar" : "Pausar");
                            jButtonPausa.setEnabled(true);
                        }
                    });
                } catch (final RemoteException e)
                {
                    SwingUtilities.invokeLater(new Runnable()
                    {
                        public void run()
                        {
                            jButtonPausa.setEnabled(true);
                            JOptionPane.showMessageDialog(VentanaCliente.this,
                                    "Error al comunicarse con el servidor: " + e.getMessage());
                        }
                    });
                }
            }
        });
        hiloPausa.setDaemon(true);   // no impide que el programa termine al cerrar la ventana
        hiloPausa.start();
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

    // Una fila del recuadro: texto a la izquierda y el valor a la derecha. Devuelve el campo del valor
    private JTextField crearFila(JPanel panel, String texto, int y)
    {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(new Font("Segoe UI", Font.BOLD, 12));
        etiqueta.setForeground(GRIS);
        etiqueta.setBounds(15, y, 170, 30);
        panel.add(etiqueta);
        JTextField campo = new JTextField("-");
        campo.setEditable(false);
        campo.setBackground(CAMPO);
        campo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        campo.setHorizontalAlignment(SwingConstants.RIGHT);
        campo.setBounds(185, y, 80, 30);
        panel.add(campo);
        return campo;
    }

    private void initComponents()
    {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("JavaDona - Cliente remoto");
        getContentPane().setLayout(null);
        getContentPane().setBackground(FONDO);
        getContentPane().setPreferredSize(new Dimension(900, 480));

        // Cabecera: título, estado y botón de pausa
        JPanel cabecera = new JPanel(null);
        cabecera.setBackground(CABECERA);
        cabecera.setBounds(0, 0, 900, 70);
        getContentPane().add(cabecera);

        JLabel titulo = new JLabel("JavaDona · Cliente remoto");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titulo.setForeground(Color.WHITE);
        titulo.setBounds(20, 8, 400, 30);
        cabecera.add(titulo);

        JLabel subtitulo = new JLabel("Servidor: //" + direccion + "/Supermercado");
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitulo.setForeground(new Color(190, 205, 225));
        subtitulo.setBounds(20, 38, 400, 20);
        cabecera.add(subtitulo);

        jlEstado = new JLabel("Conectando...", SwingConstants.CENTER);
        jlEstado.setOpaque(true);
        jlEstado.setBackground(NARANJA);
        jlEstado.setFont(new Font("Segoe UI", Font.BOLD, 13));
        jlEstado.setForeground(Color.WHITE);
        jlEstado.setBounds(520, 18, 210, 34);
        cabecera.add(jlEstado);

        jButtonPausa = new JButton("Pausar");
        jButtonPausa.setFont(new Font("Segoe UI", Font.BOLD, 13));
        jButtonPausa.setBounds(745, 18, 140, 34);
        jButtonPausa.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent evt)
            {
                jButtonPausaActionPerformed(evt);
            }
        });
        cabecera.add(jButtonPausa);

        // Columna 1: clientes y aparcamiento
        JPanel tienda = crearPanel("Clientes", AZUL, 15, 85, 280, 210);
        jtfEntradaTienda = crearFila(tienda, "Esperando para entrar", 42);
        jtfComprando = crearFila(tienda, "Comprando", 82);
        jtfClientesTradicional = crearFila(tienda, "En caja tradicional", 122);
        jtfClientesAutopago = crearFila(tienda, "En caja de autopago", 162);

        JPanel aparcamiento = crearPanel("Aparcamiento", NARANJA, 15, 310, 280, 130);
        jtfEntradaAparcamiento = crearFila(aparcamiento, "Esperando en la barrera", 42);
        jtfAparcados = crearFila(aparcamiento, "Coches aparcados", 82);

        // Columna 2: encargados y productos
        JPanel encargados = crearPanel("Encargados", MORADO, 310, 85, 280, 210);
        jtfEncAlmacen = crearFila(encargados, "En el almacén", 42);
        jtfEncReponiendo = crearFila(encargados, "Reponiendo", 82);
        jtfEncTradicional = crearFila(encargados, "En cajas tradicionales", 122);
        jtfEncAutopago = crearFila(encargados, "En cajas de autopago", 162);

        JPanel productos = crearPanel("Productos (unidades)", TEAL, 310, 310, 280, 130);
        jtfProductosTienda = crearFila(productos, "En las estanterías", 42);
        jtfProductosAlmacen = crearFila(productos, "En el almacén", 82);

        // Columna 3: recaudación
        JPanel caja = crearPanel("Recaudación", VERDE, 605, 85, 280, 355);
        jtfRecaudacion = new JTextField("-");
        jtfRecaudacion.setEditable(false);
        jtfRecaudacion.setBorder(BorderFactory.createEmptyBorder());
        jtfRecaudacion.setBackground(Color.WHITE);
        jtfRecaudacion.setForeground(VERDE);
        jtfRecaudacion.setFont(new Font("Segoe UI", Font.BOLD, 30));
        jtfRecaudacion.setHorizontalAlignment(SwingConstants.CENTER);
        jtfRecaudacion.setBounds(10, 60, 260, 56);
        caja.add(jtfRecaudacion);

        JLabel explicacion = new JLabel("Ventas en cajas + tarifas del aparcamiento", SwingConstants.CENTER);
        explicacion.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        explicacion.setForeground(GRIS);
        explicacion.setBounds(10, 120, 260, 18);
        caja.add(explicacion);

        jlActualizado = new JLabel("Última actualización: -", SwingConstants.CENTER);
        jlActualizado.setFont(new Font("Segoe UI", Font.BOLD, 12));
        jlActualizado.setForeground(GRIS);
        jlActualizado.setBounds(10, 190, 260, 18);
        caja.add(jlActualizado);

        JLabel refresco = new JLabel("<html><center>Los datos se piden al servidor cada 500 ms, "
                + "sin necesidad de pulsar nada.</center></html>", SwingConstants.CENTER);
        refresco.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        refresco.setForeground(GRIS);
        refresco.setBounds(20, 215, 240, 40);
        caja.add(refresco);

        // Pie: estado de la conexión
        jLabelConexion = new JLabel("Conectando con " + direccion + "...");
        jLabelConexion.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        jLabelConexion.setForeground(GRIS);
        jLabelConexion.setBounds(15, 452, 870, 18);
        getContentPane().add(jLabelConexion);

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    /*
     * Se puede indicar la IP del servidor como argumento; si no, se pregunta
     * (por defecto 127.0.0.1, servidor en el mismo ordenador).
     */
    public static void main(final String args[])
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
                String ip;
                if (args.length > 0)
                {
                    ip = args[0];
                }
                else
                {
                    ip = JOptionPane.showInputDialog(null, "Dirección IP del servidor:", "127.0.0.1");
                }
                if (ip == null || ip.trim().isEmpty())
                {
                    ip = "127.0.0.1";
                }
                new VentanaCliente(ip.trim()).setVisible(true);
            }
        });
    }

    // Variables declaration
    private JButton jButtonPausa;
    private JLabel jlEstado;
    private JLabel jlActualizado;
    private JLabel jLabelConexion;
    private JTextField jtfEntradaTienda;
    private JTextField jtfComprando;
    private JTextField jtfClientesTradicional;
    private JTextField jtfClientesAutopago;
    private JTextField jtfEntradaAparcamiento;
    private JTextField jtfAparcados;
    private JTextField jtfEncAlmacen;
    private JTextField jtfEncReponiendo;
    private JTextField jtfEncTradicional;
    private JTextField jtfEncAutopago;
    private JTextField jtfProductosTienda;
    private JTextField jtfProductosAlmacen;
    private JTextField jtfRecaudacion;
    // End of variables declaration
}
