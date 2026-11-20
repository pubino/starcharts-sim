package StarCharts;

import java.awt.Graphics;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.StringJoiner;
import myutil.GL;

public final class ChartReference extends Constellations3DCanvas {
    ChartReference() {
        super(Constellations3D.star, Constellations3D.starSort, Constellations3D.ralines,
            Constellations3D.declines, Constellations3D.eclipticlines,
            Constellations3D.constl, Constellations3D.cname, Constellations3D.cname3,
            Constellations3D.cby, Constellations3D.nebname, Constellations3D.milkyway);
    }

    @Override public Image createImage(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    }

    private static LineData line(int length) {
        LineData result = new LineData();
        result.len = length;
        result.RA = new double[length];
        result.DE = new double[length];
        result.x = new double[length];
        result.y = new double[length];
        result.z = new double[length];
        return result;
    }

    private static double bound(String name) throws ReflectiveOperationException {
        Field field = GL.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getDouble(null);
    }

    private static void grid() {
        for (int j = 0; j < 12; j++) {
            LineData row = Constellations3D.ralines[j] = line(500);
            for (int i = 0; i < 500; i++) {
                row.RA[i] = 2*j;
                row.DE[i] = -75 + 150.0*i/499;
            }
        }
        for (int j = 0; j < 11; j++) {
            LineData row = Constellations3D.declines[j] = line(500);
            for (int i = 0; i < 500; i++) {
                row.RA[i] = 24.0*i/499;
                row.DE[i] = -75 + 15*j;
            }
        }
        double tilt = 17 + 2.0/60 + 37.7/3600;
        double[] ra = {3,9,15,21,3};
        double[] dec = {tilt,tilt,-tilt,-tilt,tilt};
        for (int j = 0; j < 4; j++) {
            LineData row = Constellations3D.eclipticlines[j] = line(2);
            for (int k = 0; k < 2; k++) {
                row.RA[k] = ra[j+k];
                row.DE[k] = dec[j+k];
            }
        }
    }

    private static String points(StarData[] catalog) {
        StringJoiner result = new StringJoiner(",", "[", "]");
        for (int i = 0; i < catalog.length; i++) {
            StarData star = catalog[i];
            if (star == null || !Double.isFinite(star.x) || !Double.isFinite(star.y) ||
                !Double.isFinite(star.absmag) || !Double.isFinite(star.parallax)) continue;
            double m = star.absmag + 5*(Math.log10(1/star.parallax)-1);
            result.add("[" + i + "," + star.x + "," + star.y + "," + star.z
                + "," + star.parallax + "," + m + "]");
        }
        return result.toString();
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        grid();
        Constellations3D.readData();
        ChartReference canvas = new ChartReference();
        canvas.chart = Integer.parseInt(args[0]);
        Constellations3D.sun_dist = Double.parseDouble(args[1]);
        Constellations3D.gnomonic(canvas.chart);
        canvas.setn(Constellations3D.n_constl, Constellations3D.n_cby,
            Constellations3D.n_mw, true, true);
        canvas.setp(Double.parseDouble(args[2]));
        Graphics buffer = canvas.createImage(560, 560).getGraphics();
        canvas.paint(buffer);
        buffer.dispose();
        StringJoiner counts = new StringJoiner(",", "[", "]");
        for (int count : canvas.n_mw) counts.add(Integer.toString(count));
        System.out.println("{\"bounds\":[" + bound("xmin") + "," + bound("xmax")
            + "," + bound("ymin") + "," + bound("ymax") + "]"
            + ",\"clouds\":" + counts + ",\"stars\":" + points(canvas.star) + "}");
    }
}
