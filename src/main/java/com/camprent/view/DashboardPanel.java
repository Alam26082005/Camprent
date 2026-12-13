package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.TableModel;

class DashboardPanel extends JPanel {
    private final JPanel kotak = new JPanel(new GridLayout(2, 4, 10, 10));
    private TableModel data;
    private final JPanel grafik = new JPanel() {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.drawString("Nilai sewa per bulan (jumlah transaksi)", 10, 20);
            if (data == null) return;
            double max = 1;
            for (int i = 0; i < data.getRowCount(); i++) max = Math.max(max, ((Number) data.getValueAt(i, 1)).doubleValue());
            for (int i = 0; i < data.getRowCount(); i++) {
                double v = ((Number) data.getValueAt(i, 1)).doubleValue();
                int h = (int) (v / max * (getHeight() - 90)), x = 20 + i * 130, y = getHeight() - 30 - h;
                g.setColor(HIJAU); g.fillRect(x, y, 80, h);
                g.setColor(Color.BLACK);
                g.drawString("Rp " + String.format("%,.0f", v) + " (" + data.getValueAt(i, 2) + ")", x, y - 5);
                g.drawString(data.getValueAt(i, 0).toString(), x + 15, getHeight() - 10);
            }
        }
    };
    DashboardPanel() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(kotak, BorderLayout.NORTH);
        add(grafik);
        add(baris(tombol("Muat ulang", this::muat)), BorderLayout.SOUTH);
    }
    void muat() {
        kerja(() -> sewaC.ringkasan(), m -> {
            kotak.removeAll();
            for (int i = 0; i < m.getColumnCount(); i++) {
                var l = new JLabel("<html><center>" + m.getColumnName(i) + "<br><font size=6>" + (m.getColumnName(i).endsWith("(Rp)") ? rupiah(m.getValueAt(0, i)) : m.getValueAt(0, i)) + "</font></center></html>", SwingConstants.CENTER);
                l.setOpaque(true); l.setBackground(KREM); l.setBorder(BorderFactory.createLineBorder(HIJAU));
                kotak.add(l);
            }
            kotak.revalidate(); kotak.repaint();
        });
        kerja(() -> sewaC.grafikBulanan(),
                m -> { data = m; grafik.repaint(); });
    }
}
