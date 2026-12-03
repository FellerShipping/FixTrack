package Vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.JPanel;

/**
 * Gráfica sencilla dibujada con Java2D: pastel, columnas, barras horizontales o línea.
 * Se puede guardar como imagen PNG.
 */
public class Grafica extends JPanel {

    public enum Tipo { PASTEL, COLUMNAS, BARRAS, LINEA }

    private static final Color[] PALETA = {
        UI.AZUL_ELECTRICO, UI.AZUL_MARINO, UI.AMBAR, UI.VERDE, UI.ROJO, UI.MORADO, UI.NARANJA, UI.GRIS_MEDIO
    };

    private final Tipo tipo;
    private final String titulo;
    private final List<String> etiquetas = new ArrayList<>();
    private final List<Double> valores = new ArrayList<>();
    private final List<Color> colores = new ArrayList<>();
    private Function<Double, String> formato = v -> String.valueOf(Math.round(v));

    public Grafica(Tipo tipo, String titulo) {
        this.tipo = tipo;
        this.titulo = titulo;
        setBackground(Color.WHITE);
        setOpaque(false);
        setPreferredSize(new Dimension(420, 330 + 6 * Util.Letra.EXTRA));
    }

    public void setFormato(Function<Double, String> formato) {
        this.formato = formato;
    }

    /** color = null usa la paleta. */
    public void agregar(String etiqueta, double valor, Color color) {
        etiquetas.add(etiqueta);
        valores.add(valor);
        colores.add(color != null ? color : PALETA[(colores.size()) % PALETA.length]);
    }

    public void limpiar() {
        etiquetas.clear();
        valores.clear();
        colores.clear();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        dibujar(g2, getWidth(), getHeight());
        g2.dispose();
    }

