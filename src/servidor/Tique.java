package servidor;

import java.text.SimpleDateFormat;
import java.util.Date;

/*
 * Tique del aparcamiento: muestra la hora de llegada y la matrícula del coche.
 * También guarda el instante de llegada (en tiempo de simulación) para calcular la tarifa.
 */
public class Tique
{
    private static final String LETRAS = "BCDFGHJKLMNPRSTVWXYZ";

    private String matricula;
    private String horaLlegada;
    private long instanteLlegada;

    public Tique(long instanteLlegada)
    {
        this.instanteLlegada = instanteLlegada;
        horaLlegada = new SimpleDateFormat("HH:mm:ss").format(new Date());
        matricula = String.format("%04d", (int) (10000 * Math.random())) + "-";
        for (int i = 0; i < 3; i++)
        {
            matricula = matricula + LETRAS.charAt((int) (LETRAS.length() * Math.random()));
        }
    }

    public String getMatricula()
    {
        return matricula;
    }

    public String getHoraLlegada()
    {
        return horaLlegada;
    }

    public long getInstanteLlegada()
    {
        return instanteLlegada;
    }
}