    private void dibujar(Graphics2D g2, int w, int h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, w, h);
        g2.setFont(UI.fuente(Font.BOLD, 16));
        g2.setColor(UI.GRIS_OSCURO);
        FontMetrics fmT = g2.getFontMetrics();
        g2.drawString(titulo, (w - fmT.stringWidth(titulo)) / 2, fmT.getAscent() + 4);
        int top = fmT.getHeight() + 16;
        g2.setFont(UI.fuente(Font.PLAIN, 12));
        if (valores.isEmpty()) {
            g2.setColor(UI.GRIS_MEDIO);
            String s = "Sin datos en este periodo";
            g2.drawString(s, (w - g2.getFontMetrics().stringWidth(s)) / 2, h / 2);
            return;
        }
        switch (tipo) {
            case PASTEL: pastel(g2, w, h, top); break;
            case COLUMNAS: columnas(g2, w, h, top); break;
            case BARRAS: barras(g2, w, h, top); break;
            default: linea(g2, w, h, top); break;
        }
    }

    private double maximo() {
        double m = 0;
        for (double v : valores) {
            m = Math.max(m, v);
        }
        return m <= 0 ? 1 : m;
    }

    private void pastel(Graphics2D g2, int w, int h, int top) {
        double total = 0;
        for (double v : valores) {
            total += v;
        }
        FontMetrics fm = g2.getFontMetrics();
        int leyendaAncho = 0;
        for (int i = 0; i < etiquetas.size(); i++) {
            leyendaAncho = Math.max(leyendaAncho, fm.stringWidth(etiquetas.get(i) + "  " + formato.apply(valores.get(i)) + " (100 %)"));
        }
        leyendaAncho += 30;
        int d = Math.max(60, Math.min(w - leyendaAncho - 40, h - top - 20));
        int x = 20, y = top + (h - top - d) / 2;
        double inicio = 90;
        for (int i = 0; i < valores.size(); i++) {
            double ang = total == 0 ? 0 : 360 * valores.get(i) / total;
            g2.setColor(colores.get(i));
            g2.fill(new Arc2D.Double(x, y, d, d, inicio, -ang, Arc2D.PIE));
            inicio -= ang;
        }
        g2.setColor(Color.WHITE);   // centro de dona
        g2.fillOval(x + d / 4, y + d / 4, d / 2, d / 2);
        int ly = top + 10;
        for (int i = 0; i < etiquetas.size(); i++) {
            g2.setColor(colores.get(i));
            g2.fillRoundRect(x + d + 24, ly, 14, 14, 4, 4);
            g2.setColor(UI.GRIS_OSCURO);
            long pct = total == 0 ? 0 : Math.round(100 * valores.get(i) / total);
            g2.drawString(etiquetas.get(i) + "  " + formato.apply(valores.get(i)) + " (" + pct + " %)", x + d + 44, ly + 12);
            ly += fm.getHeight() + 8;
        }
    }

    private void columnas(Graphics2D g2, int w, int h, int top) {
        FontMetrics fm = g2.getFontMetrics();
        int abajo = fm.getHeight() * 2 + 10;
        int izq = 20, der = 20;
        int alto = h - top - abajo - fm.getHeight();
        double max = maximo();
        int n = valores.size();
        int ancho = (w - izq - der) / n;
        ejes(g2, izq, top + fm.getHeight() + alto, w - der);
        for (int i = 0; i < n; i++) {
            int bh = (int) (alto * valores.get(i) / max);
            int bx = izq + i * ancho + ancho / 6;
            int bw = ancho * 2 / 3;
            int by = top + fm.getHeight() + alto - bh;
            g2.setColor(colores.get(i));
            g2.fillRoundRect(bx, by, bw, bh, 6, 6);
            g2.setColor(UI.GRIS_OSCURO);
            String v = formato.apply(valores.get(i));
            g2.drawString(v, bx + (bw - fm.stringWidth(v)) / 2, by - 4);
            etiquetaPartida(g2, etiquetas.get(i), bx + bw / 2, top + fm.getHeight() + alto + fm.getAscent() + 4, ancho - 4);
        }
    }

    private void barras(Graphics2D g2, int w, int h, int top) {
        FontMetrics fm = g2.getFontMetrics();
        int izq = 0;
        for (String e : etiquetas) {
            izq = Math.max(izq, fm.stringWidth(e));
        }
        izq = Math.min(izq + 16, w / 2);
        int der = 70;
        int n = valores.size();
        int alto = (h - top - 10) / Math.max(n, 1);
        double max = maximo();
        for (int i = 0; i < n; i++) {
            int y = top + i * alto;
            int bh = Math.min(40 + Util.Letra.EXTRA * 2, Math.max(10, alto * 3 / 5));
            int bw = (int) ((w - izq - der) * valores.get(i) / max);
            g2.setColor(UI.GRIS_OSCURO);
            String e = recortar(fm, etiquetas.get(i), izq - 10);
            g2.drawString(e, izq - 8 - fm.stringWidth(e), y + bh / 2 + fm.getAscent() / 2 - 1);
            g2.setColor(colores.get(i));
            g2.fillRoundRect(izq, y, Math.max(bw, 3), bh, 6, 6);
            g2.setColor(UI.GRIS_OSCURO);
            g2.drawString(formato.apply(valores.get(i)), izq + bw + 6, y + bh / 2 + fm.getAscent() / 2 - 1);
        }
    }

    private void linea(Graphics2D g2, int w, int h, int top) {
        FontMetrics fm = g2.getFontMetrics();
        int abajo = fm.getHeight() + 10;
        int izq = 60, der = 60;
        int alto = h - top - abajo - fm.getHeight() - 6;
        int base = top + fm.getHeight() + 6 + alto;
        double max = maximo();
        int n = valores.size();
        ejes(g2, izq, base, w - der);
        int paso = n > 1 ? (w - izq - der) / (n - 1) : 0;
        int[] xs = new int[n], ys = new int[n];
        for (int i = 0; i < n; i++) {
            xs[i] = n > 1 ? izq + i * paso : w / 2;
            ys[i] = base - (int) (alto * valores.get(i) / max);
        }
        g2.setColor(UI.AZUL_ELECTRICO);
        g2.setStroke(new BasicStroke(3f));
        g2.drawPolyline(xs, ys, n);
        for (int i = 0; i < n; i++) {
            g2.setColor(Color.WHITE);
            g2.fillOval(xs[i] - 5, ys[i] - 5, 10, 10);
            g2.setColor(UI.AZUL_ELECTRICO);
            g2.drawOval(xs[i] - 5, ys[i] - 5, 10, 10);
            g2.setColor(UI.GRIS_OSCURO);
            String v = formato.apply(valores.get(i));
            g2.drawString(v, Math.max(0, Math.min(w - fm.stringWidth(v), xs[i] - fm.stringWidth(v) / 2)), ys[i] - 9);
            String e = etiquetas.get(i);
            g2.drawString(e, Math.max(0, Math.min(w - fm.stringWidth(e), xs[i] - fm.stringWidth(e) / 2)), base + fm.getAscent() + 6);
        }
    }

    private void ejes(Graphics2D g2, int x1, int y, int x2) {
        g2.setColor(UI.BORDE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(x1, y, x2, y);
    }

    /** Etiqueta centrada en una o dos líneas. */
    private void etiquetaPartida(Graphics2D g2, String texto, int cx, int y, int ancho) {
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(UI.GRIS_OSCURO);
        if (fm.stringWidth(texto) <= ancho || !texto.contains(" ")) {
            String t = recortar(fm, texto, ancho);
            g2.drawString(t, cx - fm.stringWidth(t) / 2, y);
            return;
        }
        int corte = texto.lastIndexOf(' ', texto.length() / 2 + 3);
        if (corte <= 0) {
            corte = texto.indexOf(' ');
        }
        String a = recortar(fm, texto.substring(0, corte), ancho), b = recortar(fm, texto.substring(corte + 1), ancho);
        g2.drawString(a, cx - fm.stringWidth(a) / 2, y);
        g2.drawString(b, cx - fm.stringWidth(b) / 2, y + fm.getHeight());
    }

    private static String recortar(FontMetrics fm, String s, int ancho) {
        if (fm.stringWidth(s) <= ancho) {
            return s;
        }
        while (s.length() > 1 && fm.stringWidth(s + "…") > ancho) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }

    /** Guarda la gráfica como imagen PNG (elige el archivo el usuario). */
    public void guardarImagen() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(titulo.replaceAll("[^\\p{L}\\p{N} _-]", "").trim() + ".png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".png")) {
            f = new File(f.getParentFile(), f.getName() + ".png");
        }
        int w = Math.max(getWidth(), 600), h = Math.max(getHeight(), 380);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        dibujar(g2, w, h);
        g2.dispose();
        try {
            ImageIO.write(img, "png", f);
            UI.info(this, "Imagen guardada en:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}
